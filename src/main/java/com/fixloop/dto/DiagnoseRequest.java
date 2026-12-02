package com.fixloop.dto;

import jakarta.validation.constraints.Size;

/** Request to run AI repair triage for either an existing repair or a product + issue draft. */
public record DiagnoseRequest(
        Long productId,
        Long repairId,
        @Size(max = 1000) String issue) {
}
