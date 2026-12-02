package com.fixloop.config;

import com.fixloop.entity.Role;
import com.fixloop.entity.User;
import com.fixloop.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first admin from ADMIN_EMAIL and ADMIN_PASSWORD, only when no admin exists yet. */
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;

    @Value("${app.bootstrap-admin.email:}")
    private String email;

    @Value("${app.bootstrap-admin.password:}")
    private String password;

    @Override
    public void run(String... args) {
        if (email.isBlank() || users.existsByRole(Role.ADMIN)) return;
        if (password.length() < 8) {
            log.warn("ADMIN_PASSWORD must have at least 8 characters; no admin was created.");
            return;
        }
        User u = new User();
        u.setName("Administrator");
        u.setEmail(email.trim().toLowerCase());
        u.setPassword(encoder.encode(password));
        u.setRole(Role.ADMIN);
        users.save(u);
        log.info("Created the first admin account: {}", u.getEmail());
    }
}
