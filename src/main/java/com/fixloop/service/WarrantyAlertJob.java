package com.fixloop.service;

import com.fixloop.entity.Product;
import com.fixloop.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Every morning, warns customers whose warranty ends within 30 days. Each warning is sent once. */
@Component
@RequiredArgsConstructor
public class WarrantyAlertJob {

    private static final Logger log = LoggerFactory.getLogger(WarrantyAlertJob.class);

    private final ProductRepository products;
    private final NotificationService notifications;

    @Scheduled(cron = "${app.warranty-alert-cron}")
    @Transactional
    public void sendWarrantyAlerts() {
        LocalDate today = LocalDate.now();
        List<Product> expiring = products.findByWarrantyEndDateBetween(today, today.plusDays(30));
        for (Product p : expiring) {
            long days = ChronoUnit.DAYS.between(today, p.getWarrantyEndDate());
            notifications.notifyOnce(p.getOwner().getId(),
                    "The warranty on " + p.getName() + " ends in " + days + " days. Book any free repair before then.",
                    "warranty:" + p.getId() + ":" + p.getWarrantyEndDate());
        }
        log.info("Warranty alert job checked {} products", expiring.size());
    }
}
