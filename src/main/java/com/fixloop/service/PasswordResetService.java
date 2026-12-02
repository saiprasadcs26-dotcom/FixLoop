package com.fixloop.service;

import com.fixloop.entity.PasswordResetToken;
import com.fixloop.entity.User;
import com.fixloop.repository.PasswordResetTokenRepository;
import com.fixloop.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

/** Generates expiring password reset tokens and dispatches reset emails via SMTP. */
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserRepository users;
    private final PasswordResetTokenRepository tokens;
    private final PasswordEncoder encoder;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${app.mail.from:noreply@fixloop.local}")
    private String mailFrom;

    @Value("${app.mail.base-url:http://localhost:8080}")
    private String baseUrl;

    @Transactional
    public void requestReset(String rawEmail) {
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null || mailHost == null || mailHost.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Email service is not configured. Contact your administrator.");
        }
        String email = rawEmail.trim().toLowerCase();
        User user = users.findByEmail(email).orElse(null);
        if (user == null || user.isBlocked()) {
            return;
        }

        tokens.deleteByUserId(user.getId());

        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        PasswordResetToken entity = new PasswordResetToken();
        entity.setUser(user);
        entity.setTokenHash(sha256(rawToken));
        entity.setExpiresAt(LocalDateTime.now().plusMinutes(30));
        tokens.save(entity);

        String resetLink = baseUrl.replaceAll("/+$", "") + "/?resetToken=" + rawToken;
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(mailFrom);
        msg.setTo(user.getEmail());
        msg.setSubject("FixLoop Password Reset");
        msg.setText("Hi " + user.getName() + ",\n\n"
                + "We received a request to reset your FixLoop password.\n"
                + "Open this link within 30 minutes to choose a new password:\n"
                + resetLink + "\n\n"
                + "Or paste this reset code into the Reset Password form:\n"
                + rawToken + "\n\n"
                + "If you did not request this, you can safely ignore this email.");
        try {
            sender.send(msg);
        } catch (MailException e) {
            log.warn("Failed to send password reset email to {}: {}", user.getEmail(), e.getMessage());
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Could not send reset email. Verify SMTP credentials.");
        }
    }

    @Transactional
    public void resetPassword(String rawToken, String newPassword) {
        String hash = sha256(rawToken.trim());
        PasswordResetToken token = tokens.findByTokenHash(hash)
                .filter(t -> t.getUsedAt() == null && t.getExpiresAt().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "This reset link or code is invalid or has expired."));

        User user = token.getUser();
        user.setPassword(encoder.encode(newPassword));
        token.setUsedAt(LocalDateTime.now());
    }

    static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
