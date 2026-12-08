package com.fixloop.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

/**
 * Shared email format validator used by both Jakarta Bean Validation (@ValidEmail)
 * and the Swing frontend forms.
 */
public final class EmailValidator implements ConstraintValidator<ValidEmail, String> {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9](?:[A-Za-z0-9._%+-]*[A-Za-z0-9])?@"
                    + "(?:[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?\\.)+"
                    + "[A-Za-z]{2,24}$"
    );

    public static boolean isValid(String raw) {
        if (raw == null) return false;
        String email = raw.trim();
        if (email.isEmpty() || email.length() > 100 || email.contains("..")) {
            return false;
        }
        return EMAIL_PATTERN.matcher(email).matches();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true; // @NotBlank handles blank/null checks
        }
        return isValid(value);
    }
}
