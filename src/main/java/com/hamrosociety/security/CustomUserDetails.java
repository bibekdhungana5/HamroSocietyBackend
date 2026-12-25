package com.hamrosociety.security;

import com.hamrosociety.enums.MemberRole;
import com.hamrosociety.enums.PlatformRole;
import com.hamrosociety.enums.UserStatus;
import com.hamrosociety.model.SocietyMember;
import com.hamrosociety.model.User;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** The logged-in user as Spring Security sees it. Society fields are null until a society is selected. */
@Getter
public class CustomUserDetails implements UserDetails {

    private final UUID userId;
    private final String username;
    private final String password;
    private final PlatformRole platformRole;
    private final UUID societyId;
    private final UUID memberId;
    private final MemberRole memberRole;
    private final boolean accountNonLocked;
    private final boolean enabled;

    public CustomUserDetails(User user, SocietyMember member) {
        this.userId = user.getId();
        this.username = user.getPhone();
        this.password = user.getPasswordHash();
        this.platformRole = user.getPlatformRole();
        this.societyId = member == null ? null : member.getSociety().getId();
        this.memberId = member == null ? null : member.getId();
        this.memberRole = member == null ? null : member.getRole();
        this.accountNonLocked = user.getStatus() != UserStatus.LOCKED;
        this.enabled = user.getStatus() != UserStatus.DISABLED && user.getDeletedAt() == null;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> authorities = new ArrayList<>();
        if (platformRole == PlatformRole.DEVELOPER) {
            authorities.add(new SimpleGrantedAuthority("ROLE_DEVELOPER"));
        }
        if (memberRole != null) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + memberRole.name()));
        }
        return authorities;
    }
}
