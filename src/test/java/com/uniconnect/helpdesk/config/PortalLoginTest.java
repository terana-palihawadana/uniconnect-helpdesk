package com.uniconnect.helpdesk.config;

import com.uniconnect.helpdesk.controller.AuthController;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, UserService.class})
class PortalLoginTest {

    @Autowired private MockMvc mvc;
    @Autowired private PasswordEncoder passwordEncoder;

    @MockitoBean private UserRepository userRepository;

    private ResultActions signIn(String role, String portal, String password) throws Exception {
        User user = new User();
        user.setUsername("someone");
        user.setPassword(passwordEncoder.encode("secret123"));
        user.setRole(role);
        when(userRepository.findByUsername("someone")).thenReturn(user);
        return mvc.perform(post("/login").with(csrf())
                .param("username", "someone").param("password", password).param("portal", portal));
    }

    @ParameterizedTest
    @CsvSource({
            "STUDENT, STUDENT, /student/dashboard",
            "ACADEMIC, STAFF, /academic/dashboard",
            "SUPPORT, STAFF, /academic/dashboard",
            "ADMIN, ADMIN, /admin/home"})
    void eachRoleSignsInThroughItsOwnPortal(String role, String portal, String dashboard) throws Exception {
        signIn(role, portal, "secret123").andExpect(authenticated()).andExpect(redirectedUrl(dashboard));
    }

    @ParameterizedTest
    @CsvSource({
            "STUDENT, STAFF, /academic/login", "STUDENT, ADMIN, /admin/login",
            "ACADEMIC, STUDENT, /student/login", "ACADEMIC, ADMIN, /admin/login",
            "SUPPORT, STUDENT, /student/login", "SUPPORT, ADMIN, /admin/login",
            "ADMIN, STUDENT, /student/login", "ADMIN, STAFF, /academic/login"})
    void otherPortalsRefuseTheAccount(String role, String portal, String page) throws Exception {
        signIn(role, portal, "secret123").andExpect(unauthenticated()).andExpect(redirectedUrl(page + "?wrongPortal"));
        mvc.perform(get(page).param("wrongPortal", ""))
                .andExpect(content().string(containsString("does not have access")));
    }

    @Test
    void aLoginWithoutAPortalIsRefused() throws Exception {
        signIn("ADMIN", "", "secret123").andExpect(unauthenticated()).andExpect(redirectedUrl("/login"));
    }

    @Test
    void aWrongPasswordShowsTheErrorOnTheSamePage() throws Exception {
        signIn("STUDENT", "STUDENT", "wrong").andExpect(unauthenticated())
                .andExpect(redirectedUrl("/student/login?error"));
    }
}
