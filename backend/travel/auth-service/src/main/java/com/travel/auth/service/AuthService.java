package com.travel.auth.service;

import com.travel.auth.controller.AuthController.RegisterRequest;
import com.travel.auth.entity.Role;
import com.travel.auth.entity.User;
import com.travel.auth.repository.UserRepository;
import com.travel.common.AuthUser;
import com.travel.common.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class AuthService {

    private static final int RESET_MINUTES = 15;

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final EmailService emailService;
    private final String unusedHash;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder,
                       JwtService jwtService, EmailService emailService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.emailService = emailService;
        this.unusedHash = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public String register(RegisterRequest request) {
        String email = normalise(request.email());
        if (users.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That email already has an account. Log in instead.");
        }
        User user = users.save(User.builder()
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .email(email)
                .password(passwordEncoder.encode(request.password()))
                .role(Role.CUSTOMER)
                .build());
        return tokenFor(user);
    }

    public String login(String email, String password) {
        User user = users.findByEmail(normalise(email)).orElse(null);
        // Hash even when the account is missing, so response time doesn't reveal which emails exist.
        boolean matches = passwordEncoder.matches(password, user != null ? user.getPassword() : unusedHash);
        if (user == null || !matches) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
        return tokenFor(user);
    }

    public void forgotPassword(String email) {
        users.findByEmail(normalise(email)).ifPresent(user -> {
            String token = UUID.randomUUID().toString();
            user.setResetToken(sha256(token));
            user.setTokenExpiry(LocalDateTime.now().plusMinutes(RESET_MINUTES));
            users.save(user);
            emailService.sendResetEmail(user.getEmail(), token);
        });
    }

    public void resetPassword(String token, String newPassword) {
        User user = users.findByResetToken(sha256(token))
                .filter(u -> u.getTokenExpiry() != null && u.getTokenExpiry().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "This reset link has expired or was already used. Request a new one."));
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setResetToken(null);
        user.setTokenExpiry(null);
        users.save(user);
    }

    private String tokenFor(User user) {
        return jwtService.issue(new AuthUser(user.getId(), user.getEmail(),
                (user.getFirstName() + " " + user.getLastName()).trim(), user.getRole().name()));
    }

    private static String normalise(String email) {
        return email.trim().toLowerCase();
    }

    /** Only the hash is stored, so a leaked database can't be used to reset passwords. */
    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
