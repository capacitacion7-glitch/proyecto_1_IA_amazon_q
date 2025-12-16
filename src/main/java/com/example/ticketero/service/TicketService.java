package com.example.ticketero.service;

import com.example.ticketero.model.dto.TicketRequest;
import com.example.ticketero.model.dto.TicketResponse;
import com.example.ticketero.model.entity.Ticket;
import com.example.ticketero.model.enums.TicketStatus;
import com.example.ticketero.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class TicketService {

    private final TicketRepository ticketRepository;
    private final QueueService queueService;

    @Transactional
    public TicketResponse create(TicketRequest request) {
        log.info("Creating ticket for nationalId: {}, queueType: {}", 
                request.nationalId(), request.queueType());

        String numero = generateTicketNumber(request.queueType());
        int position = queueService.getNextPosition(request.queueType());
        int estimatedWait = queueService.calculateEstimatedWait(request.queueType(), position);

        Ticket ticket = Ticket.builder()
                .codigoReferencia(UUID.randomUUID())
                .numero(numero)
                .nationalId(request.nationalId())
                .telefono(request.telefono())
                .branchOffice(request.branchOffice())
                .queueType(request.queueType())
                .status(TicketStatus.EN_ESPERA)
                .positionInQueue(position)
                .estimatedWaitMinutes(estimatedWait)
                .build();

        Ticket saved = ticketRepository.save(ticket);
        log.info("Ticket created: {}", saved.getNumero());

        return toResponse(saved);
    }

    public Optional<TicketResponse> findByCodigoReferencia(UUID codigoReferencia) {
        return ticketRepository.findByCodigoReferencia(codigoReferencia)
                .map(this::toResponse);
    }

    @Transactional
    public void updateStatus(Long ticketId, TicketStatus newStatus) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Ticket not found: " + ticketId));

        ticket.setStatus(newStatus);
        log.info("Ticket {} status updated to {}", ticket.getNumero(), newStatus);
    }

    private String generateTicketNumber(com.example.ticketero.model.enums.QueueType queueType) {
        char prefix = queueType.getPrefix();
        long count = ticketRepository.countByQueueTypeAndStatus(queueType, TicketStatus.EN_ESPERA) + 1;
        return String.format("%c%02d", prefix, count);
    }

    private TicketResponse toResponse(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getCodigoReferencia(),
                ticket.getNumero(),
                ticket.getNationalId(),
                ticket.getTelefono(),
                ticket.getBranchOffice(),
                ticket.getQueueType(),
                ticket.getStatus(),
                ticket.getPositionInQueue(),
                ticket.getEstimatedWaitMinutes(),
                ticket.getAssignedAdvisorId(),
                ticket.getAssignedModuleNumber(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }
}