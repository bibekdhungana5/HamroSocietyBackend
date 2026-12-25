package com.hamrosociety.service.Interface;

import com.hamrosociety.dto.request.IdentifierRequest;
import com.hamrosociety.dto.request.LoginRequest;
import com.hamrosociety.dto.request.LogoutRequest;
import com.hamrosociety.dto.request.RefreshRequest;
import com.hamrosociety.dto.request.SelectSocietyRequest;
import com.hamrosociety.dto.request.SetPasswordRequest;
import com.hamrosociety.dto.response.AuthResponse;
import com.hamrosociety.dto.response.CheckResponse;
import com.hamrosociety.dto.response.CodeSentResponse;
import com.hamrosociety.dto.response.MeResponse;
import com.hamrosociety.dto.response.SelectSocietyResponse;
import com.hamrosociety.security.CustomUserDetails;

import java.util.UUID;

public interface AuthService {

    CheckResponse check(IdentifierRequest request);

    CodeSentResponse sendCode(IdentifierRequest request);

    AuthResponse setPassword(SetPasswordRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(RefreshRequest request);

    void logout(LogoutRequest request);

    void logoutAll(UUID userId);

    SelectSocietyResponse selectSociety(UUID userId, SelectSocietyRequest request);

    MeResponse me(CustomUserDetails currentUser);
}
