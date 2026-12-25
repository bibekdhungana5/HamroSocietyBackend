package com.hamrosociety.security;

import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Who is asking. Everything comes from the token, never from the request. */
@Component
public class CurrentUser {

    public UUID userId() {
        return details().getUserId();
    }

    public UUID societyId() {
        UUID societyId = details().getSocietyId();
        if (societyId == null) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Please select a society first");
        }
        return societyId;
    }

    public UUID memberId() {
        societyId();
        return details().getMemberId();
    }

    public boolean isAdmin() {
        return details().getMemberRole() == MemberRole.ADMIN;
    }

    /** ADMIN or COMMITTEE */
    public boolean isManager() {
        return isAdmin() || details().getMemberRole() == MemberRole.COMMITTEE;
    }

    private CustomUserDetails details() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails details) {
            return details;
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "Please log in to continue");
    }
}
