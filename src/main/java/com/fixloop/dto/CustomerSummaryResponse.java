package com.fixloop.dto;

import java.time.LocalDateTime;

public record CustomerSummaryResponse(
        Long id,
        String name,
        String email,
        long productCount,
        long repairCount,
        boolean blocked,
        LocalDateTime createdAt) {
}
