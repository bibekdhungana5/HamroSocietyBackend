package com.hamrosociety.dto.request;

import com.hamrosociety.enums.SocietyType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record SocietyDetailsRequest(
        @NotBlank(message = "Society name is required")
        @Size(max = 200, message = "Society name can be at most 200 characters")
        String name,

        @NotNull(message = "Society type is required")
        SocietyType societyType,

        @Size(max = 60, message = "Registration number can be at most 60 characters")
        String registrationNo,

        @NotBlank(message = "Province is required")
        @Size(max = 60, message = "Province can be at most 60 characters")
        String province,

        @NotBlank(message = "District is required")
        @Size(max = 60, message = "District can be at most 60 characters")
        String district,

        @NotBlank(message = "Municipality is required")
        @Size(max = 100, message = "Municipality can be at most 100 characters")
        String municipality,

        @NotNull(message = "Ward number is required")
        @Min(value = 1, message = "Ward number must be 1 to 33")
        @Max(value = 33, message = "Ward number must be 1 to 33")
        Integer wardNo,

        @Size(max = 255, message = "Address can be at most 255 characters")
        String address,

        // Can be a landline, so it is not forced to 10 digits
        @Pattern(regexp = "[0-9+() -]{0,20}", message = "Contact phone is not valid")
        String contactPhone,

        @Email(message = "Contact email is not valid")
        @Size(max = 190, message = "Contact email can be at most 190 characters")
        String contactEmail,

        @PastOrPresent(message = "Established date cannot be in the future")
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        LocalDate establishedOn
) {
}
