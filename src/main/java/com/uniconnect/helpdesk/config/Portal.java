package com.uniconnect.helpdesk.config;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;

import java.util.Set;

/**
 * The three sign-in pages. Each one only accepts accounts with a matching role.
 */
enum Portal {
    STUDENT("/student/login", "/student/dashboard", Set.of("ROLE_STUDENT")),
    STAFF("/academic/login", "/academic/dashboard", Set.of("ROLE_ACADEMIC", "ROLE_SUPPORT")),
    ADMIN("/admin/login", "/admin/home", Set.of("ROLE_ADMIN"));

    final String loginPage;
    final String dashboard;
    private final Set<String> roles;

    Portal(String loginPage, String dashboard, Set<String> roles) {
        this.loginPage = loginPage;
        this.dashboard = dashboard;
        this.roles = roles;
    }

    boolean accepts(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(a -> roles.contains(a.getAuthority()));
    }

    // The portal named in the sign-in form, or null when it is missing or unknown
    static Portal of(HttpServletRequest request) {
        String name = request.getParameter("portal");
        for (Portal portal : values()) {
            if (portal.name().equals(name)) return portal;
        }
        return null;
    }
}
