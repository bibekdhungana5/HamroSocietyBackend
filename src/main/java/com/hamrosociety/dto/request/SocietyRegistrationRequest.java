package com.hamrosociety.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Sent as form fields together with the PDF: society.name, society.wardNo, fullName, phone... */
public record SocietyRegistrationRequest(
        @NotNull(message = "Society details are required")
        @Valid
        SocietyDetailsRequest society,

        @NotBlank(message = "Your full name is required")
        @Size(max = 150, message = "Full name can be at most 150 characters")
        String fullName,

        @NotBlank(message = "Phone is required")
        String phone,

        @NotBlank(message = "Email is required")
        String email,

        @NotBlank(message = "Code is required")
        @Pattern(regexp = "[0-9]{6}", message = "Code must be 6 digits")
        String code,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 64, message = "Password must be 8 to 64 characters")
        String password
) {
    // The code and password must never be printed in logs
    @Override
    public String toString() {
        return "SocietyRegistrationRequest[phone=" + phone + "]";
    }
}
