package com.fixloop.service;

import com.fixloop.entity.Product;
import com.fixloop.entity.RepairRequest;
import com.fixloop.entity.RepairStatus;
import com.fixloop.entity.Role;
import com.fixloop.entity.Technician;
import com.fixloop.entity.User;
import com.fixloop.repository.RepairRequestRepository;
import com.fixloop.repository.TechnicianRepository;
import com.fixloop.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TechnicianServiceTest {

    @Mock TechnicianRepository technicians;
    @Mock UserRepository users;
    @Mock RepairRequestRepository repairs;
    @Mock PasswordEncoder encoder;
    @InjectMocks TechnicianService service;

    @Test
    void deleteUnassignsOpenRepairsAndDeletesTechnicianAndUser() {
        User techUser = new User();
        techUser.setId(7L);
        techUser.setRole(Role.TECHNICIAN);
        Technician tech = new Technician();
        tech.setId(3L);
        tech.setUser(techUser);

        RepairRequest assigned = repair(10L, RepairStatus.ASSIGNED, techUser, BigDecimal.valueOf(1200));
        RepairRequest completed = repair(11L, RepairStatus.COMPLETED, techUser, BigDecimal.valueOf(900));

        when(technicians.findByUserId(7L)).thenReturn(Optional.of(tech));
        when(repairs.findByTechnicianIdOrderByIdAsc(7L)).thenReturn(List.of(assigned, completed));

        service.delete(7L);

        assertNull(assigned.getTechnician());
        assertNull(assigned.getEstimatedCost());
        assertEquals(RepairStatus.REQUESTED, assigned.getStatus());

        assertNull(completed.getTechnician());
        assertEquals(RepairStatus.COMPLETED, completed.getStatus());

        verify(technicians).delete(tech);
        verify(technicians).flush();
        verify(users).delete(techUser);
    }

    @Test
    void deleteRejectsTechnicianWithInProgressRepair() {
        User techUser = new User();
        techUser.setId(7L);
        Technician tech = new Technician();
        tech.setUser(techUser);

        RepairRequest inProgress = repair(12L, RepairStatus.IN_PROGRESS, techUser, BigDecimal.valueOf(1500));

        when(technicians.findByUserId(7L)).thenReturn(Optional.of(tech));
        when(repairs.findByTechnicianIdOrderByIdAsc(7L)).thenReturn(List.of(inProgress));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.delete(7L));
        assertEquals(HttpStatus.CONFLICT, HttpStatus.valueOf(ex.getStatusCode().value()));
    }

    @Test
    void deleteThrowsNotFoundForMissingTechnician() {
        when(technicians.findByUserId(999L)).thenReturn(Optional.empty());
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.delete(999L));
        assertEquals(HttpStatus.NOT_FOUND, HttpStatus.valueOf(ex.getStatusCode().value()));
    }

    @Test
    void resetPasswordEncodesAndUpdatesUserPassword() {
        User techUser = new User();
        techUser.setId(7L);
        Technician tech = new Technician();
        tech.setUser(techUser);

        when(technicians.findByUserId(7L)).thenReturn(Optional.of(tech));
        when(encoder.encode("newsecret123")).thenReturn("$2a$10$encoded");

        service.resetPassword(7L, "newsecret123");

        assertEquals("$2a$10$encoded", techUser.getPassword());
    }

    private static RepairRequest repair(long id, RepairStatus status, User tech, BigDecimal estimate) {
        RepairRequest r = new RepairRequest();
        r.setId(id);
        r.setProduct(new Product());
        r.setStatus(status);
        r.setTechnician(tech);
        r.setEstimatedCost(estimate);
        return r;
    }
}
