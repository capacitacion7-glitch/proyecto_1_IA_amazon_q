package com.example.ticketero.model.dto;

import com.example.ticketero.model.enums.QueueType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TicketRequest(
    @NotBlank(message = "National ID es requerido")
    @Size(max = 20, message = "National ID no puede exceder 20 caracteres")
    String nationalId,

    @Size(max = 20, message = "Teléfono no puede exceder 20 caracteres")
    @Pattern(regexp = "^[+]?[0-9\\s-()]*$", message = "Formato de teléfono inválido")
    String telefono,

    @NotBlank(message = "Sucursal es requerida")
    @Size(max = 100, message = "Sucursal no puede exceder 100 caracteres")
    String branchOffice,

    @NotNull(message = "Tipo de cola es requerido")
    QueueType queueType
) {}