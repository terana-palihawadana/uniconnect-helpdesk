package com.uniconnect.helpdesk.controller;

import com.uniconnect.helpdesk.config.LoginAttempts;
import com.uniconnect.helpdesk.config.SecurityConfig;
import com.uniconnect.helpdesk.entity.Feedback;
import com.uniconnect.helpdesk.entity.Ticket;
import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.FeedbackRepository;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@WebMvcTest(AdminFeedbackController.class)
@Import({SecurityConfig.class, LoginAttempts.class})
class AdminFeedbackTest {

    @Autowired private MockMvc mvc;
    @MockitoBean private FeedbackRepository feedbackRepository;

    @ParameterizedTest
    @ValueSource(ints = {1, 4, 5})
    void everyRatingIsShownOutOfFiveStars(int rating) throws Exception {
        Feedback feedback = new Feedback();
        feedback.setId(1L);
        feedback.setTicket(new Ticket());
        feedback.setStudent(new User());
        feedback.setRating(rating);
        when(feedbackRepository.findAll(any(Sort.class))).thenReturn(List.of(feedback));

        String page = mvc.perform(get("/admin/feedback").with(user("admin").roles("ADMIN")))
                .andReturn().getResponse().getContentAsString();

        assertEquals(rating, count(page, "aria-hidden=\"true\" class=\"on\"><path d=\"M12 3"));
        assertEquals(5 - rating, count(page, "aria-hidden=\"true\"><path d=\"M12 3"));
    }

    private static int count(String page, String text) {
        return page.split(Pattern.quote(text), -1).length - 1;
    }
}
