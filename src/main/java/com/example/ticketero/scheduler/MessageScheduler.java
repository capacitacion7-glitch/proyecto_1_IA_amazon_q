package com.example.ticketero.scheduler;

import com.example.ticketero.model.entity.Mensaje;
import com.example.ticketero.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class MessageScheduler {

    private final MessageService messageService;

    @Scheduled(fixedRate = 60000) // Cada 60 segundos
    public void processPendingMessages() {
        List<Mensaje> pendingMessages = messageService.getPendingMessages();
        
        if (pendingMessages.isEmpty()) {
            return;
        }

        log.info("Processing {} pending messages", pendingMessages.size());

        for (Mensaje mensaje : pendingMessages) {
            try {
                // Simular envío a Telegram
                String telegramMessageId = sendToTelegram(mensaje);
                messageService.markAsSent(mensaje.getId(), telegramMessageId);
                log.debug("Message {} sent successfully", mensaje.getId());
            } catch (Exception e) {
                log.error("Failed to send message {}: {}", mensaje.getId(), e.getMessage());
                messageService.markAsFailed(mensaje.getId());
            }
        }
    }

    private String sendToTelegram(Mensaje mensaje) {
        // Simulación de envío a Telegram API
        // En implementación real, aquí iría la llamada HTTP a Telegram
        log.info("Sending Telegram message: template={}, ticketId={}", 
                mensaje.getPlantilla(), mensaje.getTicketId());
        
        return "telegram_msg_" + System.currentTimeMillis();
    }
}