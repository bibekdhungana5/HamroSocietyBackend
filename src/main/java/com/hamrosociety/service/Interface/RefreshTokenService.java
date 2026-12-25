package com.hamrosociety.service.Interface;

import com.hamrosociety.model.User;

import java.util.UUID;

public interface RefreshTokenService {

    /** Starts a new login and returns the refresh token. */
    String issue(User user);

    /** Swaps an old refresh token for a new one. */
    RotatedToken rotate(String refreshToken);

    void revoke(String refreshToken);

    void revokeAll(UUID userId);

    record RotatedToken(User user, String refreshToken) {
    }
}
