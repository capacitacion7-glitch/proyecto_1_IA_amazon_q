package com.example.ticketero.model.enums;

/**
 * Estados posibles de un asesor
 */
public enum AdvisorStatus {
    AVAILABLE,
    BUSY,
    OFFLINE;

    public boolean canReceiveAssignments() {
        return this == AVAILABLE;
    }
}