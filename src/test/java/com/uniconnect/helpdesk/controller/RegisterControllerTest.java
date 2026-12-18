package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegisterControllerTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks private RegisterController controller;

    @Test
    void cannotRegisterAsAcademicStaff() {
        Model model = new ExtendedModelMap();

        String view = controller.register("mallory", "secret123", "ACADEMIC", "mallory@example.com", model);

        assertEquals("register", view);
        assertNotNull(model.getAttribute("error"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void cannotRegisterAsAdmin() {
        Model model = new ExtendedModelMap();

        String view = controller.register("mallory", "secret123", "ADMIN", "mallory@example.com", model);

        assertEquals("register", view);
        assertNotNull(model.getAttribute("error"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void studentCanRegister() {
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");

        String view = controller.register("alice", "secret123", "STUDENT", "alice@example.com", new ExtendedModelMap());

        assertEquals("redirect:/login?registered", view);
        verify(userRepository).save(argThat(user -> "STUDENT".equals(user.getRole())));
    }

    @Test
    void shortPasswordIsRefused() {
        Model model = new ExtendedModelMap();

        String view = controller.register("alice", "short1", "STUDENT", "alice@example.com", model);

        assertEquals("register", view);
        assertEquals("Password must be at least 8 characters long.", model.getAttribute("error"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void databaseErrorIsNotShownToTheVisitor() {
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userRepository.save(any())).thenThrow(new IllegalStateException("could not execute statement on table users"));
        Model model = new ExtendedModelMap();

        String view = controller.register("alice", "secret123", "STUDENT", "alice@example.com", model);

        assertEquals("register", view);
        assertEquals("Registration failed. Please try again.", model.getAttribute("error"));
    }
}
