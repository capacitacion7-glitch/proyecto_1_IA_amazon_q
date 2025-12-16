package com.example.ticketero.repository;

import com.example.ticketero.model.entity.Advisor;
import com.example.ticketero.model.enums.AdvisorStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AdvisorRepository extends JpaRepository<Advisor, Long> {

    List<Advisor> findByStatus(AdvisorStatus status);

    Optional<Advisor> findByEmail(String email);

    long countByStatus(AdvisorStatus status);

    @Query("""
        SELECT a FROM Advisor a 
        WHERE a.status = 'AVAILABLE' 
        ORDER BY a.assignedTicketsCount ASC, a.id ASC
        """)
    List<Advisor> findAvailableAdvisorsOrderByWorkload();

    boolean existsByEmail(String email);
}