package com.hamrosociety.security;

import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.model.User;
import com.hamrosociety.repository.SocietyMemberRepository;
import com.hamrosociety.repository.UserRepository;
import com.hamrosociety.util.ContactUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final SocietyMemberRepository societyMemberRepository;

    /** Used by login. The identifier is a phone or an email. */
    @Override
    public CustomUserDetails loadUserByUsername(String identifier) {
        String value = ContactUtil.normalizeIdentifier(identifier);
        Optional<User> user = ContactUtil.isEmail(value)
                ? userRepository.findByEmail(value)
                : userRepository.findByPhone(value);

        return new CustomUserDetails(
                user.orElseThrow(() -> new UsernameNotFoundException("User not found")), null);
    }

    /** Used by the JWT filter. Reads the newest status and role, so a block or role change works at once. */
    public CustomUserDetails loadUserById(UUID userId, UUID societyId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        SocietyMember member = societyId == null ? null
                : societyMemberRepository.findUsableByUserId(userId).stream()
                        .filter(m -> m.getSociety().getId().equals(societyId))
                        .findFirst()
                        .orElse(null);

        return new CustomUserDetails(user, member);
    }
}
