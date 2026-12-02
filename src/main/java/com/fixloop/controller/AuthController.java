package com.fixloop.controller;

import com.fixloop.dto.AuthResponse;
import com.fixloop.dto.ForgotPasswordRequest;
import com.fixloop.dto.LoginRequest;
import com.fixloop.dto.RegisterRequest;
import com.fixloop.dto.ResetPasswordRequest;
import com.fixloop.entity.Role;
import com.fixloop.entity.User;
import com.fixloop.repository.UserRepository;
import com.fixloop.security.JwtService;
import com.fixloop.security.LoginRateLimiter;
import com.fixloop.service.PasswordResetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final LoginRateLimiter limiter;
    private final PasswordResetService resets;

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That email is already registered.");
        }
        User u = new User();
        u.setName(r.name().trim());
        u.setEmail(email);
        u.setPassword(encoder.encode(r.password()));
        u.setRole(Role.CUSTOMER);   // public sign-up always creates a customer
        return respond(users.save(u));
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest r, HttpServletRequest req) {
        String email = r.email().trim().toLowerCase();
        String key = req.getRemoteAddr() + ":" + email;
        limiter.check(key);

        User u = users.findByEmail(email).filter(x -> encoder.matches(r.password(), x.getPassword())).orElse(null);
        if (u == null) {
            limiter.failure(key);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }
        if (u.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account is blocked. Contact the admin.");
        }
        limiter.success(key);
        return respond(u);
    }

    /** Swaps a still-valid token for a fresh one, so an active user is not signed out. */
    @PostMapping("/refresh")
    public AuthResponse refresh(@AuthenticationPrincipal Long userId) {
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in again.");
        }
        User u = users.findById(userId).filter(x -> !x.isBlocked())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in again."));
        return respond(u);
    }

    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(@Valid @RequestBody ForgotPasswordRequest r) {
        resets.requestReset(r.email());
        return Map.of("message", "If an active account exists for that email, a password reset link has been sent.");
    }

    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(@Valid @RequestBody ResetPasswordRequest r) {
        resets.resetPassword(r.token(), r.newPassword());
        return Map.of("message", "Your password has been updated. You can now sign in.");
    }

    private AuthResponse respond(User u) {
        return new AuthResponse(jwt.generate(u), u.getId(), u.getName(), u.getEmail(), u.getRole().name());
    }
}
