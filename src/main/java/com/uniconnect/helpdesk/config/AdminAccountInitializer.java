package com.uniconnect.helpdesk.config;

import com.uniconnect.helpdesk.entity.User;
import com.uniconnect.helpdesk.repository.UserRepository;
import com.uniconnect.helpdesk.service.PasswordRules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the first admin account on startup when the database has no admin yet.
 * Credentials come from app.admin.* (application-local.properties or ADMIN_* env variables).
 * Further admins are created from the admin dashboard.
 */
@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private static final Logger logger = LoggerFactory.getLogger(AdminAccountInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username:}")
    private String username;

    @Value("${app.admin.password:}")
    private String password;

    @Value("${app.admin.email:}")
    private String email;

    public AdminAccountInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!userRepository.findByRole("ADMIN").isEmpty()) {
            return;
        }

        if (username.isBlank() || password.isBlank() || email.isBlank()) {
            logger.warn("No admin account exists. Set app.admin.username, app.admin.password and app.admin.email "
                    + "in application-local.properties to create one on startup.");
            return;
        }

        String passwordProblem = PasswordRules.problem(password, username);
        if (passwordProblem != null) {
            logger.warn("app.admin.password is not accepted ({}); admin account not created.", passwordProblem);
            return;
        }

        if (userRepository.findByUsername(username.trim()) != null) {
            logger.warn("Cannot create admin '{}': that username is already taken.", username);
            return;
        }

        User admin = new User();
        admin.setUsername(username.trim());
        admin.setPassword(passwordEncoder.encode(password));
        admin.setEmail(email.trim());
        admin.setRole("ADMIN");
        userRepository.save(admin);

        logger.info("Created initial admin account '{}'.", admin.getUsername());
    }
}
