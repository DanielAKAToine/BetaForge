package com.betaforge.auth;

import com.betaforge.config.ApiException;
import com.betaforge.user.User;
import com.betaforge.user.UserRepository;
import com.betaforge.user.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    record TokenRequest(String token) {
    }

    record LoginRequest(String email, String password) {
    }

    record EmailRequest(String email) {
    }

    record ResetRequest(String token, String password) {
    }

    private final AuthService auth;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final LoginAttempts attempts;
    private final CurrentUser currentUser;
    private final Clock clock;
    private final TaskExecutor executor;
    private final HttpSessionSecurityContextRepository contexts = new HttpSessionSecurityContextRepository();
    private final String dummyHash;

    public AuthController(AuthService auth, UserRepository users, PasswordEncoder encoder,
                          LoginAttempts attempts, CurrentUser currentUser, Clock clock,
                          @Qualifier("applicationTaskExecutor") TaskExecutor executor) {
        this.executor = executor;
        this.auth = auth;
        this.users = users;
        this.encoder = encoder;
        this.attempts = attempts;
        this.currentUser = currentUser;
        this.clock = clock;
        this.dummyHash = encoder.encode("no-such-user");
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    void register(@Valid @RequestBody RegisterRequest request) {
        auth.register(request);
    }

    @PostMapping("/verify-email")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verifyEmail(@RequestBody TokenRequest request) {
        auth.verifyEmail(request.token());
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void forgotPassword(@RequestBody EmailRequest request) {
        // In the background, so the response takes the same time whether or not the account exists.
        executor.execute(() -> auth.forgotPassword(request.email()));
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resetPassword(@RequestBody ResetRequest request) {
        auth.resetPassword(request.token(), request.password());
    }

    @PostMapping("/login")
    UserResponse login(@RequestBody LoginRequest login, HttpServletRequest request, HttpServletResponse response) {
        String email = RegisterRequest.normalizeEmail(login.email() == null ? "" : login.email());
        if (!attempts.tryAcquire(email)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed login attempts. Account temporarily locked.");
        }
        User user = users.findByEmail(email).orElse(null);
        String password = login.password() == null ? "" : login.password();
        boolean matches = password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72
                && encoder.matches(password, user == null ? dummyHash : user.getPasswordHash());
        if (user == null || !matches) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password.");
        }
        attempts.clear(email);
        if (!user.isEmailVerified()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Please verify your email before logging in.");
        }

        HttpSession session = request.getSession(true);
        request.changeSessionId();
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user.getId(), null, List.of()));
        SecurityContextHolder.setContext(context);
        contexts.saveContext(context, request, response);
        session.setAttribute(SessionExpiryFilter.USER_ID, user.getId());
        session.setAttribute(SessionExpiryFilter.LOGIN_AT, clock.instant());
        session.setAttribute(SessionExpiryFilter.PASSWORD_HASH, user.getPasswordHash());
        return UserResponse.from(user);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    @GetMapping("/me")
    UserResponse me() {
        return UserResponse.from(currentUser.require());
    }
}
