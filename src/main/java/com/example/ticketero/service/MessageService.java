package com.example.ticketero.service;

import com.example.ticketero.model.entity.Mensaje;
import com.example.ticketero.model.enums.MessageTemplate;
import com.example.ticketero.repository.MensajeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class MessageService {

    private final MensajeRepository mensajeRepository;

    @Transactional
    public void scheduleMessage(Long ticketId, MessageTemplate template, LocalDateTime scheduledTime) {
        log.info("Scheduling message {} for ticket {} at {}", template, ticketId, scheduledTime);

        Mensaje mensaje = Mensaje.builder()
                .ticketId(ticketId)
                .plantilla(template)
                .estadoEnvio("PENDIENTE")
                .fechaProgramada(scheduledTime)
                .intentos(0)
                .build();

        mensajeRepository.save(mensaje);
    }

    public List<Mensaje> getPendingMessages() {
        return mensajeRepository.findPendingMessages(LocalDateTime.now());
    }

    @Transactional
    public void markAsSent(Long messageId, String telegramMessageId) {
        Mensaje mensaje = mensajeRepository.findById(messageId)
                .orElseThrow(() -> new RuntimeException("Message not found: " + messageId));

        mensaje.setEstadoEnvio("ENVIADO");
        mensaje.setFechaEnvio(LocalDateTime.now());
        mensaje.setTelegramMessageId(telegramMessageId);

        log.info("Message {} marked as sent", messageId);
    }

    @Transactional
    public void markAsFailed(Long messageId) {
        Mensaje mensaje = mensajeRepository.findById(messageId)
                .orElseThrow(() -> new RuntimeException("Message not found: " + messageId));

        mensaje.setEstadoEnvio("FALLIDO");
        mensaje.setIntentos(mensaje.getIntentos() + 1);

        log.warn("Message {} marked as failed, attempts: {}", messageId, mensaje.getIntentos());
    }
}