package com.fixloop.service;

import com.fixloop.dto.TechnicianCreateRequest;
import com.fixloop.dto.TechnicianResponse;
import com.fixloop.entity.RepairRequest;
import com.fixloop.entity.RepairStatus;
import com.fixloop.entity.Role;
import com.fixloop.entity.Technician;
import com.fixloop.entity.User;
import com.fixloop.repository.RepairRequestRepository;
import com.fixloop.repository.TechnicianRepository;
import com.fixloop.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TechnicianService {

    private final TechnicianRepository technicians;
    private final UserRepository users;
    private final RepairRequestRepository repairs;
    private final PasswordEncoder encoder;

    @Transactional(readOnly = true)
    public List<TechnicianResponse> list() {
        return technicians.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public TechnicianResponse create(TechnicianCreateRequest r) {
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That email is already registered.");
        }
        User u = new User();
        u.setName(r.name().trim());
        u.setEmail(email);
        u.setPassword(encoder.encode(r.password()));
        u.setRole(Role.TECHNICIAN);
        users.save(u);

        Technician t = new Technician();
        t.setUser(u);
        t.setSkills(r.skills());
        technicians.save(t);
        return toResponse(t);
    }

    @Transactional
    public TechnicianResponse toggleBlock(Long userId) {
        Technician t = technicians.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Technician not found."));
        t.getUser().setBlocked(!t.getUser().isBlocked());
        return toResponse(t);
    }

    @Transactional
    public void resetPassword(Long userId, String newPassword) {
        Technician t = technicians.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Technician not found."));
        t.getUser().setPassword(encoder.encode(newPassword));
    }

    @Transactional
    public void delete(Long userId) {
        Technician t = technicians.findByUserId(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Technician not found."));

        List<RepairRequest> techRepairs = repairs.findByTechnicianIdOrderByIdAsc(userId);
        boolean hasInProgress = techRepairs.stream()
                .anyMatch(r -> r.getStatus() == RepairStatus.IN_PROGRESS);
        if (hasInProgress) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Cannot delete a technician with repairs in progress. Complete or cancel them first.");
        }

        for (RepairRequest r : techRepairs) {
            r.setTechnician(null);
            if (r.getStatus() == RepairStatus.ASSIGNED
                    || r.getStatus() == RepairStatus.ESTIMATE_SENT
                    || r.getStatus() == RepairStatus.APPROVED) {
                r.setEstimatedCost(null);
                r.setStatus(RepairStatus.REQUESTED);
            }
        }

        User user = t.getUser();
        technicians.delete(t);
        technicians.flush();
        users.delete(user);
    }

    private TechnicianResponse toResponse(Technician t) {
        User u = t.getUser();
        return new TechnicianResponse(u.getId(), u.getName(), u.getEmail(), t.getSkills(),
                t.getRating(), t.getRatingCount(), u.isBlocked());
    }
}
