package com.fixloop.controller;

import com.fixloop.dto.AuthResponse;
import com.fixloop.dto.MeResponse;
import com.fixloop.dto.PasswordChangeRequest;
import com.fixloop.dto.ProfileRequest;
import com.fixloop.dto.SkillsRequest;
import com.fixloop.entity.Role;
import com.fixloop.entity.Technician;
import com.fixloop.entity.User;
import com.fixloop.repository.TechnicianRepository;
import com.fixloop.repository.UserRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {

    private final UserRepository users;
    private final TechnicianRepository technicians;
    private final PasswordEncoder encoder;

    @GetMapping
    @Transactional(readOnly = true)
    public MeResponse me(@AuthenticationPrincipal Long userId) {
        User u = loadUser(userId);
        if (u.getRole() == Role.TECHNICIAN) {
            Technician t = technicians.findByUserId(u.getId()).orElse(null);
            return new MeResponse(u.getId(), u.getName(), u.getEmail(), u.getRole().name(),
                    t == null ? "" : t.getSkills(), t == null ? 0.0 : t.getRating(),
                    t == null ? 0 : t.getRatingCount());
        }
        return new MeResponse(u.getId(), u.getName(), u.getEmail(), u.getRole().name(), null, null, null);
    }

    @PutMapping
    @Transactional
    public AuthResponse updateName(@AuthenticationPrincipal Long userId, @Valid @RequestBody ProfileRequest r) {
        User u = loadUser(userId);
        u.setName(r.name().trim());
        return new AuthResponse(null, u.getId(), u.getName(), u.getEmail(), u.getRole().name());
    }

    @PutMapping("/skills")
    @PreAuthorize("hasRole('TECHNICIAN')")
    @Transactional
    public MeResponse updateSkills(@AuthenticationPrincipal Long userId, @Valid @RequestBody SkillsRequest r) {
        User u = loadUser(userId);
        Technician t = technicians.findByUserId(u.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Technician profile not found."));
        t.setSkills(r.skills() == null ? "" : r.skills().trim());
        return new MeResponse(u.getId(), u.getName(), u.getEmail(), u.getRole().name(),
                t.getSkills(), t.getRating(), t.getRatingCount());
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void changePassword(@AuthenticationPrincipal Long userId, @Valid @RequestBody PasswordChangeRequest r) {
        User u = loadUser(userId);
        if (!encoder.matches(r.currentPassword(), u.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Current password is wrong.");
        }
        u.setPassword(encoder.encode(r.newPassword()));
    }

    private User loadUser(Long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in again."));
    }
}
