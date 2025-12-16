package com.example.ticketero.service;

import com.example.ticketero.model.enums.QueueType;
import com.example.ticketero.model.enums.TicketStatus;
import com.example.ticketero.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class QueueService {

    private final TicketRepository ticketRepository;

    public int getNextPosition(QueueType queueType) {
        long waitingCount = ticketRepository.countByQueueTypeAndStatus(queueType, TicketStatus.EN_ESPERA);
        return (int) waitingCount + 1;
    }

    public int calculateEstimatedWait(QueueType queueType, int position) {
        int avgTimePerTicket = queueType.getAvgTimeMinutes();
        return (position - 1) * avgTimePerTicket;
    }

    public long getWaitingCount(QueueType queueType) {
        return ticketRepository.countByQueueTypeAndStatus(queueType, TicketStatus.EN_ESPERA);
    }

    public long getTotalWaitingTickets() {
        long enEspera = ticketRepository.countByStatus(TicketStatus.EN_ESPERA);
        long proximo = ticketRepository.countByStatus(TicketStatus.PROXIMO);
        return enEspera + proximo;
    }

    public long getTotalActiveTickets() {
        return ticketRepository.countByStatus(TicketStatus.ATENDIENDO);
    }
}