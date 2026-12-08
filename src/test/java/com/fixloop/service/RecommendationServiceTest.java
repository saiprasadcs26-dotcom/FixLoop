package com.fixloop.service;

import com.fixloop.dto.RecommendationResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecommendationServiceTest {

    private static final BigDecimal PRICE = BigDecimal.valueOf(50000);

    @Test
    void youngProductWithCheapRepairIsRepaired() {
        RecommendationResponse r = RecommendationService.evaluate(PRICE, 12, 48, 0, BigDecimal.valueOf(3000));
        assertTrue(r.repair());
    }

    @Test
    void expensiveRepairOnAnAgingProductSaysReplace() {
        // 40 of 48 months used, so the value is about 8,333; a 6,000 repair is more than half of it
        RecommendationResponse r = RecommendationService.evaluate(PRICE, 40, 48, 0, BigDecimal.valueOf(6000));
        assertFalse(r.repair());
    }

    @Test
    void threeOrMoreRepairsSaysReplace() {
        RecommendationResponse r = RecommendationService.evaluate(PRICE, 12, 48, 3, null);
        assertFalse(r.repair());
        assertEquals(1, r.reasons().size());
    }

    @Test
    void pastLifespanSaysReplace() {
        RecommendationResponse r = RecommendationService.evaluate(PRICE, 60, 48, 0, null);
        assertFalse(r.repair());
    }

    @Test
    void valueNeverDropsBelowTenPercent() {
        RecommendationResponse r = RecommendationService.evaluate(PRICE, 200, 48, 0, null);
        assertEquals(0, r.currentValue().compareTo(BigDecimal.valueOf(5000)));
    }

    @Test
    void negativeAgeAndZeroLifespanAreClampedSafely() {
        RecommendationResponse r = RecommendationService.evaluate(PRICE, -5, 0, 0, null);
        assertEquals(0, r.currentValue().compareTo(PRICE));
        assertTrue(r.repair());
    }
}
