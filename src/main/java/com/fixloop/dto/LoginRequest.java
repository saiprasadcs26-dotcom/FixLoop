package com.fixloop.dto;

import com.fixloop.validation.ValidEmail;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank @ValidEmail String email, @NotBlank String password) {
}
