package com.hamrosociety.controller;

import com.hamrosociety.dto.request.RegistrationCodeRequest;
import com.hamrosociety.dto.request.SocietyDetailsRequest;
import com.hamrosociety.dto.request.SocietyRegistrationRequest;
import com.hamrosociety.dto.response.ApiResponse;
import com.hamrosociety.dto.response.CodeSentResponse;
import com.hamrosociety.dto.response.SocietyRequestResponse;
import com.hamrosociety.service.Interface.SocietyRegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/society-registrations")
@RequiredArgsConstructor
public class SocietyRegistrationController {

    private final SocietyRegistrationService registrationService;

    @PostMapping("/send-code")
    public ResponseEntity<ApiResponse<CodeSentResponse>> sendCode(@Valid @RequestBody RegistrationCodeRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Code sent to your email", registrationService.sendCode(request)));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<SocietyRequestResponse>> register(
            @Valid @ModelAttribute SocietyRegistrationRequest request,
            @RequestParam(required = false) MultipartFile document) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Request sent. We will email you after the review", registrationService.register(request, document)));
    }

    /** For someone who already has an account. */
    @PostMapping(value = "/mine", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<SocietyRequestResponse>> registerMine(
            @Valid @ModelAttribute SocietyDetailsRequest request,
            @RequestParam(required = false) MultipartFile document) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(
                "Request sent. We will email you after the review",
                registrationService.registerForCurrentUser(request, document)));
    }

    /** For a rejected request. The PDF is optional here: without it, the old one is kept. */
    @PostMapping(value = "/mine/{id}/resubmit", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<SocietyRequestResponse>> resubmit(
            @PathVariable UUID id,
            @Valid @ModelAttribute SocietyDetailsRequest request,
            @RequestParam(required = false) MultipartFile document) {
        return ResponseEntity.ok(ApiResponse.success("Request sent again. We will email you after the review",
                registrationService.resubmit(id, request, document)));
    }

    @GetMapping("/mine")
    public ResponseEntity<ApiResponse<List<SocietyRequestResponse>>> myRequests() {
        return ResponseEntity.ok(ApiResponse.success("Your requests", registrationService.myRequests()));
    }
}
