package com.example.ticketero.model.enums;

import java.util.List;

/**
 * Estados posibles de un ticket
 */
public enum TicketStatus {
    EN_ESPERA,
    PROXIMO,
    ATENDIENDO,
    COMPLETADO,
    CANCELADO,
    NO_ATENDIDO;

    public static List<TicketStatus> getActiveStatuses() {
        return List.of(EN_ESPERA, PROXIMO, ATENDIENDO);
    }

    public boolean isActive() {
        return getActiveStatuses().contains(this);
    }
}