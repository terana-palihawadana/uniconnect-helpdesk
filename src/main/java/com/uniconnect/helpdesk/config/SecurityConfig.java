package com.uniconnect.helpdesk.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Public access
                        .requestMatchers("/", "/home", "/login", "/student/login", "/academic/login", "/admin/login",
                                "/register", "/register**", "/css/**", "/js/**", "/images/**", "/error").permitAll()

                        // Role-based access
                        .requestMatchers("/student/**").hasRole("STUDENT")
                        // Consultations are with lecturers only; the rest is shared by all staff
                        .requestMatchers("/academic/sessions/**").hasRole("ACADEMIC")
                        .requestMatchers("/academic/**").hasAnyRole("ACADEMIC", "SUPPORT")
                        .requestMatchers("/admin/**").hasRole("ADMIN")

                        // Tickets & Replies (must be logged in)
                        .requestMatchers("/tickets/**").authenticated()
                        .requestMatchers("/replies/**").hasAnyRole("STUDENT", "ACADEMIC", "SUPPORT", "ADMIN")

                        .anyRequest().authenticated()
                )
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .failureHandler((request, response, exception) -> {
                            Portal portal = Portal.of(request);
                            response.sendRedirect(portal == null ? "/login" : portal.loginPage + "?error");
                        })
                        .successHandler((request, response, authentication) -> {
                            Portal portal = Portal.of(request);
                            if (portal != null && portal.accepts(authentication)) {
                                response.sendRedirect(portal.dashboard);
                                return;
                            }
                            // Correct password, but the wrong sign-in page: end the session again
                            new SecurityContextLogoutHandler().logout(request, response, authentication);
                            response.sendRedirect(portal == null ? "/login" : portal.loginPage + "?wrongPortal");
                        })
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/login")
                        .permitAll()
                );

        return http.build();
    }
}
