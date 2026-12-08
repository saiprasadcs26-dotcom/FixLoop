package com.fixloop.validation;

import com.fixloop.dto.ForgotPasswordRequest;
import com.fixloop.dto.LoginRequest;
import com.fixloop.dto.RegisterRequest;
import com.fixloop.dto.TechnicianCreateRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmailValidatorTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void acceptsValidEmails() {
        assertTrue(EmailValidator.isValid("user@example.com"));
        assertTrue(EmailValidator.isValid("saiprasad.cs26@bmsce.ac.in"));
        assertTrue(EmailValidator.isValid("first.last+tag@sub.domain.co"));
        assertTrue(EmailValidator.isValid("a1@domain.io"));
        assertTrue(validator.validate(new RegisterRequest("User", "user@example.com", "secret123")).isEmpty());
        assertTrue(validator.validate(new LoginRequest("user@example.com", "secret123")).isEmpty());
        assertTrue(validator.validate(new ForgotPasswordRequest("user@example.com")).isEmpty());
        assertTrue(validator.validate(new TechnicianCreateRequest("Tech", "tech@example.com", "secret123", "Laptop")).isEmpty());
    }

    @Test
    void rejectsInvalidEmails() {
        for (String bad : new String[]{
                "", "   ", "plainaddress", "@example.com", "user@", "user@localhost",
                "user@domain.c", "user..name@example.com", "user@domain..com",
                "user name@example.com", ".user@example.com", "user.@example.com",
                "user@-domain.com", "user@domain-.com"
        }) {
            assertFalse(EmailValidator.isValid(bad), "Expected invalid: " + bad);
        }

        assertFalse(validator.validate(new RegisterRequest("User", "user@localhost", "secret123")).isEmpty());
        assertFalse(validator.validate(new LoginRequest("invalid-email", "secret123")).isEmpty());
        assertFalse(validator.validate(new ForgotPasswordRequest("abc@domain")).isEmpty());
        assertFalse(validator.validate(new TechnicianCreateRequest("Tech", "bad@x.y", "secret123", "")).isEmpty());
    }
}
