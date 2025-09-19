package com.uniconnect.helpdesk.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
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
                        .requestMatchers("/admin/**").hasRole("ADMIN") // ✅ Covers all admin endpoints

                        // Ticket access
                        .requestMatchers("/tickets/**").authenticated()

                        .anyRequest().authenticated()
                )
        // ... rest of configuration

                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/student/dashboard", true)
                        .failureUrl("/login?error")
                        .successHandler((request, response, authentication) -> {
                            // Role-based redirect after login
                            if (authentication != null) {
                                boolean isAdmin = authentication.getAuthorities().stream()
                                        .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));

                                if (isAdmin) {
                                    response.sendRedirect("/admin/home");
                                } else {
                                    response.sendRedirect("/student/dashboard");
                                }
                            } else {
                                response.sendRedirect("/student/dashboard");
                            }
                        })
                        .permitAll()
                )
                .logout(logout -> logout
                        .logoutSuccessUrl("/login")
                        .permitAll()
                )
                .csrf(csrf -> csrf
                        .ignoringRequestMatchers("/h2-console/**")
                )
                .headers(headers -> headers
                        .frameOptions().sameOrigin()
                );

        return http.build();
    }
}