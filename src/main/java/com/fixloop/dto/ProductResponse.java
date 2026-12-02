package com.fixloop.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProductResponse(
        Long id,
        String name,
        String category,
        BigDecimal price,
        LocalDate purchaseDate,
        LocalDate warrantyEndDate,
        Integer expectedLifespanMonths,
        String warrantyStatus,
        long warrantyDaysLeft,
        boolean hasInvoice) {
}
