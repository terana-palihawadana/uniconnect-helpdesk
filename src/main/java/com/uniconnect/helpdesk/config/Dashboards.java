package com.uniconnect.helpdesk.config;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;

import java.util.Set;

/**
 * Where each role starts after signing in. Everyone uses the same sign-in page.
 */
public final class Dashboards {

    private Dashboards() {
    }

    public static String of(Authentication authentication) {
        if (authentication == null) {
            return "/login";
        }
        Set<String> roles = AuthorityUtils.authorityListToSet(authentication.getAuthorities());
        if (roles.contains("ROLE_ADMIN")) return "/admin/home";
        if (roles.contains("ROLE_ACADEMIC") || roles.contains("ROLE_SUPPORT")) return "/academic/dashboard";
        if (roles.contains("ROLE_STUDENT")) return "/student/dashboard";
        return "/";
    }
}
