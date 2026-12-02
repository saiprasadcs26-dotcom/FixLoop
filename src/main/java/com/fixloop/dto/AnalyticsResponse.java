package com.fixloop.dto;

import java.util.Map;

public record AnalyticsResponse(
        long customers,
        long products,
        long repairs,
        double averageRepairCost,
        Map<String, Long> repairsByCategory,
        Map<String, Long> repairsByStatus,
        Map<String, Long> repairsByMonth) {
}
