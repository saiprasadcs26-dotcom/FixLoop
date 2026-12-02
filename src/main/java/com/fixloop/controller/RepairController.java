package com.fixloop.controller;

import com.fixloop.dto.*;
import com.fixloop.entity.Role;
import com.fixloop.service.RepairService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Who may call what is declared right here with @PreAuthorize; the service double-checks ownership. */
@RestController
@RequestMapping("/api/repairs")
@RequiredArgsConstructor
public class RepairController {

    private final RepairService service;

    @GetMapping
    public List<RepairResponse> list(@AuthenticationPrincipal Long userId, Authentication auth) {
        return service.list(userId, roleOf(auth));
    }

    @PostMapping
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    public RepairResponse create(@AuthenticationPrincipal Long userId, @Valid @RequestBody RepairCreateRequest r) {
        return service.create(userId, r.productId(), r.issue());
    }

    @PutMapping("/{id}/assign")
    @PreAuthorize("hasRole('ADMIN')")
    public RepairResponse assign(@PathVariable Long id, @Valid @RequestBody AssignRequest r) {
        return service.assign(id, r.technicianId());
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasRole('TECHNICIAN')")
    public RepairResponse reject(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return service.reject(id, userId);
    }

    @PutMapping("/{id}/estimate")
    @PreAuthorize("hasRole('TECHNICIAN')")
    public RepairResponse estimate(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                   @Valid @RequestBody EstimateRequest r) {
        return service.estimate(id, userId, r.cost());
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasRole('CUSTOMER')")
    public RepairResponse approve(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return service.approve(id, userId);
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public RepairResponse cancel(@AuthenticationPrincipal Long userId, @PathVariable Long id, Authentication auth) {
        return service.cancel(id, userId, roleOf(auth));
    }

    @PutMapping("/{id}/start")
    @PreAuthorize("hasRole('TECHNICIAN')")
    public RepairResponse start(@AuthenticationPrincipal Long userId, @PathVariable Long id) {
        return service.start(id, userId);
    }

    @PutMapping("/{id}/complete")
    @PreAuthorize("hasRole('TECHNICIAN')")
    public RepairResponse complete(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                   @Valid @RequestBody(required = false) CompleteRequest r) {
        return service.complete(id, userId, r == null ? null : r.finalCost());
    }

    @PostMapping("/{id}/feedback")
    @PreAuthorize("hasRole('CUSTOMER')")
    @ResponseStatus(HttpStatus.CREATED)
    public RepairResponse feedback(@AuthenticationPrincipal Long userId, @PathVariable Long id,
                                   @Valid @RequestBody FeedbackRequest r) {
        return service.addFeedback(id, userId, r.rating(), r.comment());
    }

    private static Role roleOf(Authentication auth) {
        String authority = auth.getAuthorities().iterator().next().getAuthority();   // "ROLE_ADMIN"
        return Role.valueOf(authority.substring("ROLE_".length()));
    }
}
