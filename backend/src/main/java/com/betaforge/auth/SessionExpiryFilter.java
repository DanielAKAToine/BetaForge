package com.betaforge.auth;

import com.betaforge.user.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/** Ends a session one hour after login, or as soon as the password changes. */
public class SessionExpiryFilter extends OncePerRequestFilter {
    static final String USER_ID = "userId";
    static final String LOGIN_AT = "loginAt";
    static final String PASSWORD_HASH = "passwordHash";
    private static final Duration LIFETIME = Duration.ofHours(1);

    private final UserRepository users;
    private final Clock clock;

    public SessionExpiryFilter(UserRepository users, Clock clock) {
        this.users = users;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute(LOGIN_AT) instanceof Instant loginAt) {
            boolean expired = !clock.instant().isBefore(loginAt.plus(LIFETIME));
            boolean passwordChanged = users.findById((UUID) session.getAttribute(USER_ID))
                    .map(u -> !u.getPasswordHash().equals(session.getAttribute(PASSWORD_HASH)))
                    .orElse(true);
            if (expired || passwordChanged) {
                session.invalidate();
                SecurityContextHolder.clearContext();
            }
        }
        chain.doFilter(request, response);
    }
}
