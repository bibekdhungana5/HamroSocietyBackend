package com.hamrosociety.config;

import com.hamrosociety.enums.PlatformRole;
import com.hamrosociety.model.User;
import com.hamrosociety.repository.UserRepository;
import com.hamrosociety.util.ContactUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the platform admin (DEVELOPER), who approves societies, when the app starts. */
@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultAdminConfig implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String email;

    @Value("${app.admin.password}")
    private String password;

    @Value("${app.admin.phone}")
    private String phone;

    @Value("${app.admin.full-name}")
    private String fullName;

    @Override
    public void run(String... args) {
        if (email.isBlank() || password.isBlank() || phone.isBlank()) {
            log.warn("Default admin skipped: set ADMIN_EMAIL, ADMIN_PASSWORD and ADMIN_PHONE");
            return;
        }

        String adminEmail = ContactUtil.normalizeEmail(email);
        String adminPhone = ContactUtil.normalizePhone(phone);
        if (userRepository.existsByEmail(adminEmail) || userRepository.existsByPhone(adminPhone)) {
            return;
        }

        User admin = new User();
        admin.setFullName(fullName);
        admin.setEmail(adminEmail);
        admin.setPhone(adminPhone);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setPlatformRole(PlatformRole.DEVELOPER);
        userRepository.save(admin);
        log.info("Default admin created");
    }
}
