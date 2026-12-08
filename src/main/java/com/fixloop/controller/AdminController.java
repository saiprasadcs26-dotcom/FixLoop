package com.fixloop.controller;

import com.fixloop.dto.AnalyticsResponse;
import com.fixloop.dto.CustomerSummaryResponse;
import com.fixloop.dto.TechnicianCreateRequest;
import com.fixloop.dto.TechnicianPasswordRequest;
import com.fixloop.dto.TechnicianResponse;
import com.fixloop.entity.Role;
import com.fixloop.entity.User;
import com.fixloop.repository.ProductRepository;
import com.fixloop.repository.RepairRequestRepository;
import com.fixloop.repository.UserRepository;
import com.fixloop.service.AnalyticsService;
import com.fixloop.service.TechnicianService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Everything under /api/admin is restricted to the ADMIN role in SecurityConfig. */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AnalyticsService analytics;
    private final TechnicianService technicians;
    private final UserRepository users;
    private final ProductRepository products;
    private final RepairRequestRepository repairs;

    @GetMapping("/analytics")
    public AnalyticsResponse analytics() {
        return analytics.overview();
    }

    @GetMapping("/technicians")
    public List<TechnicianResponse> technicians() {
        return technicians.list();
    }

    @PostMapping("/technicians")
    @ResponseStatus(HttpStatus.CREATED)
    public TechnicianResponse addTechnician(@Valid @RequestBody TechnicianCreateRequest r) {
        return technicians.create(r);
    }

    @PutMapping("/technicians/{userId}/block")
    public TechnicianResponse toggleBlock(@PathVariable Long userId) {
        return technicians.toggleBlock(userId);
    }

    @PutMapping("/technicians/{userId}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetTechnicianPassword(@PathVariable Long userId,
                                        @Valid @RequestBody TechnicianPasswordRequest r) {
        technicians.resetPassword(userId, r.newPassword());
    }

    @DeleteMapping("/technicians/{userId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTechnician(@PathVariable Long userId) {
        technicians.delete(userId);
    }

    @GetMapping("/customers")
    @Transactional(readOnly = true)
    public List<CustomerSummaryResponse> customers() {
        return users.findByRole(Role.CUSTOMER).stream()
                .map(u -> new CustomerSummaryResponse(
                        u.getId(),
                        u.getName(),
                        u.getEmail(),
                        products.findByOwnerIdOrderByIdAsc(u.getId()).size(),
                        repairs.findByProductOwnerIdOrderByIdAsc(u.getId()).size(),
                        u.isBlocked(),
                        u.getCreatedAt()))
                .toList();
    }

    @PutMapping("/customers/{userId}/block")
    @Transactional
    public CustomerSummaryResponse toggleCustomerBlock(@PathVariable Long userId) {
        User u = users.findById(userId)
                .filter(x -> x.getRole() == Role.CUSTOMER)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found."));
        u.setBlocked(!u.isBlocked());
        return new CustomerSummaryResponse(
                u.getId(), u.getName(), u.getEmail(),
                products.findByOwnerIdOrderByIdAsc(u.getId()).size(),
                repairs.findByProductOwnerIdOrderByIdAsc(u.getId()).size(),
                u.isBlocked(), u.getCreatedAt());
    }
}
