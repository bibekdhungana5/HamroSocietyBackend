package com.hamrosociety.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtBuilder;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final SecretKey key;
    private final long accessTokenMinutes;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.access-token-minutes}") long accessTokenMinutes) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenMinutes = accessTokenMinutes;
    }

    public String createAccessToken(CustomUserDetails user) {
        Instant now = Instant.now();

        JwtBuilder token = Jwts.builder()
                .subject(user.getUserId().toString())
                .claim("userId", user.getUserId().toString())
                .claim("platformRole", user.getPlatformRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTokenMinutes, ChronoUnit.MINUTES)));

        if (user.getSocietyId() != null) {
            token.claim("societyId", user.getSocietyId().toString())
                    .claim("memberId", user.getMemberId().toString())
                    .claim("memberRole", user.getMemberRole().name());
        }
        return token.signWith(key).compact();
    }

    /** Checks the signature and expiry. Throws JwtException when the token is not valid. */
    public Claims readClaims(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public UUID getUserId(Claims claims) {
        return UUID.fromString(claims.get("userId", String.class));
    }

    public UUID getSocietyId(Claims claims) {
        String societyId = claims.get("societyId", String.class);
        return societyId == null ? null : UUID.fromString(societyId);
    }
}
