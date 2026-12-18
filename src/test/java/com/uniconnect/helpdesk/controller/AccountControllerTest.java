package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.ui.Model;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AccountControllerTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(4);
    private final AccountController controller = new AccountController(userRepository, passwordEncoder);
    private final Authentication alice = new UsernamePasswordAuthenticationToken("alice", null);
    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setUsername("alice");
        user.setPassword(passwordEncoder.encode("Old-Password-1"));
        when(userRepository.findByUsername("alice")).thenReturn(user);
    }

    private String change(String current, String next, String repeat, Model model) {
        return controller.changePassword(current, next, repeat, alice, model);
    }

    @Test
    void changesThePasswordWhenEverythingIsRight() {
        String view = change("Old-Password-1", "River-Bank-77", "River-Bank-77", new ExtendedModelMap());

        assertEquals("redirect:/account/password?changed", view);
        assertTrue(passwordEncoder.matches("River-Bank-77", user.getPassword()));
        verify(userRepository).save(user);
    }

    @Test
    void needsTheCurrentPassword() {
        Model model = new ExtendedModelMap();
        assertEquals("account-password", change("wrong", "River-Bank-77", "River-Bank-77", model));
        assertEquals("Your current password is not correct.", model.getAttribute("error"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void theTwoNewPasswordsMustMatch() {
        Model model = new ExtendedModelMap();
        change("Old-Password-1", "River-Bank-77", "River-Bank-78", model);
        assertEquals("The two new passwords are not the same.", model.getAttribute("error"));
    }

    @Test
    void theNewPasswordFollowsThePasswordRules() {
        Model model = new ExtendedModelMap();
        change("Old-Password-1", "short7", "short7", model);
        assertEquals("Password must be at least 8 characters long.", model.getAttribute("error"));
        verify(userRepository, never()).save(any());
    }
}
