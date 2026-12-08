package com.fixloop.service;

import com.fixloop.entity.PasswordResetToken;
import com.fixloop.entity.Role;
import com.fixloop.entity.User;
import com.fixloop.repository.PasswordResetTokenRepository;
import com.fixloop.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock UserRepository users;
    @Mock PasswordResetTokenRepository tokens;
    @Mock ObjectProvider<JavaMailSender> mailProvider;
    @Mock JavaMailSender mailSender;

    private PasswordEncoder encoder;
    private PasswordResetService service;

    @BeforeEach
    void setUp() {
        encoder = new BCryptPasswordEncoder();
        service = new PasswordResetService(users, tokens, encoder, mailProvider);
        ReflectionTestUtils.setField(service, "mailHost", "smtp.gmail.com");
        ReflectionTestUtils.setField(service, "mailFrom", "noreply@fixloop.local");
        ReflectionTestUtils.setField(service, "baseUrl", "http://localhost:8080");
    }

    @Test
    void requestResetSendsEmailWithResetLinkForActiveUser() {
        User u = new User();
        u.setId(6L);
        u.setName("Customer");
        u.setEmail("user@example.com");
        u.setRole(Role.CUSTOMER);

        when(mailProvider.getIfAvailable()).thenReturn(mailSender);
        when(users.findByEmail("user@example.com")).thenReturn(Optional.of(u));

        service.requestReset("user@example.com");

        verify(tokens).deleteByUserId(6L);
        verify(tokens).flush();
        ArgumentCaptor<PasswordResetToken> tokenCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(tokens).save(tokenCaptor.capture());
        assertEquals(64, tokenCaptor.getValue().getTokenHash().length());

        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mailCaptor.capture());
        assertTrue(mailCaptor.getValue().getText().contains("FixLoop app"));
        assertTrue(mailCaptor.getValue().getText().contains("30 minutes"));
    }

    @Test
    void requestResetSilentlyIgnoresUnknownEmail() {
        when(mailProvider.getIfAvailable()).thenReturn(mailSender);
        when(users.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        service.requestReset("missing@example.com");

        verifyNoInteractions(tokens);
        verifyNoInteractions(mailSender);
    }

    @Test
    void resetPasswordUpdatesHashAndMarksTokenUsed() {
        User u = new User();
        u.setId(6L);
        u.setPassword(encoder.encode("oldpass"));

        PasswordResetToken token = new PasswordResetToken();
        token.setUser(u);
        token.setTokenHash(PasswordResetService.sha256("raw-token-123"));
        token.setExpiresAt(LocalDateTime.now().plusMinutes(15));

        when(tokens.findByTokenHash(PasswordResetService.sha256("raw-token-123")))
                .thenReturn(Optional.of(token));

        service.resetPassword("raw-token-123", "newpass123");

        assertTrue(encoder.matches("newpass123", u.getPassword()));
        assertNotNull(token.getUsedAt());
    }

    @Test
    void expiredTokenIsRejected() {
        PasswordResetToken token = new PasswordResetToken();
        token.setTokenHash(PasswordResetService.sha256("expired"));
        token.setExpiresAt(LocalDateTime.now().minusMinutes(1));

        when(tokens.findByTokenHash(PasswordResetService.sha256("expired")))
                .thenReturn(Optional.of(token));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.resetPassword("expired", "newpass123"));
        assertEquals(HttpStatus.BAD_REQUEST, HttpStatus.valueOf(ex.getStatusCode().value()));
    }
}
