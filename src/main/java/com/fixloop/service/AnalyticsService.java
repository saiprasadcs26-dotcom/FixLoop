package com.fixloop.service;

import com.fixloop.dto.AnalyticsResponse;
import com.fixloop.entity.Role;
import com.fixloop.repository.ProductRepository;
import com.fixloop.repository.RepairRequestRepository;
import com.fixloop.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AnalyticsService {

    private final UserRepository users;
    private final ProductRepository products;
    private final RepairRequestRepository repairs;

    @Transactional(readOnly = true)
    public AnalyticsResponse overview() {
        Map<String, Long> byCategory = new LinkedHashMap<>();
        repairs.countByCategory().forEach(row ->
                byCategory.put(row[0] == null ? "Other" : row[0].toString(), ((Number) row[1]).longValue()));

        Map<String, Long> byStatus = new LinkedHashMap<>();
        repairs.countByStatus().forEach(row -> byStatus.put(row[0].toString(), ((Number) row[1]).longValue()));

        // last six months, oldest first, including months with no repairs
        Map<String, Long> byMonth = new LinkedHashMap<>();
        YearMonth now = YearMonth.now();
        for (int i = 5; i >= 0; i--) byMonth.put(now.minusMonths(i).toString(), 0L);
        LocalDateTime from = now.minusMonths(5).atDay(1).atStartOfDay();
        repairs.createdSince(from).forEach(t -> byMonth.computeIfPresent(YearMonth.from(t).toString(), (k, v) -> v + 1));

        Double avg = repairs.averageFinalCost();
        return new AnalyticsResponse(users.countByRole(Role.CUSTOMER), products.count(), repairs.count(),
                avg == null ? 0 : Math.round(avg), byCategory, byStatus, byMonth);
    }
}
