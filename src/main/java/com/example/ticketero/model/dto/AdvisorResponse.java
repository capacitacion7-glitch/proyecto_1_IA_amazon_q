package com.example.ticketero.model.dto;

import com.example.ticketero.model.enums.AdvisorStatus;

import java.time.LocalDateTime;

public record AdvisorResponse(
    Long id,
    String name,
    String email,
    AdvisorStatus status,
    Integer moduleNumber,
    Integer assignedTicketsCount,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}