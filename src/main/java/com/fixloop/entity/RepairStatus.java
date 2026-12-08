package com.fixloop.entity;

/** The life of a repair. The allowed moves are enforced here, in one place. */
public enum RepairStatus {
    REQUESTED, ASSIGNED, ESTIMATE_SENT, APPROVED, IN_PROGRESS, COMPLETED, CANCELLED;

    public boolean canMoveTo(RepairStatus next) {
        return switch (this) {
            case REQUESTED -> next == ASSIGNED || next == CANCELLED;
            case ASSIGNED -> next == ESTIMATE_SENT || next == REQUESTED || next == CANCELLED;
            case ESTIMATE_SENT -> next == APPROVED || next == CANCELLED;
            case APPROVED -> next == IN_PROGRESS || next == CANCELLED;
            case IN_PROGRESS -> next == COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
    }

    public boolean isOpen() {
        return this != COMPLETED && this != CANCELLED;
    }
}
