package com.uniconnect.helpdesk.config;

import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminAccountInitializerTest {

    @Mock private UserRepository userRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AdminAccountInitializer initializer;

    @BeforeEach
    void setUp() {
        initializer = new AdminAccountInitializer(userRepository, passwordEncoder);
    }

    private void configure(String username, String password, String email) {
        ReflectionTestUtils.setField(initializer, "username", username);
        ReflectionTestUtils.setField(initializer, "password", password);
        ReflectionTestUtils.setField(initializer, "email", email);
    }

    @Test
    void createsAdminWhenNoneExists() {
        configure("admin", "secret123", "admin@example.com");
        when(userRepository.findByRole("ADMIN")).thenReturn(List.of());

        initializer.run(null);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals("admin", saved.getValue().getUsername());
        assertEquals("ADMIN", saved.getValue().getRole());
        assertTrue(passwordEncoder.matches("secret123", saved.getValue().getPassword()), "password is stored hashed");
    }

    @Test
    void doesNothingWhenAdminAlreadyExists() {
        configure("admin", "secret123", "admin@example.com");
        when(userRepository.findByRole("ADMIN")).thenReturn(List.of(new User()));

        initializer.run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    void doesNothingWhenNotConfigured() {
        configure("", "", "");
        when(userRepository.findByRole("ADMIN")).thenReturn(List.of());

        initializer.run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    void rejectsShortPassword() {
        configure("admin", "123", "admin@example.com");
        when(userRepository.findByRole("ADMIN")).thenReturn(List.of());

        initializer.run(null);

        verify(userRepository, never()).save(any());
    }
}
