package com.uniconnect.helpdesk.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;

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
                        .failureUrl("/login?error")
                        // Back to the page they tried to open, otherwise to their role's start page
                        .successHandler(new SavedRequestAwareAuthenticationSuccessHandler() {
                            @Override
                            protected String determineTargetUrl(HttpServletRequest request, HttpServletResponse response,
                                                                Authentication authentication) {
                                return Dashboards.of(authentication);
                            }
                        })
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/login?logout")
                        .permitAll()
                );

        return http.build();
    }
}
