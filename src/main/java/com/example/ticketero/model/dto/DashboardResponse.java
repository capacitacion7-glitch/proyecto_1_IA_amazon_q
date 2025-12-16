package com.example.ticketero.model.dto;

import java.util.List;

public record DashboardResponse(
    Integer totalTicketsEnEspera,
    Integer totalTicketsAtendiendo,
    Integer totalAdvisorsAvailable,
    Integer totalAdvisorsBusy,
    List<QueueStatsResponse> queueStats,
    List<AdvisorResponse> advisors
) {}