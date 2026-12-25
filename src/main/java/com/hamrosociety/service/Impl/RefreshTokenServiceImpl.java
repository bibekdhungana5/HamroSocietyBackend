package com.hamrosociety.service.Impl;

import com.hamrosociety.exception.ApiException;
import com.hamrosociety.model.RefreshToken;
import com.hamrosociety.model.User;
import com.hamrosociety.repository.RefreshTokenRepository;
import com.hamrosociety.service.Interface.RefreshTokenService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private final RefreshTokenRepository refreshTokenRepository;
    private final HttpServletRequest request;
    private final SecureRandom random = new SecureRandom();

    @Value("${app.jwt.refresh-token-days}")
    private long refreshTokenDays;

    @Value("${app.jwt.session-max-days}")
    private long sessionMaxDays;

    @Override
    @Transactional
    public String issue(User user) {
        return create(user, LocalDateTime.now().plusDays(sessionMaxDays));
    }

    /** noRollbackFor keeps "log out all devices" saved even though an error is thrown. */
    @Override
    @Transactional(noRollbackFor = ApiException.class)
    public RotatedToken rotate(String refreshToken) {
        LocalDateTime now = LocalDateTime.now();
        RefreshToken token = refreshTokenRepository.findByTokenHashForUpdate(hash(refreshToken))
                .orElseThrow(this::loginAgain);

        if (token.getRevokedAt() != null) {
            throw loginAgain();
        }
        if (token.getUsedAt() != null) {
            // Someone used an old token again, so it may be stolen
            log.warn("Refresh token reused, logging out all devices of user {}", token.getUser().getId());
            revokeAll(token.getUser().getId());
            throw loginAgain();
        }
        if (!token.getExpiresAt().isAfter(now)) {
            throw loginAgain();
        }

        token.setUsedAt(now);
        return new RotatedToken(token.getUser(), create(token.getUser(), token.getSessionExpiresAt()));
    }

    @Override
    @Transactional
    public void revoke(String refreshToken) {
        refreshTokenRepository.findByTokenHashForUpdate(hash(refreshToken))
                .filter(token -> token.getRevokedAt() == null)
                .ifPresent(token -> token.setRevokedAt(LocalDateTime.now()));
    }

    @Override
    @Transactional
    public void revokeAll(UUID userId) {
        refreshTokenRepository.revokeAllByUserId(userId, LocalDateTime.now());
    }

    private String create(User user, LocalDateTime sessionExpiresAt) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String plainToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        // A token never lives longer than its login session
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(refreshTokenDays);
        if (expiresAt.isAfter(sessionExpiresAt)) {
            expiresAt = sessionExpiresAt;
        }

        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(hash(plainToken));
        token.setExpiresAt(expiresAt);
        token.setSessionExpiresAt(sessionExpiresAt);
        token.setIpAddress(request.getRemoteAddr());
        token.setDeviceInfo(deviceInfo());
        refreshTokenRepository.save(token);
        return plainToken;
    }

    private String deviceInfo() {
        String userAgent = request.getHeader(HttpHeaders.USER_AGENT);
        return userAgent == null || userAgent.length() <= 255 ? userAgent : userAgent.substring(0, 255);
    }

    private String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private ApiException loginAgain() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "Your session has ended. Please log in again");
    }
}
