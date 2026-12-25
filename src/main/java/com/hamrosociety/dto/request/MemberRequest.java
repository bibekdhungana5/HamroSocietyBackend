package com.hamrosociety.dto.request;

import com.hamrosociety.enums.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

/** Used to add and to edit a member. The role has its own endpoint. */
public record MemberRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 150, message = "Full name can be at most 150 characters")
        String fullName,

        @NotBlank(message = "Phone is required")
        String phone,

        @NotBlank(message = "Email is required")
        @Size(max = 190, message = "Email can be at most 190 characters")
        String email,

        UUID householdId,

        Gender gender,

        @Past(message = "Birth date must be in the past")
        LocalDate dateOfBirth,

        @Size(max = 40, message = "Citizenship number can be at most 40 characters")
        String citizenshipNo,

        @Size(max = 40, message = "Relation to head can be at most 40 characters")
        String relationToHead,

        LocalDate joinedOn
) {
    // Private data must not be printed in logs
    @Override
    public String toString() {
        return "MemberRequest[fullName=" + fullName + "]";
    }
}
