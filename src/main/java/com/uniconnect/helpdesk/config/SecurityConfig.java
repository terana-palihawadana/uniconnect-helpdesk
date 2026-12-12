package com.uniconnect.helpdesk.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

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
                        .successHandler((request, response, authentication) -> {
                            if (authentication != null) {
                                String role = authentication.getAuthorities().iterator().next().getAuthority();

                                if ("ROLE_ADMIN".equals(role)) {
                                    response.sendRedirect("/admin/home");
                                } else if ("ROLE_ACADEMIC".equals(role) || "ROLE_SUPPORT".equals(role)) {
                                    response.sendRedirect("/academic/home");
                                } else if ("ROLE_STUDENT".equals(role)) {
                                    response.sendRedirect("/student/dashboard");
                                } else {
                                    response.sendRedirect("/login?error=unauthorized");
                                }
                            } else {
                                response.sendRedirect("/login?error=unauthorized");
                            }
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
