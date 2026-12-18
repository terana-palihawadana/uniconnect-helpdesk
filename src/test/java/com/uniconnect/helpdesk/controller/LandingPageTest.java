package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.config.LoginAttempts;
import com.uniconnect.helpdesk.config.SecurityConfig;
import com.uniconnect.helpdesk.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, LoginAttempts.class})
class LandingPageTest {

    @Autowired private MockMvc mvc;

    @MockitoBean private UserRepository userRepository;

    @Test
    void visitorsSeeTheLandingPageWithoutSigningIn() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Create account")))
                .andExpect(content().string(containsString("Submit a request")))
                .andExpect(content().string(not(containsString("Go to your dashboard"))));
        mvc.perform(get("/home")).andExpect(redirectedUrl("/"));
        mvc.perform(get("/login")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"STUDENT", "ACADEMIC", "SUPPORT", "ADMIN"})
    void signedInUsersGetALinkToTheirDashboard(String role) throws Exception {
        mvc.perform(get("/").with(user("someone").roles(role)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Go to your dashboard")))
                .andExpect(content().string(not(containsString("Create account"))));
    }

    @ParameterizedTest
    @CsvSource({"STUDENT,/student/dashboard", "ACADEMIC,/academic/dashboard", "SUPPORT,/academic/dashboard", "ADMIN,/admin/home"})
    void theDashboardLinkOpensTheRolesStartPage(String role, String page) throws Exception {
        mvc.perform(get("/dashboard").with(user("someone").roles(role))).andExpect(redirectedUrl(page));
    }
}
