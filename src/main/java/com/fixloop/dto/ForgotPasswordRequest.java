package com.fixloop.dto;

import com.fixloop.validation.ValidEmail;
import jakarta.validation.constraints.NotBlank;

public record ForgotPasswordRequest(@NotBlank @ValidEmail String email) {
}
