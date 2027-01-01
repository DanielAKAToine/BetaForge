package com.betaforge.auth;

import com.betaforge.config.ApiException;
import com.betaforge.user.ProfileType;
import com.betaforge.user.User;
import com.betaforge.user.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.regex.Pattern;

@Service
public class AuthService {
    private static final Pattern PASSWORD = Pattern.compile("^(?=.*[A-Z])(?=.*\\d).{8,}$");
    private static final String TAKEN = "This email is already registered.";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final MailService mail;
    private final Clock clock;

    public AuthService(UserRepository users, PasswordEncoder encoder, TokenService tokens,
                       MailService mail, Clock clock) {
        this.users = users;
        this.encoder = encoder;
        this.tokens = tokens;
        this.mail = mail;
        this.clock = clock;
    }

    @Transactional
    public void register(RegisterRequest request) {
        checkPassword(request.password());
        int age = Period.between(request.birthdate(), LocalDate.now(clock)).getYears();
        if (age < 18) {
            throw bad("You must be at least 18 years old to register in BetaForge.");
        }
        if (age > 120) {
            throw bad("Please enter a valid birthdate.");
        }
        boolean developer = request.profileType() == ProfileType.DEVELOPER;
        if (developer && (request.mainProject() == null || request.mainProject().isBlank())) {
            throw bad("Please specify your main project name.");
        }
        if (users.findByEmail(request.email()).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, TAKEN);
        }

        User user = new User(request.email(), encoder.encode(request.password()), request.firstName().trim(),
                request.lastName().trim(), request.birthdate(), request.profileType());
        if (developer) {
            boolean studio = "studio".equals(request.devType());
            user.setDevType(studio ? "studio" : "independent");
            user.setStudioName(studio ? request.studioName() : null);
            user.setMainProject(request.mainProject().trim());
        }
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new ApiException(HttpStatus.CONFLICT, TAKEN);
        }
        mail.sendVerification(user.getEmail(), tokens.issue(user, TokenType.VERIFY));
    }

    @Transactional
    public void verifyEmail(String token) {
        tokens.consume(token, TokenType.VERIFY).verifyEmail();
    }

    @Transactional
    public void forgotPassword(String email) {
        users.findByEmail(RegisterRequest.normalizeEmail(email == null ? "" : email))
                .ifPresent(user -> mail.sendPasswordReset(user.getEmail(), tokens.issue(user, TokenType.RESET)));
    }

    @Transactional
    public void resetPassword(String token, String password) {
        checkPassword(password);
        User user = tokens.consume(token, TokenType.RESET);
        user.setPasswordHash(encoder.encode(password));
        user.verifyEmail();
        tokens.invalidate(user, TokenType.RESET);
    }

    private static void checkPassword(String password) {
        // BCrypt only reads the first 72 bytes and rejects longer input.
        if (password == null || !PASSWORD.matcher(password).matches()
                || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw bad("Password must be 8 to 72 characters long, with at least one uppercase letter and one number.");
        }
    }

    private static ApiException bad(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }
}
