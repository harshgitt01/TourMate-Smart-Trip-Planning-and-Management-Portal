package com.travel.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final String frontendUrl;
    private final String from;
    private final boolean logResetLinks;

    public EmailService(JavaMailSender mailSender,
                        @Value("${app.frontend-url}") String frontendUrl,
                        @Value("${spring.mail.username:}") String from,
                        @Value("${app.mail.log-reset-links:false}") boolean logResetLinks) {
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl;
        this.from = from;
        this.logResetLinks = logResetLinks;
    }

    /** Sends in the background, so response time doesn't reveal whether the account exists. */
    public void sendResetEmail(String to, String token) {
        String link = frontendUrl + "/reset-password?token=" + token;
        if (logResetLinks) {
            log.info("Password reset link (LOG_RESET_LINKS is on): {}", link);
        }
        if (from.isBlank()) {
            log.warn("MAIL_USERNAME is not set, so the password reset email was not sent");
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(to);
        message.setSubject("Reset your TourMate password");
        message.setText("Use this link to choose a new password. It works for 15 minutes.\n\n" + link
                + "\n\nIf you didn't ask for this, you can ignore this email.");
        CompletableFuture.runAsync(() -> {
            try {
                mailSender.send(message);
            } catch (MailException e) {
                log.error("Password reset email could not be sent", e);
            }
        });
    }
}
