package com.lechon.common;

import java.util.UUID;
import org.springframework.security.core.Authentication;

public final class Auth {
    private Auth() {}

    public static UUID id(Authentication a) { return UUID.fromString(a.getName()); }

    public static boolean isStaff(Authentication a) {
        return a.getAuthorities().stream().anyMatch(g -> g.getAuthority().equals("ROLE_STAFF") || g.getAuthority().equals("ROLE_ADMIN"));
    }
}
