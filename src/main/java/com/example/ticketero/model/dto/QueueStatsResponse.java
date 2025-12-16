package com.example.ticketero.model.dto;

import com.example.ticketero.model.enums.QueueType;

public record QueueStatsResponse(
    QueueType queueType,
    String displayName,
    Integer ticketsEnEspera,
    Integer avgWaitTimeMinutes,
    Integer totalTicketsToday
) {}