package com.betaforge.config;

import com.betaforge.auth.SessionExpiryFilter;
import com.betaforge.user.UserRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.SecurityContextHolderFilter;

import java.io.IOException;
import java.time.Clock;

@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain security(HttpSecurity http, UserRepository users, Clock clock) throws Exception {
        http
                .addFilterAfter(new SessionExpiryFilter(users, clock), SecurityContextHolderFilter.class)
                .csrf(csrf -> csrf.spa())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/api/projects/mine").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/projects", "/api/projects/{id}", "/api/images/{id}")
                        .permitAll()
                        .requestMatchers("/api/auth/**", "/error").permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, e) ->
                                json(response, 401, "Please log in."))
                        .accessDeniedHandler((request, response, e) ->
                                json(response, 403, "You are not allowed to do this.")))
                .logout(logout -> logout.disable());
        return http.build();
    }

    private static void json(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
