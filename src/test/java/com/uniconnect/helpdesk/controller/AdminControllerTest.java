package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AdminControllerTest {

    @Test
    void adminCanCreateAcademicStaff() {
        UserRepository userRepository = mock(UserRepository.class);
        PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        AdminController controller = new AdminController(userRepository, passwordEncoder);
        RedirectAttributesModelMap redirect = new RedirectAttributesModelMap();

        controller.createUser("staff1", "staff1@example.com", "secret123", "ACADEMIC",
                new TestingAuthenticationToken("admin", null, "ROLE_ADMIN"), redirect);

        assertNotNull(redirect.getFlashAttributes().get("success"));
        verify(userRepository).save(argThat(user -> "ACADEMIC".equals(user.getRole())
                && "hashed".equals(user.getPassword())));
    }
}
