package com.fixloop.service;

import com.fixloop.dto.RecommendationResponse;
import com.fixloop.dto.RepairResponse;
import com.fixloop.entity.*;
import com.fixloop.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** The repair workflow. Every status change goes through move(), which uses RepairStatus.canMoveTo(). */
@Service
@RequiredArgsConstructor
public class RepairService {

    private static final List<RepairStatus> OPEN = List.of(RepairStatus.REQUESTED, RepairStatus.ASSIGNED,
            RepairStatus.ESTIMATE_SENT, RepairStatus.APPROVED, RepairStatus.IN_PROGRESS);

    private final RepairRequestRepository repairs;
    private final ProductRepository products;
    private final UserRepository users;
    private final TechnicianRepository technicians;
    private final FeedbackRepository feedback;
    private final NotificationService notifications;
    private final RecommendationService recommendations;

    @Transactional(readOnly = true)
    public List<RepairResponse> list(Long userId, Role role) {
        List<RepairRequest> rs = switch (role) {
            case CUSTOMER -> repairs.findByProductOwnerIdOrderByIdAsc(userId);
            case TECHNICIAN -> repairs.findByTechnicianIdOrderByIdAsc(userId);
            case ADMIN -> repairs.findAllByOrderByIdAsc();
        };
        if (rs.isEmpty()) {
            return List.of();
        }
        Map<Long, Feedback> ratings = feedback.findByRepairIdIn(rs.stream().map(RepairRequest::getId).toList())
                .stream().collect(Collectors.toMap(f -> f.getRepair().getId(), f -> f));
        return rs.stream().map(r -> toResponse(r, ratings.get(r.getId()))).toList();
    }

    @Transactional
    public RepairResponse create(Long customerId, Long productId, String issue) {
        Product p = products.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found."));
        if (!p.getOwner().getId().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This product belongs to another user.");
        }
        if (repairs.existsByProductIdAndStatusIn(productId, OPEN)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This product already has a repair in progress.");
        }
        RepairRequest r = new RepairRequest();
        r.setProduct(p);
        r.setIssue(issue.trim());
        repairs.save(r);
        notifications.notifyAdmins("New repair request for " + p.getName() + ".");
        return toResponse(r, null);
    }

    @Transactional
    public RepairResponse assign(Long repairId, Long technicianUserId) {
        RepairRequest r = find(repairId);
        User tech = users.findById(technicianUserId)
                .filter(u -> u.getRole() == Role.TECHNICIAN)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Technician not found."));
        if (tech.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This technician is blocked.");
        }
        move(r, RepairStatus.ASSIGNED);
        r.setTechnician(tech);
        notifications.send(tech.getId(), "New job: " + r.getProduct().getName() + ".");
        return toResponse(r, null);
    }

    /** The technician turns the job down; it goes back to the admin to be reassigned. */
    @Transactional
    public RepairResponse reject(Long repairId, Long technicianId) {
        RepairRequest r = find(repairId);
        requireTechnician(r, technicianId);
        String who = r.getTechnician().getName();
        move(r, RepairStatus.REQUESTED);
        r.setTechnician(null);
        notifications.notifyAdmins(who + " rejected the job for " + r.getProduct().getName() + ". Please reassign it.");
        return toResponse(r, null);
    }

    @Transactional
    public RepairResponse estimate(Long repairId, Long technicianId, BigDecimal cost) {
        RepairRequest r = find(repairId);
        requireTechnician(r, technicianId);
        move(r, RepairStatus.ESTIMATE_SENT);
        r.setEstimatedCost(cost);
        notifications.send(r.getProduct().getOwner().getId(),
                "Estimate of ₹" + cost.stripTrailingZeros().toPlainString() + " received for " + r.getProduct().getName() + ".");
        return toResponse(r, null);
    }

    @Transactional
    public RepairResponse approve(Long repairId, Long customerId) {
        RepairRequest r = find(repairId);
        requireOwner(r, customerId);
        move(r, RepairStatus.APPROVED);
        notifications.send(r.getTechnician().getId(), "Estimate approved for " + r.getProduct().getName() + ".");
        return toResponse(r, null);
    }

    /** A customer can cancel (or reject an estimate); an admin can cancel any repair that has not started. */
    @Transactional
    public RepairResponse cancel(Long repairId, Long userId, Role role) {
        RepairRequest r = find(repairId);
        if (role == Role.CUSTOMER) requireOwner(r, userId);
        move(r, RepairStatus.CANCELLED);
        if (r.getTechnician() != null) {
            notifications.send(r.getTechnician().getId(), "The repair for " + r.getProduct().getName() + " was cancelled.");
        }
        return toResponse(r, null);
    }

    @Transactional
    public RepairResponse start(Long repairId, Long technicianId) {
        RepairRequest r = find(repairId);
        requireTechnician(r, technicianId);
        move(r, RepairStatus.IN_PROGRESS);
        return toResponse(r, null);
    }

    @Transactional
    public RepairResponse complete(Long repairId, Long technicianId) {
        return complete(repairId, technicianId, null);
    }

    @Transactional
    public RepairResponse complete(Long repairId, Long technicianId, BigDecimal finalCost) {
        RepairRequest r = find(repairId);
        requireTechnician(r, technicianId);
        move(r, RepairStatus.COMPLETED);
        r.setFinalCost(finalCost != null ? finalCost : r.getEstimatedCost());
        r.setCompletedAt(LocalDateTime.now());
        notifications.send(r.getProduct().getOwner().getId(), "Your " + r.getProduct().getName() + " repair is complete.");
        return toResponse(r, (Feedback) null);
    }

    @Transactional
    public RepairResponse addFeedback(Long repairId, Long customerId, int rating, String comment) {
        RepairRequest r = find(repairId);
        requireOwner(r, customerId);
        if (r.getStatus() != RepairStatus.COMPLETED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You can rate a repair once it is completed.");
        }
        if (feedback.existsByRepairId(repairId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already rated this repair.");
        }
        Feedback f = new Feedback();
        f.setRepair(r);
        f.setRating(rating);
        f.setComment(comment);
        feedback.save(f);

        technicians.findByUserId(r.getTechnician().getId()).ifPresent(t -> {
            int n = t.getRatingCount();
            double avg = (t.getRating() * n + rating) / (n + 1);
            t.setRating(Math.round(avg * 10) / 10.0);
            t.setRatingCount(n + 1);
        });
        return toResponse(r, f);
    }

    // ---------- helpers ----------

    private RepairRequest find(Long id) {
        return repairs.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Repair not found."));
    }

    private void requireOwner(RepairRequest r, Long customerId) {
        if (!r.getProduct().getOwner().getId().equals(customerId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This repair belongs to another user.");
        }
    }

    private void requireTechnician(RepairRequest r, Long technicianId) {
        if (r.getTechnician() == null || !r.getTechnician().getId().equals(technicianId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This job is not assigned to you.");
        }
    }

    private void move(RepairRequest r, RepairStatus next) {
        if (!r.getStatus().canMoveTo(next)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A repair that is " + label(r.getStatus()) + " cannot be changed to " + label(next) + ".");
        }
        r.setStatus(next);
    }

    private static String label(RepairStatus s) {
        return s.name().toLowerCase().replace('_', ' ');
    }

    private RepairResponse toResponse(RepairRequest r, Feedback fb) {
        return toResponse(r, fb == null ? null : fb.getRating(), fb == null ? null : fb.getComment());
    }

    private RepairResponse toResponse(RepairRequest r, Integer rating, String comment) {
        Product p = r.getProduct();
        User owner = p.getOwner();
        User tech = r.getTechnician();
        RecommendationResponse rec = r.getStatus() == RepairStatus.ESTIMATE_SENT
                ? recommendations.forProduct(p, r.getEstimatedCost()) : null;
        return new RepairResponse(r.getId(), p.getId(), p.getName(), p.getCategory(), p.getPrice(),
                p.getPurchaseDate(), p.getWarrantyEndDate(), p.getExpectedLifespanMonths(),
                owner.getId(), owner.getName(),
                tech == null ? null : tech.getId(), tech == null ? null : tech.getName(),
                r.getIssue(), r.getStatus().name(), r.getEstimatedCost(), r.getFinalCost(), rating, comment,
                r.getCreatedAt(), r.getCompletedAt(), rec);
    }
}
