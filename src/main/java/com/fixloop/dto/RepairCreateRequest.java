package com.fixloop.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RepairCreateRequest(
        @NotNull Long productId,
        @NotBlank @Size(max = 2000) String issue) {
}
