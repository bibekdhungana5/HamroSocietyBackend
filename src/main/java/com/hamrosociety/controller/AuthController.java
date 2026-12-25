package com.hamrosociety.controller;

import com.hamrosociety.dto.request.IdentifierRequest;
import com.hamrosociety.dto.request.LoginRequest;
import com.hamrosociety.dto.request.LogoutRequest;
import com.hamrosociety.dto.request.RefreshRequest;
import com.hamrosociety.dto.request.SelectSocietyRequest;
import com.hamrosociety.dto.request.SetPasswordRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.AuthResponse;
import com.hamrosociety.dto.response.CheckResponse;
import com.hamrosociety.dto.response.CodeSentResponse;
import com.hamrosociety.dto.response.MeResponse;
import com.hamrosociety.dto.response.SelectSocietyResponse;
import com.hamrosociety.security.CustomUserDetails;
import com.hamrosociety.service.Interface.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/check")
    public ResponseEntity<ApiResponse<CheckResponse>> check(@Valid @RequestBody IdentifierRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Account found", authService.check(request)));
    }

    @PostMapping("/send-code")
    public ResponseEntity<ApiResponse<CodeSentResponse>> sendCode(@Valid @RequestBody IdentifierRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Code sent to your email", authService.sendCode(request)));
    }

    @PostMapping("/set-password")
    public ResponseEntity<ApiResponse<AuthResponse>> setPassword(@Valid @RequestBody SetPasswordRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Password saved", authService.setPassword(request)));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Login successful", authService.login(request)));
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Token refreshed", authService.refresh(request)));
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request);
        return ResponseEntity.ok(ApiResponse.success("Logged out", null));
    }

    @PostMapping("/logout-all")
    public ResponseEntity<ApiResponse<Void>> logoutAll(@AuthenticationPrincipal CustomUserDetails currentUser) {
        authService.logoutAll(currentUser.getUserId());
        return ResponseEntity.ok(ApiResponse.success("Logged out from all devices", null));
    }

    @PostMapping("/select-society")
    public ResponseEntity<ApiResponse<SelectSocietyResponse>> selectSociety(
            @AuthenticationPrincipal CustomUserDetails currentUser,
            @Valid @RequestBody SelectSocietyRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Society selected",
                authService.selectSociety(currentUser.getUserId(), request)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<MeResponse>> me(@AuthenticationPrincipal CustomUserDetails currentUser) {
        return ResponseEntity.ok(ApiResponse.success("Your account", authService.me(currentUser)));
    }
}
