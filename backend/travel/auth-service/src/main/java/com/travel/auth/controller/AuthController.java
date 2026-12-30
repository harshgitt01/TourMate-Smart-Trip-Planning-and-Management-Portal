package com.travel.auth.controller;

import com.travel.auth.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** There is deliberately no role here: public sign-up only creates customers. */
    public record RegisterRequest(
            @NotBlank(message = "Enter your first name.") @Size(max = 60) String firstName,
            @NotBlank(message = "Enter your last name.") @Size(max = 60) String lastName,
            @NotBlank(message = "Enter your email.") @Email(message = "Enter a valid email.") String email,
            @NotBlank(message = "Enter a password.")
            @Size(min = 8, max = 72, message = "Use 8 to 72 characters for the password.") String password) {
    }

    public record LoginRequest(@NotBlank(message = "Enter your email.") String email,
                               @NotBlank(message = "Enter your password.") String password) {
    }

    public record ForgotPasswordRequest(
            @NotBlank(message = "Enter your email.") @Email(message = "Enter a valid email.") String email) {
    }

    public record ResetPasswordRequest(
            @NotBlank(message = "This reset link is not valid.") String token,
            @NotBlank(message = "Enter a new password.")
            @Size(min = 8, max = 72, message = "Use 8 to 72 characters for the password.") String newPassword) {
    }

    public record AuthResponse(String accessToken) {
    }

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return new AuthResponse(authService.register(request));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return new AuthResponse(authService.login(request.email(), request.password()));
    }

    /** Gives the same answer whether or not the account exists. */
    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request.email());
        return Map.of("message", "If that email has an account, a reset link is on its way.");
    }

    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request.token(), request.newPassword());
        return Map.of("message", "Password updated. You can log in now.");
    }
}
