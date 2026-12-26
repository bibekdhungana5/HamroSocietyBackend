package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.request.RegistrationCodeRequest;
import com.hamrosociety.dto.request.SocietyDetailsRequest;
import com.hamrosociety.dto.request.SocietyRegistrationRequest;
import com.hamrosociety.dto.response.CodeSentResponse;
import com.hamrosociety.dto.response.SocietyRequestResponse;
import com.hamrosociety.enums.PlatformRole;
import com.hamrosociety.enums.SocietyStatus;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.mapper.SocietyMapper;
import com.hamrosociety.model.Society;
import com.hamrosociety.model.User;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.repository.SocietyRepository;
import com.hamrosociety.repository.UserRepository;
import com.hamrosociety.security.CurrentUser;
import com.hamrosociety.service.Interface.EmailCodeService;
import com.hamrosociety.service.Interface.FileStorageService;
import com.hamrosociety.service.Interface.SocietyRegistrationService;
import com.hamrosociety.util.ContactUtil;
import com.hamrosociety.util.PasswordUtil;
import com.hamrosociety.util.TextUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SocietyRegistrationServiceImpl implements SocietyRegistrationService {

    private final UserRepository userRepository;
    private final SocietyRepository societyRepository;
    private final SocietyMemberRepository societyMemberRepository;
    private final EmailCodeService emailCodeService;
    private final FileStorageService fileStorageService;
    private final PasswordEncoder passwordEncoder;
    private final SocietyMapper societyMapper;
    private final CurrentUser currentUser;

    @Override
    @Transactional
    public CodeSentResponse sendCode(RegistrationCodeRequest request) {
        String email = ContactUtil.normalizeEmail(request.email());
        checkCanRegister(ContactUtil.normalizePhone(request.phone()), email);
        return emailCodeService.send(email);
    }

    /** noRollbackFor keeps the wrong-try count saved. Nothing after verify() may throw ApiException. */
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public SocietyRequestResponse register(SocietyRegistrationRequest request, MultipartFile pdf) {
        String phone = ContactUtil.normalizePhone(request.phone());
        String email = ContactUtil.normalizeEmail(request.email());
        PasswordUtil.checkLength(request.password());
        fileStorageService.checkPdf(pdf);
        checkCanRegister(phone, email);
        emailCodeService.verify(email, request.code());

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setPhone(phone);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        userRepository.save(user);

        return savePending(request.society(), user, pdf);
    }

    @Override
    @Transactional
    public SocietyRequestResponse registerForCurrentUser(SocietyDetailsRequest request, MultipartFile pdf) {
        User user = lockUser();
        if (user.getPlatformRole() == PlatformRole.DEVELOPER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "The platform admin cannot register a society");
        }
        checkNothingPending(user);
        fileStorageService.checkPdf(pdf);
        return savePending(request, user, pdf);
    }

    @Override
    @Transactional
    public SocietyRequestResponse resubmit(UUID societyId, SocietyDetailsRequest request, MultipartFile pdf) {
        User user = lockUser();
        Society society = societyRepository.findByIdForUpdate(societyId)
                .filter(s -> s.getDeletedAt() == null && s.getRequestedBy().getId().equals(user.getId()))
                .orElseThrow(() -> ApiException.notFound("Society"));
        if (society.getStatus() != SocietyStatus.REJECTED) {
            throw ApiException.conflict("Only a rejected request can be sent again");
        }
        checkNothingPending(user);

        copyDetails(society, request);
        if (pdf != null && !pdf.isEmpty()) {
            society.setSupportingDocUrl(fileStorageService.savePdf(pdf));
        }
        society.setStatus(SocietyStatus.PENDING);
        society.setResubmittedAt(LocalDateTime.now());
        society.setReviewRemarks(null);
        society.setReviewedAt(null);
        society.setReviewedBy(null);
        return societyMapper.toRequest(societyRepository.saveAndFlush(society));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SocietyRequestResponse> myRequests() {
        return societyRepository.findByRequestedByIdAndDeletedAtIsNullOrderByCreatedAtDesc(currentUser.userId()).stream()
                .map(societyMapper::toRequest)
                .toList();
    }

    private User lockUser() {
        return userRepository.findByIdForUpdate(currentUser.userId())
                .orElseThrow(() -> ApiException.notFound("User"));
    }

    private void checkNothingPending(User user) {
        if (societyRepository.existsByRequestedByIdAndStatus(user.getId(), SocietyStatus.PENDING)) {
            throw ApiException.conflict("You already have a society waiting for approval");
        }
    }

    private void checkCanRegister(String phone, String email) {
        if (userRepository.existsByPhone(phone) || userRepository.existsByEmail(email)) {
            throw ApiException.conflict("You already have an account. Please log in and register the society from there");
        }

        // Another society saved this person with other details, so this could be someone else's phone or email
        boolean differentEmail = societyMemberRepository.findUsableByPhone(phone).stream()
                .anyMatch(member -> member.getEmail() != null && !member.getEmail().equals(email));
        boolean differentPhone = societyMemberRepository.findUsableByEmail(email).stream()
                .anyMatch(member -> !member.getPhone().equals(phone));
        if (differentEmail || differentPhone) {
            throw ApiException.conflict("Your phone and email do not match our records. Please contact your society");
        }
    }

    private SocietyRequestResponse savePending(SocietyDetailsRequest request, User applicant, MultipartFile pdf) {
        Society society = new Society();
        copyDetails(society, request);
        society.setStatus(SocietyStatus.PENDING);
        society.setRequestedBy(applicant);
        society.setSupportingDocUrl(fileStorageService.savePdf(pdf));
        return societyMapper.toRequest(societyRepository.saveAndFlush(society));
    }

    private void copyDetails(Society society, SocietyDetailsRequest request) {
        String contactEmail = TextUtil.clean(request.contactEmail());
        society.setName(request.name().trim());
        society.setSocietyType(request.societyType());
        society.setRegistrationNo(TextUtil.clean(request.registrationNo()));
        society.setProvince(request.province().trim());
        society.setDistrict(request.district().trim());
        society.setMunicipality(request.municipality().trim());
        society.setWardNo(request.wardNo());
        society.setAddress(TextUtil.clean(request.address()));
        society.setContactPhone(TextUtil.clean(request.contactPhone()));
        society.setContactEmail(contactEmail == null ? null : contactEmail.toLowerCase(Locale.ROOT));
        society.setEstablishedOn(request.establishedOn());
    }
}
