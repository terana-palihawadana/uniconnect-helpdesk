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
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import java.io.IOException;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, LoginAttempts attempts) throws Exception {
        http
                // A blocked username is turned away before its password is checked
                .addFilterBefore(new OncePerRequestFilter() {
                    @Override
                    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                                    FilterChain chain) throws ServletException, IOException {
                        if ("POST".equals(request.getMethod()) && "/login".equals(request.getServletPath())
                                && attempts.isBlocked(request.getParameter("username"))) {
                            response.sendRedirect(request.getContextPath() + "/login?locked");
                            return;
                        }
                        chain.doFilter(request, response);
                    }
                }, UsernamePasswordAuthenticationFilter.class)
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
                        // Count wrong passwords; the fifth one in a row blocks the username for a while
                        .failureHandler(new SimpleUrlAuthenticationFailureHandler() {
                            @Override
                            public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
                                                                AuthenticationException e)
                                    throws IOException, ServletException {
                                String username = request.getParameter("username");
                                attempts.failed(username);
                                getRedirectStrategy().sendRedirect(request, response,
                                        attempts.isBlocked(username) ? "/login?locked" : "/login?error");
                            }
                        })
                        // Back to the page they tried to open, otherwise to their role's start page
                        .successHandler(new SavedRequestAwareAuthenticationSuccessHandler() {
                            @Override
                            public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                                                Authentication authentication)
                                    throws IOException, ServletException {
                                attempts.succeeded(authentication.getName());
                                super.onAuthenticationSuccess(request, response, authentication);
                            }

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
