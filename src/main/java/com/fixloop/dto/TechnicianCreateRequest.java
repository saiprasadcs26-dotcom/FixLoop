package com.fixloop.dto;

import com.fixloop.validation.ValidEmail;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TechnicianCreateRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @ValidEmail @Size(max = 100) String email,
        @NotBlank @Size(min = 6, max = 100, message = "must have at least 6 characters") String password,
        @Size(max = 255) String skills) {
}
