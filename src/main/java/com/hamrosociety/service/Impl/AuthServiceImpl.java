package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.request.IdentifierRequest;
import com.hamrosociety.dto.request.LoginRequest;
import com.hamrosociety.dto.request.LogoutRequest;
import com.hamrosociety.dto.request.RefreshRequest;
import com.hamrosociety.dto.request.SelectSocietyRequest;
import com.hamrosociety.dto.request.SetPasswordRequest;
import com.hamrosociety.dto.response.AuthResponse;
import com.hamrosociety.dto.response.CheckResponse;
import com.hamrosociety.dto.response.CheckResponse.NextStep;
import com.hamrosociety.dto.response.CodeSentResponse;
import com.hamrosociety.dto.response.MeResponse;
import com.hamrosociety.dto.response.SelectSocietyResponse;
import com.hamrosociety.dto.response.SocietyOptionResponse;
import com.hamrosociety.enums.PlatformRole;
import com.hamrosociety.enums.RegistrationStatus;
import com.hamrosociety.enums.UserStatus;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.SocietyMemberMapper;
import com.hamrosociety.mapper.UserMapper;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.model.User;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.repository.UserRepository;
import com.hamrosociety.security.CustomUserDetails;
import com.hamrosociety.security.JwtService;
import com.hamrosociety.service.Interface.AuthService;
import com.hamrosociety.service.Interface.EmailCodeService;
import com.hamrosociety.service.Interface.RefreshTokenService;
import com.hamrosociety.service.Interface.RefreshTokenService.RotatedToken;
import com.hamrosociety.util.ContactUtil;
import com.hamrosociety.util.PasswordUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final SocietyMemberRepository societyMemberRepository;
    private final SocietyRepository societyRepository;
    private final EmailCodeService emailCodeService;
    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final SocietyMemberMapper societyMemberMapper;

    /** The person behind a phone or email. "user" is null until the first password is created. */
    private record Account(User user, String fullName, String phone, String email) {
    }

    // CHECK
    @Override
    @Transactional(readOnly = true)
    public CheckResponse check(IdentifierRequest request) {
        Account account = findAccount(request.identifier());
        NextStep nextStep = account.user() == null ? NextStep.CREATE_PASSWORD : NextStep.ENTER_PASSWORD;
        return new CheckResponse(nextStep, ContactUtil.maskEmail(account.email()));
    }

    // SEND CODE (first login and forgot password)
    @Override
    @Transactional
    public CodeSentResponse sendCode(IdentifierRequest request) {
        return emailCodeService.send(findAccountForCode(request.identifier()).email());
    }

    // SET PASSWORD
    /** noRollbackFor keeps the wrong-try count saved. Nothing after verify() may throw ApiException. */
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse setPassword(SetPasswordRequest request) {
        PasswordUtil.checkLength(request.newPassword());

        Account account = findAccountForCode(request.identifier());
        emailCodeService.verify(account.email(), request.code());

        User user = account.user();
        if (user == null) {
            user = new User();
            user.setFullName(account.fullName());
            user.setPhone(account.phone());
            user.setEmail(account.email());
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user = userRepository.saveAndFlush(user);

        refreshTokenService.revokeAll(user.getId());
        return startSession(user, linkAndFindMembers(user));
    }

    // LOGIN
    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        Account account = findAccount(request.identifier());
        if (account.user() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You have no password yet. Please create one with the email code");
        }
        checkPassword(account.phone(), request.password());

        List<SocietyMember> members = linkAndFindMembers(account.user());
        checkHasAccess(account.user(), members);
        return startSession(account.user(), members);
    }

    // REFRESH
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse refresh(RefreshRequest request) {
        RotatedToken rotated = refreshTokenService.rotate(request.refreshToken());
        User user = rotated.user();
        List<SocietyMember> members = societyMemberRepository.findUsableByUserId(user.getId());

        try {
            checkNotBlocked(user);
            checkHasAccess(user, members);
        } catch (ApiException e) {
            refreshTokenService.revokeAll(user.getId());
            throw e;
        }

        // An old societyId is not an error here: the user just has to choose again
        SocietyMember selected = findMember(members, request.societyId()).orElseGet(() -> onlyMember(members));
        return toAuthResponse(user, members, selected, rotated.refreshToken());
    }

    // LOGOUT
    @Override
    public void logout(LogoutRequest request) {
        refreshTokenService.revoke(request.refreshToken());
    }

    @Override
    public void logoutAll(UUID userId) {
        refreshTokenService.revokeAll(userId);
    }

    // SELECT SOCIETY
    @Override
    @Transactional(readOnly = true)
    public SelectSocietyResponse selectSociety(UUID userId, SelectSocietyRequest request) {
        SocietyMember member = findMember(societyMemberRepository.findUsableByUserId(userId), request.societyId())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "You are not a member of this society"));

        String accessToken = jwtService.createAccessToken(new CustomUserDetails(member.getUser(), member));
        return new SelectSocietyResponse(accessToken, societyMemberMapper.toOption(member));
    }

    // ME
    @Override
    @Transactional(readOnly = true)
    public MeResponse me(CustomUserDetails currentUser) {
        User user = userRepository.findById(currentUser.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Please log in to continue"));
        return new MeResponse(userMapper.toResponse(user), currentUser.getSocietyId(),
                toOptions(societyMemberRepository.findUsableByUserId(user.getId())));
    }

    // ---------------- find the person ----------------

    private Account findAccount(String rawIdentifier) {
        String identifier = ContactUtil.normalizeIdentifier(rawIdentifier);
        boolean isEmail = ContactUtil.isEmail(identifier);

        Optional<User> user = isEmail
                ? userRepository.findByEmail(identifier)
                : userRepository.findByPhone(identifier);
        if (user.isPresent()) {
            User found = user.get();
            return new Account(found, found.getFullName(), found.getPhone(), found.getEmail());
        }

        List<SocietyMember> members = isEmail
                ? societyMemberRepository.findUsableByEmail(identifier)
                : societyMemberRepository.findUsableByPhone(identifier);
        if (members.isEmpty()) {
            throw notRegistered();
        }

        String phone = singleValue(members, SocietyMember::getPhone);
        String email = singleValue(members, SocietyMember::getEmail);

        // The other half (phone or email) already belongs to a different user
        if (userRepository.existsByPhone(phone) || (email != null && userRepository.existsByEmail(email))) {
            throw detailsDoNotMatch();
        }
        return new Account(null, members.getFirst().getFullName(), phone, email);
    }

    private Account findAccountForCode(String identifier) {
        Account account = findAccount(identifier);
        if (account.user() != null) {
            checkNotBlocked(account.user());
            checkHasAccess(account.user(), findOwnAndLinkable(account.user()));
        }
        if (account.email() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No email is saved for you. Please ask your society to add it");
        }
        return account;
    }

    /** All societies must have saved the same phone and email, or a wrong email could take over the account. */
    private String singleValue(List<SocietyMember> members, Function<SocietyMember, String> field) {
        Set<String> values = members.stream()
                .map(field)
                .filter(value -> value != null && !value.isBlank())
                .collect(Collectors.toSet());
        if (values.size() > 1) {
            throw detailsDoNotMatch();
        }
        return values.stream().findFirst().orElse(null);
    }

    // ---------------- societies of the user ----------------

    /** Linked members, plus members that will be linked now: phone AND email match and nobody owns them. */
    private List<SocietyMember> findOwnAndLinkable(User user) {
        List<SocietyMember> members = societyMemberRepository.findUsableByUserId(user.getId());
        Set<UUID> societyIds = members.stream().map(m -> m.getSociety().getId()).collect(Collectors.toCollection(HashSet::new));

        List<SocietyMember> samePhone = societyMemberRepository.findUsableByPhone(user.getPhone()).stream()
                .filter(member -> member.getUser() == null)
                .toList();
        for (SocietyMember member : samePhone) {
            if (user.getEmail() != null && Objects.equals(member.getEmail(), user.getEmail())
                    && societyIds.add(member.getSociety().getId())) {
                members.add(member);
            }
        }

        if (members.isEmpty() && !samePhone.isEmpty() && !canUseWithoutSociety(user)) {
            throw detailsDoNotMatch();
        }
        return members;
    }

    private List<SocietyMember> linkAndFindMembers(User user) {
        List<SocietyMember> members = findOwnAndLinkable(user);
        for (SocietyMember member : members) {
            if (member.getUser() == null) {
                member.setUser(user);
                member.setRegistrationStatus(RegistrationStatus.ACTIVE);
            }
        }
        return members;
    }

    private Optional<SocietyMember> findMember(List<SocietyMember> members, UUID societyId) {
        return members.stream().filter(m -> m.getSociety().getId().equals(societyId)).findFirst();
    }

    /** One society is selected automatically. With many, the user must choose. */
    private SocietyMember onlyMember(List<SocietyMember> members) {
        return members.size() == 1 ? members.getFirst() : null;
    }

    // ---------------- checks ----------------

    private void checkPassword(String phone, String password) {
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(phone, password));
        } catch (LockedException | DisabledException e) {
            throw blocked();
        } catch (BadCredentialsException e) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Wrong phone/email or password");
        }
    }

    private void checkNotBlocked(User user) {
        if (user.getStatus() != UserStatus.ACTIVE || user.getDeletedAt() != null) {
            throw blocked();
        }
    }

    private void checkHasAccess(User user, List<SocietyMember> members) {
        if (members.isEmpty() && !canUseWithoutSociety(user)) {
            throw notRegistered();
        }
    }

    /** The platform admin, and people who asked to register a society (they can see the request or apply again). */
    private boolean canUseWithoutSociety(User user) {
        return user.getPlatformRole() == PlatformRole.DEVELOPER || societyRepository.existsByRequestedById(user.getId());
    }

    private ApiException blocked() {
        return new ApiException(HttpStatus.FORBIDDEN, "Your account is blocked. Please contact your society");
    }

    private ApiException notRegistered() {
        return new ApiException(HttpStatus.NOT_FOUND, "You are not registered in any society");
    }

    private ApiException detailsDoNotMatch() {
        return new ApiException(HttpStatus.CONFLICT,
                "Your phone and email do not match our records. Please contact your society");
    }

    // ---------------- answers ----------------

    private AuthResponse startSession(User user, List<SocietyMember> members) {
        user.setLastLoginAt(LocalDateTime.now());
        return toAuthResponse(user, members, onlyMember(members), refreshTokenService.issue(user));
    }

    private AuthResponse toAuthResponse(User user, List<SocietyMember> members, SocietyMember selected, String refreshToken) {
        return new AuthResponse(
                jwtService.createAccessToken(new CustomUserDetails(user, selected)),
                refreshToken,
                userMapper.toResponse(user),
                selected == null ? null : selected.getSociety().getId(),
                toOptions(members)
        );
    }

    private List<SocietyOptionResponse> toOptions(List<SocietyMember> members) {
        return members.stream().map(societyMemberMapper::toOption).toList();
    }
}
