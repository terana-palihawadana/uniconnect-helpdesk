package com.uniconnect.helpdesk.config;

import com.uniconnect.helpdesk.controller.AuthController;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, UserService.class, LoginAttempts.class})
class SignInTest {

    @Autowired private MockMvc mvc;
    @Autowired private PasswordEncoder passwordEncoder;

    @MockitoBean private UserRepository userRepository;

    private ResultActions signIn(String role, String password) throws Exception {
        User user = new User();
        user.setUsername("someone");
        user.setPassword(passwordEncoder.encode("secret123"));
        user.setRole(role);
        when(userRepository.findByUsername("someone")).thenReturn(user);
        return mvc.perform(post("/login").with(csrf())
                .param("username", "someone").param("password", password));
    }

    @ParameterizedTest
    @CsvSource({
            "STUDENT, /student/dashboard",
            "ACADEMIC, /academic/dashboard",
            "SUPPORT, /academic/dashboard",
            "ADMIN, /admin/home"})
    void everyRoleSignsInOnTheSamePageAndLandsOnItsOwnDashboard(String role, String dashboard) throws Exception {
        signIn(role, "secret123").andExpect(authenticated()).andExpect(redirectedUrl(dashboard));
    }

    @Test
    void aWrongPasswordShowsOneGeneralMessage() throws Exception {
        signIn("STUDENT", "wrong").andExpect(unauthenticated()).andExpect(redirectedUrl("/login?error"));
        mvc.perform(get("/login").param("error", ""))
                .andExpect(content().string(containsString("The username or password is incorrect")));
    }

    @Test
    void theSignInPageDoesNotOfferRoles() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("portal"))))
                .andExpect(content().string(not(containsString("/admin/login"))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/student/login", "/academic/login", "/admin/login"})
    void theOldSignInPagesLeadToTheSharedOne(String page) throws Exception {
        mvc.perform(get(page)).andExpect(redirectedUrl("/login"));
    }

    @Test
    void someoneAlreadySignedInSkipsTheSignInPage() throws Exception {
        mvc.perform(get("/login").with(user("staff").roles("ACADEMIC")))
                .andExpect(redirectedUrl("/academic/dashboard"));
    }

    @Test
    void fiveWrongPasswordsBlockTheUsernameEvenWithTheRightPassword() throws Exception {
        User user = new User();
        user.setUsername("guessed");
        user.setPassword(passwordEncoder.encode("secret123"));
        user.setRole("STUDENT");
        when(userRepository.findByUsername("guessed")).thenReturn(user);

        for (int i = 1; i < LoginAttempts.MAX_FAILURES; i++) {
            mvc.perform(post("/login").with(csrf()).param("username", "guessed").param("password", "wrong" + i))
                    .andExpect(redirectedUrl("/login?error"));
        }
        mvc.perform(post("/login").with(csrf()).param("username", "guessed").param("password", "wrong5"))
                .andExpect(redirectedUrl("/login?locked"));
        mvc.perform(post("/login").with(csrf()).param("username", "Guessed").param("password", "secret123"))
                .andExpect(unauthenticated()).andExpect(redirectedUrl("/login?locked"));
        mvc.perform(get("/login").param("locked", ""))
                .andExpect(content().string(containsString("Too many attempts with this username")));
    }

    @Test
    void unknownUsernamesAreBlockedTheSameWay() throws Exception {
        for (int i = 1; i < LoginAttempts.MAX_FAILURES; i++) {
            mvc.perform(post("/login").with(csrf()).param("username", "nobody").param("password", "x"))
                    .andExpect(redirectedUrl("/login?error"));
        }
        mvc.perform(post("/login").with(csrf()).param("username", "nobody").param("password", "x"))
                .andExpect(redirectedUrl("/login?locked"));
    }
}
