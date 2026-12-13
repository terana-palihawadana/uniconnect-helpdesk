package com.uniconnect.helpdesk;

import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.SessionBookingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

// What students still see after an admin deletes a staff member. Runs the whole app on an in-memory database.
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:deleted-staff;MODE=MSSQLServer",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "app.admin.username=",
        "app.storage.bucket="
})
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class DeletedStaffTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private SessionBookingService bookingService;

    private User student;
    private User lecturer;

    @BeforeEach
    void setUp() {
        account("admin", "ADMIN");
        student = account("student", "STUDENT");
        lecturer = account("lecturer", "ACADEMIC");
    }

    private User account(String name, String role) {
        User user = new User();
        user.setUsername(name);
        user.setEmail(name + "@example.com");
        user.setPassword("not used");
        user.setRole(role);
        return userRepository.save(user);
    }

    private void deleteLecturer() throws Exception {
        mvc.perform(post("/admin/users/delete/" + lecturer.getId()).with(csrf()).with(user("admin").roles("ADMIN")))
                .andExpect(flash().attributeExists("success"));
        assertFalse(userRepository.existsById(lecturer.getId()));
    }

    @Test
    void studentsCanStillOpenTheirConsultations() throws Exception {
        bookingService.createBooking(lecturer.getId(), "About the exam", student);
        deleteLecturer();

        mvc.perform(get("/student/book-sessions").with(user("student").roles("STUDENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("About the exam")))
                .andExpect(content().string(containsString("Former staff member")));
    }
}
