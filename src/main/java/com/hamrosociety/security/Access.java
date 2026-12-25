package com.hamrosociety.security;

/** The rules for @PreAuthorize, in one place. */
public final class Access {

    public static final String DEVELOPER = "hasRole('DEVELOPER')";
    public static final String ADMIN = "hasRole('ADMIN')";
    public static final String MANAGER = "hasAnyRole('ADMIN', 'COMMITTEE')";
    public static final String MEMBER = "hasAnyRole('ADMIN', 'COMMITTEE', 'RESIDENT')";

    private Access() {
    }
}
