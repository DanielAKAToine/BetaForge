package com.betaforge.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailService {
    private static final Logger log = LoggerFactory.getLogger(MailService.class);

    private final JavaMailSender sender;
    private final String frontendUrl;
    private final String from;

    public MailService(JavaMailSender sender, @Value("${betaforge.frontend-url}") String frontendUrl,
                       @Value("${betaforge.mail-from}") String from) {
        this.from = from;
        this.sender = sender;
        this.frontendUrl = frontendUrl;
    }

    void sendVerification(String to, String token) {
        send(to, "Confirm your BetaForge account",
                "Confirm your email to start using BetaForge:\n" + frontendUrl + "/verify-email?token=" + token);
    }

    void sendPasswordReset(String to, String token) {
        send(to, "Reset your BetaForge password",
                "Choose a new password (link valid for 1 hour):\n" + frontendUrl + "/reset-password?token=" + token);
    }

    public void sendNewApplication(String to, String projectName) {
        send(to, "New application for " + projectName,
                "Someone wants to test " + projectName + ". See the application:\n" + frontendUrl + "/applications");
    }

    public void sendDecision(String to, String projectName, boolean approved) {
        String link = frontendUrl + "/myapplications";
        if (approved) {
            send(to, "You were accepted to test " + projectName, "Your key is waiting for you:\n" + link);
        } else {
            send(to, "Your application for " + projectName,
                    "The developer did not select you this time. See your applications:\n" + link);
        }
    }

    private void send(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        try {
            sender.send(message);
        } catch (MailException e) {
            // Not rethrown: an error only for existing accounts would reveal which emails exist.
            // "Forgot password" recovers an account whose confirmation email was lost.
            log.error("Could not send email", e);
        }
    }
}
