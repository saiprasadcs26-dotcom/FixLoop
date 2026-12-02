package com.fixloop.dto;

import java.math.BigDecimal;
import java.util.List;

/** Structured AI triage guidance for a product issue. */
public record RepairDiagnosisResponse(
        String likelyCause,
        String severity,
        List<String> diyChecks,
        BigDecimal estimatedCostMin,
        BigDecimal estimatedCostMax,
        String recommendedSkill,
        String warrantyAdvice) {
}
