package com.fixloop.service;

import com.fixloop.dto.RecommendationResponse;
import com.fixloop.entity.Product;
import com.fixloop.entity.RepairStatus;
import com.fixloop.repository.RepairRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Decides "repair or replace". Start with simple rules you can explain, improve them with real data later. */
@Service
@RequiredArgsConstructor
public class RecommendationService {

    private final RepairRequestRepository repairs;

    public RecommendationResponse forProduct(Product p, BigDecimal repairCost) {
        long ageMonths = p.getPurchaseDate() == null ? 0
                : Math.max(0, ChronoUnit.MONTHS.between(p.getPurchaseDate(), LocalDate.now()));
        int lifespan = p.getExpectedLifespanMonths() != null && p.getExpectedLifespanMonths() > 0
                ? p.getExpectedLifespanMonths() : 48;
        BigDecimal price = p.getPrice() != null ? p.getPrice() : BigDecimal.ZERO;
        int completed = (int) repairs.countByProductIdAndStatus(p.getId(), RepairStatus.COMPLETED);
        return evaluate(price, ageMonths, lifespan, completed, repairCost);
    }

    /** Pure function (no database), so it is easy to unit test. */
    public static RecommendationResponse evaluate(BigDecimal price, long ageMonths, int lifespanMonths,
                                                  int completedRepairs, BigDecimal repairCost) {
        BigDecimal safePrice = price != null && price.signum() >= 0 ? price : BigDecimal.ZERO;
        long safeAge = Math.max(0, ageMonths);
        int safeLifespan = Math.max(1, lifespanMonths);
        double used = (double) safeAge / safeLifespan;
        BigDecimal value = safePrice.multiply(BigDecimal.valueOf(Math.max(0.1, 1 - used)))
                .setScale(0, RoundingMode.HALF_UP);

        List<String> why = new ArrayList<>();
        if (repairCost != null && repairCost.signum() > 0
                && repairCost.compareTo(value.multiply(BigDecimal.valueOf(0.5))) > 0) {
            why.add("The repair cost of " + money(repairCost)
                    + " is more than half the product's current value (" + money(value) + ").");
        }
        if (completedRepairs >= 3) {
            why.add("It has already been repaired " + completedRepairs + " times.");
        }
        if (used >= 1) {
            why.add("It is past its expected lifespan.");
        }
        if (!why.isEmpty()) {
            return new RecommendationResponse(false, why, value);
        }
        return new RecommendationResponse(true, List.of(
                "Its current value is about " + money(value) + " and it has had " + completedRepairs
                        + " repair" + (completedRepairs == 1 ? "" : "s") + ".",
                "Repairing is the better choice."), value);
    }

    private static String money(BigDecimal amount) {
        return "₹" + NumberFormat.getIntegerInstance(Locale.forLanguageTag("en-IN")).format(amount);
    }
}
