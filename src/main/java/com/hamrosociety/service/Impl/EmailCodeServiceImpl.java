package com.hamrosociety.service.Impl;

import com.hamrosociety.dto.response.CodeSentResponse;
import com.hamrosociety.exception.ApiException;
import com.hamrosociety.model.EmailCode;
import com.hamrosociety.repository.EmailCodeRepository;
import com.hamrosociety.service.Interface.EmailCodeService;
import com.hamrosociety.service.Interface.EmailService;
import com.hamrosociety.util.ContactUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class EmailCodeServiceImpl implements EmailCodeService {

    private static final int VALID_MINUTES = 10;
    private static final int MAX_WRONG_TRIES = 5;
    private static final int MAX_CODES_PER_HOUR = 5;

    private final EmailCodeRepository emailCodeRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final SecureRandom random = new SecureRandom();

    /** If the email fails, the error rolls back the new code too, so the user can try again. */
    @Override
    @Transactional
    public CodeSentResponse send(String email) {
        LocalDateTime now = LocalDateTime.now();
        if (emailCodeRepository.countByEmailAndCreatedAtAfter(email, now.minusMinutes(1)) > 0) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Please wait 1 minute before asking for a new code");
        }
        if (emailCodeRepository.countByEmailAndCreatedAtAfter(email, now.minusHours(1)) >= MAX_CODES_PER_HOUR) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Too many codes. Please try again after 1 hour");
        }

        emailCodeRepository.cancelUnusedByEmail(email, now);

        String code = "%06d".formatted(random.nextInt(1_000_000));
        EmailCode emailCode = new EmailCode();
        emailCode.setEmail(email);
        emailCode.setCodeHash(passwordEncoder.encode(code));
        emailCode.setExpiresAt(now.plusMinutes(VALID_MINUTES));
        emailCodeRepository.save(emailCode);

        emailService.sendPasswordCode(email, code, VALID_MINUTES);
        return new CodeSentResponse(ContactUtil.maskEmail(email), VALID_MINUTES);
    }

    /** noRollbackFor keeps the wrong-try count saved even though an error is thrown. */
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public void verify(String email, String code) {
        LocalDateTime now = LocalDateTime.now();
        EmailCode emailCode = emailCodeRepository.findNewestUnusedByEmailForUpdate(email, now)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST,
                        "This code is expired or already used. Please ask for a new code"));

        if (emailCode.getAttempts() >= MAX_WRONG_TRIES) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Too many wrong tries. Please ask for a new code");
        }
        if (!passwordEncoder.matches(code, emailCode.getCodeHash())) {
            emailCode.setAttempts(emailCode.getAttempts() + 1);
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Wrong code. Tries left: " + (MAX_WRONG_TRIES - emailCode.getAttempts()));
        }
        emailCode.setUsedAt(now);
    }
}
