package com.fixloop.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Product details extracted from an uploaded invoice by Gemini. */
public record InvoiceExtractionResponse(
        String name,
        String category,
        BigDecimal price,
        LocalDate purchaseDate,
        LocalDate warrantyEndDate,
        Integer expectedLifespanMonths,
        String notes) {
}
