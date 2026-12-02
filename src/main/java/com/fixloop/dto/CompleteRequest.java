package com.fixloop.dto;

import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record CompleteRequest(@PositiveOrZero BigDecimal finalCost) {
}
