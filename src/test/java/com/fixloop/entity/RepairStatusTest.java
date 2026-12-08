package com.fixloop.entity;

import org.junit.jupiter.api.Test;

import static com.fixloop.entity.RepairStatus.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepairStatusTest {

    @Test
    void happyPathIsAllowedStepByStep() {
        assertTrue(REQUESTED.canMoveTo(ASSIGNED));
        assertTrue(ASSIGNED.canMoveTo(ESTIMATE_SENT));
        assertTrue(ESTIMATE_SENT.canMoveTo(APPROVED));
        assertTrue(APPROVED.canMoveTo(IN_PROGRESS));
        assertTrue(IN_PROGRESS.canMoveTo(COMPLETED));
    }

    @Test
    void cannotSkipSteps() {
        assertFalse(REQUESTED.canMoveTo(COMPLETED));
        assertFalse(ASSIGNED.canMoveTo(IN_PROGRESS));
        assertFalse(ESTIMATE_SENT.canMoveTo(COMPLETED));
    }

    @Test
    void finishedRepairsNeverMove() {
        for (RepairStatus next : RepairStatus.values()) {
            assertFalse(COMPLETED.canMoveTo(next));
            assertFalse(CANCELLED.canMoveTo(next));
        }
    }

    @Test
    void technicianCanReturnAJobToRequested() {
        assertTrue(ASSIGNED.canMoveTo(REQUESTED));
    }

    @Test
    void approvedRepairCanBeCancelledBeforeWorkStarts() {
        assertTrue(APPROVED.canMoveTo(CANCELLED));
        assertFalse(IN_PROGRESS.canMoveTo(CANCELLED));
    }

    @Test
    void openStatuses() {
        assertTrue(IN_PROGRESS.isOpen());
        assertFalse(COMPLETED.isOpen());
        assertFalse(CANCELLED.isOpen());
    }
}
