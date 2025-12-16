package com.example.ticketero.service;

import com.example.ticketero.model.dto.AdvisorResponse;
import com.example.ticketero.model.entity.Advisor;
import com.example.ticketero.model.enums.AdvisorStatus;
import com.example.ticketero.repository.AdvisorRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class AdvisorService {

    private final AdvisorRepository advisorRepository;

    public List<AdvisorResponse> findAll() {
        return advisorRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public Optional<Advisor> findAvailableAdvisor() {
        return advisorRepository.findAvailableAdvisorsOrderByWorkload()
                .stream()
                .findFirst();
    }

    public long countByStatus(AdvisorStatus status) {
        return advisorRepository.countByStatus(status);
    }

    @Transactional
    public void updateStatus(Long advisorId, AdvisorStatus newStatus) {
        Advisor advisor = advisorRepository.findById(advisorId)
                .orElseThrow(() -> new RuntimeException("Advisor not found: " + advisorId));

        advisor.setStatus(newStatus);
        log.info("Advisor {} status updated to {}", advisor.getName(), newStatus);
    }

    private AdvisorResponse toResponse(Advisor advisor) {
        return new AdvisorResponse(
                advisor.getId(),
                advisor.getName(),
                advisor.getEmail(),
                advisor.getStatus(),
                advisor.getModuleNumber(),
                advisor.getAssignedTicketsCount(),
                advisor.getCreatedAt(),
                advisor.getUpdatedAt()
        );
    }
}