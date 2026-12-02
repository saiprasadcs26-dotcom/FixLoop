package com.fixloop.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record EstimateRequest(@NotNull @Positive BigDecimal cost) {
}
