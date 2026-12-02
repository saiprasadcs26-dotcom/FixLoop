package com.fixloop.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** One repair, with the product details the screens need. recommendation is filled while an estimate waits for approval. */
public record RepairResponse(
        Long id,
        Long productId,
        String productName,
        String category,
        BigDecimal price,
        LocalDate purchaseDate,
        LocalDate warrantyEndDate,
        Integer expectedLifespanMonths,
        Long ownerId,
        String ownerName,
        Long technicianId,
        String technicianName,
        String issue,
        String status,
        BigDecimal estimatedCost,
        BigDecimal finalCost,
        Integer rating,
        String feedbackComment,
        LocalDateTime createdAt,
        LocalDateTime completedAt,
        RecommendationResponse recommendation) {
}
