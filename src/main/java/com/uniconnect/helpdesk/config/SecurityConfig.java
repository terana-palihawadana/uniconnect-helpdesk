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
                        .requestMatchers("/", "/login", "/student/login", "/academic/login", "/admin/login",
                                "/register", "/register**", "/css/**", "/js/**", "/images/**", "/error").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()

                        // Role-based access
                        .requestMatchers("/student/**").hasRole("STUDENT")
                        .requestMatchers("/academic/**").hasRole("ACADEMIC")
                        .requestMatchers("/admin/**").hasRole("ADMIN")

                        // Tickets & Replies (must be logged in)
                        .requestMatchers("/tickets/**").authenticated()
                        .requestMatchers("/replies/**").hasAnyRole("STUDENT", "ACADEMIC", "ADMIN")


                        .requestMatchers("/admin/conversation/**").hasRole("ADMIN")
                        .requestMatchers("/admin/history/**").hasRole("ADMIN")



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
                                } else if ("ROLE_ACADEMIC".equals(role)) {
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
                )
                // Allow delete (and other POSTs) under /replies/** without CSRF blocking
                .csrf(csrf -> csrf.ignoringRequestMatchers("/h2-console/**", "/replies/**"))
                .headers(headers -> headers
                        .frameOptions(frame -> frame.sameOrigin()) // for H2 console
                );

        return http.build();
    }
}
