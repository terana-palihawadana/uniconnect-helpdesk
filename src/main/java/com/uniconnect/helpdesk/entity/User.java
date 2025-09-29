package com.uniconnect.helpdesk.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "users")
@Data
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    // ✅ Single role (ADMIN, ACADEMIC, STUDENT)
    @Column(nullable = false)
    private String role;

    @Column(unique = true, nullable = false)
    private String email;

    // ===== Helpers =====

    /**
     * Checks if the user has a specific role.
     * Accepts both "ADMIN" and "ROLE_ADMIN".
     */
    public boolean hasRole(String roleName) {
        if (role == null || roleName == null) return false;

        String normalizedRole = role.trim().toUpperCase();
        String normalizedInput = roleName.trim().toUpperCase();

        // Handle both "ADMIN" and "ROLE_ADMIN"
        if (!normalizedRole.startsWith("ROLE_")) {
            normalizedRole = "ROLE_" + normalizedRole;
        }
        if (!normalizedInput.startsWith("ROLE_")) {
            normalizedInput = "ROLE_" + normalizedInput;
        }

        return normalizedRole.equals(normalizedInput);
    }
}
