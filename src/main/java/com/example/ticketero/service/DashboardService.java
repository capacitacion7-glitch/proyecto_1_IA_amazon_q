package com.example.ticketero.service;

import com.example.ticketero.model.dto.AdvisorResponse;
import com.example.ticketero.model.dto.DashboardResponse;
import com.example.ticketero.model.dto.QueueStatsResponse;
import com.example.ticketero.model.enums.AdvisorStatus;
import com.example.ticketero.model.enums.QueueType;
import com.example.ticketero.model.enums.TicketStatus;
import com.example.ticketero.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class DashboardService {

    private final QueueService queueService;
    private final AdvisorService advisorService;
    private final TicketRepository ticketRepository;

    public DashboardResponse getDashboardData() {
        log.info("Generating dashboard data");

        int totalWaiting = (int) queueService.getTotalWaitingTickets();
        int totalActive = (int) queueService.getTotalActiveTickets();
        int availableAdvisors = (int) advisorService.countByStatus(AdvisorStatus.AVAILABLE);
        int busyAdvisors = (int) advisorService.countByStatus(AdvisorStatus.BUSY);

        List<QueueStatsResponse> queueStats = generateQueueStats();
        List<AdvisorResponse> advisors = advisorService.findAll();

        return new DashboardResponse(
                totalWaiting,
                totalActive,
                availableAdvisors,
                busyAdvisors,
                queueStats,
                advisors
        );
    }

    private List<QueueStatsResponse> generateQueueStats() {
        return Arrays.stream(QueueType.values())
                .map(this::createQueueStats)
                .toList();
    }

    private QueueStatsResponse createQueueStats(QueueType queueType) {
        int waitingCount = (int) queueService.getWaitingCount(queueType);
        int avgWaitTime = queueService.calculateEstimatedWait(queueType, waitingCount);
        long todayCount = ticketRepository.countTodayByQueueType(queueType);

        return new QueueStatsResponse(
                queueType,
                queueType.getDisplayName(),
                waitingCount,
                avgWaitTime,
                (int) todayCount
        );
    }
}