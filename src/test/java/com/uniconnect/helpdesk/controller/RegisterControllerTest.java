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
    void registrationFormDoesNotOfferAdminRole() {
        Model model = new ExtendedModelMap();
        controller.registerForm("ADMIN", model);
        assertEquals("STUDENT", model.getAttribute("selectedRole"));
    }

    @Test
    void registrationFormOffersAcademicRole() {
        Model model = new ExtendedModelMap();
        controller.registerForm("ACADEMIC", model);
        assertEquals("ACADEMIC", model.getAttribute("selectedRole"));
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

        assertEquals("redirect:/student/login?registered", view);
        verify(userRepository).save(any());
    }
}
