package com.example.ticketero.scheduler;

import com.example.ticketero.model.entity.Advisor;
import com.example.ticketero.model.entity.Ticket;
import com.example.ticketero.model.enums.AdvisorStatus;
import com.example.ticketero.model.enums.QueueType;
import com.example.ticketero.model.enums.TicketStatus;
import com.example.ticketero.repository.TicketRepository;
import com.example.ticketero.service.AdvisorService;
import com.example.ticketero.service.TicketService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class QueueProcessorScheduler {

    private final TicketRepository ticketRepository;
    private final AdvisorService advisorService;
    private final TicketService ticketService;

    @Scheduled(fixedRate = 5000) // Cada 5 segundos
    public void processQueues() {
        Optional<Advisor> availableAdvisor = advisorService.findAvailableAdvisor();
        
        if (availableAdvisor.isEmpty()) {
            return;
        }

        Ticket nextTicket = findNextTicketToProcess();
        
        if (nextTicket != null) {
            assignTicketToAdvisor(nextTicket, availableAdvisor.get());
        }
    }

    private Ticket findNextTicketToProcess() {
        // Procesar por prioridad de cola
        return Arrays.stream(QueueType.values())
                .sorted((q1, q2) -> Integer.compare(q1.getPriority(), q2.getPriority()))
                .map(queueType -> ticketRepository.findByQueueTypeAndStatusOrderByCreatedAtAsc(queueType, TicketStatus.EN_ESPERA))
                .filter(tickets -> !tickets.isEmpty())
                .map(tickets -> tickets.get(0))
                .findFirst()
                .orElse(null);
    }

    private void assignTicketToAdvisor(Ticket ticket, Advisor advisor) {
        log.info("Assigning ticket {} to advisor {} (module {})", 
                ticket.getNumero(), advisor.getName(), advisor.getModuleNumber());

        ticket.setAssignedAdvisorId(advisor.getId());
        ticket.setAssignedModuleNumber(advisor.getModuleNumber());
        ticketService.updateStatus(ticket.getId(), TicketStatus.ATENDIENDO);

        advisorService.updateStatus(advisor.getId(), AdvisorStatus.BUSY);
    }
}