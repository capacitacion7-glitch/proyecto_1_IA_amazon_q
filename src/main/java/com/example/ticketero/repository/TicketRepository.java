package com.example.ticketero.repository;

import com.example.ticketero.model.entity.Ticket;
import com.example.ticketero.model.enums.QueueType;
import com.example.ticketero.model.enums.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByCodigoReferencia(UUID codigoReferencia);

    List<Ticket> findByStatusIn(List<TicketStatus> statuses);

    List<Ticket> findByQueueTypeAndStatusOrderByCreatedAtAsc(QueueType queueType, TicketStatus status);

    long countByStatus(TicketStatus status);

    long countByQueueTypeAndStatus(QueueType queueType, TicketStatus status);

    @Query("""
        SELECT t FROM Ticket t 
        WHERE t.status IN :statuses 
        AND t.createdAt >= :startDate 
        ORDER BY t.queueType, t.createdAt ASC
        """)
    List<Ticket> findActiveTicketsSince(
        @Param("statuses") List<TicketStatus> statuses,
        @Param("startDate") LocalDateTime startDate
    );

    @Query("""
        SELECT COUNT(t) FROM Ticket t 
        WHERE t.queueType = :queueType 
        AND t.createdAt >= CURRENT_DATE
        """)
    long countTodayByQueueType(@Param("queueType") QueueType queueType);
}