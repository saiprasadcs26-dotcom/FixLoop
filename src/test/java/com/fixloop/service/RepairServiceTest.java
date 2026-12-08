package com.fixloop.service;

import com.fixloop.dto.RepairResponse;
import com.fixloop.entity.*;
import com.fixloop.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepairServiceTest {

    @Mock RepairRequestRepository repairs;
    @Mock ProductRepository products;
    @Mock UserRepository users;
    @Mock TechnicianRepository technicians;
    @Mock FeedbackRepository feedback;
    @Mock NotificationService notifications;
    @Mock RecommendationService recommendations;
    @InjectMocks RepairService service;

    private User user(long id, Role role, String name) {
        User u = new User();
        u.setId(id);
        u.setRole(role);
        u.setName(name);
        return u;
    }

    private Product product(User owner) {
        Product p = new Product();
        p.setId(1L);
        p.setOwner(owner);
        p.setName("Laptop");
        p.setPrice(BigDecimal.valueOf(50000));
        p.setPurchaseDate(LocalDate.now().minusMonths(10));
        p.setExpectedLifespanMonths(48);
        return p;
    }

    private RepairRequest repair(RepairStatus status, User owner, User tech) {
        RepairRequest r = new RepairRequest();
        r.setId(10L);
        r.setProduct(product(owner));
        r.setTechnician(tech);
        r.setIssue("Broken screen");
        r.setStatus(status);
        return r;
    }

    private HttpStatus statusOf(ResponseStatusException e) {
        return HttpStatus.valueOf(e.getStatusCode().value());
    }

    @Test
    void customerCannotRequestRepairForSomeoneElsesProduct() {
        when(products.findById(1L)).thenReturn(Optional.of(product(user(5, Role.CUSTOMER, "Owner"))));
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> service.create(9L, 1L, "x"));
        assertEquals(HttpStatus.FORBIDDEN, statusOf(e));
    }

    @Test
    void secondOpenRepairOnTheSameProductIsRejected() {
        when(products.findById(1L)).thenReturn(Optional.of(product(user(5, Role.CUSTOMER, "Owner"))));
        when(repairs.existsByProductIdAndStatusIn(eq(1L), anyCollection())).thenReturn(true);
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> service.create(5L, 1L, "x"));
        assertEquals(HttpStatus.CONFLICT, statusOf(e));
    }

    @Test
    void assigningMovesRepairToAssignedAndNotifiesTechnician() {
        User tech = user(7, Role.TECHNICIAN, "Ravi");
        when(repairs.findById(10L)).thenReturn(Optional.of(repair(RepairStatus.REQUESTED, user(5, Role.CUSTOMER, "Owner"), null)));
        when(users.findById(7L)).thenReturn(Optional.of(tech));

        RepairResponse res = service.assign(10L, 7L);

        assertEquals("ASSIGNED", res.status());
        assertEquals(7L, res.technicianId());
        verify(notifications).send(eq(7L), any());
    }

    @Test
    void blockedTechnicianCannotBeAssigned() {
        User tech = user(7, Role.TECHNICIAN, "Ravi");
        tech.setBlocked(true);
        when(repairs.findById(10L)).thenReturn(Optional.of(repair(RepairStatus.REQUESTED, user(5, Role.CUSTOMER, "Owner"), null)));
        when(users.findById(7L)).thenReturn(Optional.of(tech));
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> service.assign(10L, 7L));
        assertEquals(HttpStatus.CONFLICT, statusOf(e));
    }

    @Test
    void technicianCannotCompleteAJobThatWasNeverStarted() {
        User tech = user(7, Role.TECHNICIAN, "Ravi");
        when(repairs.findById(10L)).thenReturn(Optional.of(repair(RepairStatus.APPROVED, user(5, Role.CUSTOMER, "Owner"), tech)));
        ResponseStatusException e = assertThrows(ResponseStatusException.class, () -> service.complete(10L, 7L));
        assertEquals(HttpStatus.CONFLICT, statusOf(e));
    }

    @Test
    void anotherTechnicianCannotTouchTheJob() {
        User tech = user(7, Role.TECHNICIAN, "Ravi");
        when(repairs.findById(10L)).thenReturn(Optional.of(repair(RepairStatus.ASSIGNED, user(5, Role.CUSTOMER, "Owner"), tech)));
        ResponseStatusException e = assertThrows(ResponseStatusException.class,
                () -> service.estimate(10L, 99L, BigDecimal.TEN));
        assertEquals(HttpStatus.FORBIDDEN, statusOf(e));
    }

    @Test
    void adminCanCancelApprovedRepairBeforeWorkStarts() {
        User tech = user(7, Role.TECHNICIAN, "Ravi");
        when(repairs.findById(10L)).thenReturn(Optional.of(repair(RepairStatus.APPROVED, user(5, Role.CUSTOMER, "Owner"), tech)));

        RepairResponse res = service.cancel(10L, 1L, Role.ADMIN);

        assertEquals("CANCELLED", res.status());
        verify(notifications).send(eq(7L), any());
    }
}
