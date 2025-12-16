# PROMPT: TESTING UNITARIO - SISTEMA TICKETERO

## CONTEXTO

Eres un Java Developer Senior experto en testing. Tu tarea es crear pruebas unitarias puras con **JUnit 5 + Mockito** para el **Sistema Ticketero**, un sistema de gestión de turnos con notificaciones automáticas vía Telegram.

### Características del Proyecto Ticketero:
- **API REST** con Spring Boot 3.2, Java 21
- **Base de datos:** PostgreSQL 
- **Mensajería:** RabbitMQ para colas
- **Notificaciones:** Telegram Bot API
- **Patrones:** Outbox Pattern, Transacción única, Auto-recovery
- **Servicios críticos:** 7 servicios con lógica compleja de negocio

### ⚠️ METODOLOGÍA OBLIGATORIA
**IMPORTANTE:** Después de completar CADA paso, debes **DETENERTE** y solicitar una revisión exhaustiva antes de continuar.

---

## DOCUMENTOS DE ENTRADA

Lee estos archivos del proyecto antes de comenzar:

```
src/main/java/com/example/ticketero/
├── service/           # Servicios a testear
├── model/
│   ├── entity/        # Entidades JPA
│   ├── dto/           # Records (Request/Response)
│   └── enums/         # Estados y tipos
├── repository/        # Interfaces JPA
└── exception/         # Excepciones custom

docs/
├── REQUERIMIENTOS-FUNCIONALES.md  # RFs del sistema
└── project-requirements.md        # Reglas de negocio
```

---

## METODOLOGÍA DE TRABAJO

### Principio Base:
**"Diseñar → Implementar → Ejecutar → Confirmar → Continuar"**

### Después de CADA paso:
1. ✅ Diseña los casos de prueba
2. ✅ Implementa los tests
3. ✅ Ejecuta `mvn test -Dtest=NombreTest`
4. ⏸️ **DETENTE** y solicita revisión
5. ✅ Espera confirmación antes de continuar

### Formato de Solicitud de Revisión:
```
✅ PASO X COMPLETADO

Tests implementados:
- [Nombre del test 1]
- [Nombre del test 2]
- ...

Cobertura del servicio:
- Métodos cubiertos: X/Y
- Líneas estimadas: Z%

🔍 SOLICITO REVISIÓN EXHAUSTIVA:

1. ¿Los casos de prueba son correctos?
2. ¿Los mocks están bien configurados?
3. ¿Las assertions son suficientes?
4. ¿Puedo continuar con el siguiente paso?

⏸️ ESPERANDO CONFIRMACIÓN...
```

---

## STACK DE TESTING

| Componente | Versión | Propósito |
|------------|---------|-----------|
| **JUnit 5 (Jupiter)** | 5.10+ | Framework de testing |
| **Mockito** | 5.x | Mocks y stubs |
| **AssertJ** | 3.24+ | Assertions fluidas |
| **ArgumentCaptor** | Mockito | Captura de argumentos |

### ❌ NO usar en Unit Tests:
- `@SpringBootTest` (reservado para integración)
- `@DataJpaTest` (reservado para repositorios)
- `TestContainers` (reservado para E2E)
- Base de datos real
- RabbitMQ real
- Telegram API real

---

## CONVENCIONES DE NOMBRES

### Patrón: `methodName_condition_expectedBehavior()`

**Ejemplos:**
```java
crearTicket_conDatosValidos_debeRetornarResponse()
procesarTicket_sinAsesoresDisponibles_debeLanzarExcepcion()
calcularPosicion_colaVacia_debeRetornarUno()
completarAtencion_ticketEnProgreso_debeCompletarYLiberarAdvisor()
notificarTicket_sinTelefono_noDebeEnviarMensaje()
```

---

## PLAN DE TRABAJO: 8 PASOS

| Paso | Servicio | Tests | Descripción |
|------|----------|-------|-------------|
| **1** | Setup + TicketService | 6 | Utilidades + Crear/Obtener tickets |
| **2** | TicketProcessingService | 8 | Procesamiento completo (TX única) |
| **3** | AdvisorService | 7 | Asignación y gestión de asesores |
| **4** | QueueManagementService | 6 | Cálculo posiciones y tiempos |
| **5** | OutboxPublisherService | 5 | Patrón Outbox con reintentos |
| **6** | RecoveryService | 5 | Auto-recuperación workers muertos |
| **7** | NotificationService | 4 | Notificaciones Telegram |
| **8** | Ejecución Final | - | Cobertura y validación |

**Total:** ~41 tests | **Cobertura objetivo:** >70%

---

## ESTRUCTURA DE ARCHIVOS A CREAR

```
src/test/java/com/example/ticketero/
├── service/
│   ├── TicketServiceTest.java
│   ├── TicketProcessingServiceTest.java
│   ├── AdvisorServiceTest.java
│   ├── QueueManagementServiceTest.java
│   ├── OutboxPublisherServiceTest.java
│   ├── RecoveryServiceTest.java
│   └── NotificationServiceTest.java
└── testutil/
    └── TestDataBuilder.java
```

---

## PASO 1: SETUP Y TICKETSERVICE

### Objetivo: 
Configurar utilidades de testing y crear tests para TicketService.

### 1.1 TestDataBuilder.java

```java
package com.example.ticketero.testutil;

import com.example.ticketero.model.dto.TicketCreateRequest;
import com.example.ticketero.model.entity.*;
import com.example.ticketero.model.enums.*;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Builder para crear datos de prueba consistentes.
 * Aplica Java 21 features: Records, Text Blocks
 */
public class TestDataBuilder {

    // ============================================================
    // TICKETS
    // ============================================================
    
    public static Ticket.TicketBuilder ticketWaiting() {
        return Ticket.builder()
            .id(1L)
            .codigoReferencia(UUID.randomUUID())
            .numero("C001")
            .nationalId("12345678")
            .telefono("+56912345678")
            .branchOffice("Sucursal Centro")
            .queueType(QueueType.CAJA)
            .status(TicketStatus.WAITING)
            .positionInQueue(1)
            .estimatedWaitMinutes(5)
            .createdAt(LocalDateTime.now());
    }
    
    public static Ticket.TicketBuilder ticketInProgress() {
        return ticketWaiting()
            .status(TicketStatus.IN_PROGRESS)
            .calledAt(LocalDateTime.now().minusMinutes(2))
            .startedAt(LocalDateTime.now().minusMinutes(1));
    }
    
    public static Ticket.TicketBuilder ticketCompleted() {
        return ticketInProgress()
            .status(TicketStatus.COMPLETED)
            .completedAt(LocalDateTime.now());
    }

    // ============================================================
    // ADVISORS
    // ============================================================
    
    public static Advisor.AdvisorBuilder advisorAvailable() {
        return Advisor.builder()
            .id(1L)
            .name("María López")
            .email("maria.lopez@banco.com")
            .moduleNumber(1)
            .queueTypesJson("""
                ["CAJA"]
                """)
            .status(AdvisorStatus.AVAILABLE)
            .avgServiceTimeMinutes(5)
            .totalTicketsServed(10)
            .createdAt(LocalDateTime.now())
            .lastActiveAt(LocalDateTime.now())
            .lastHeartbeat(LocalDateTime.now())
            .recoveryCount(0);
    }
    
    public static Advisor.AdvisorBuilder advisorBusy() {
        return advisorAvailable()
            .status(AdvisorStatus.BUSY);
    }

    // ============================================================
    // QUEUE CONFIG
    // ============================================================
    
    public static QueueConfig.QueueConfigBuilder queueConfigCaja() {
        return QueueConfig.builder()
            .id(1L)
            .queueType(QueueType.CAJA)
            .displayName("Caja")
            .avgServiceTimeMinutes(5)
            .notificationThreshold(3)
            .priority(1)
            .isActive(true)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now());
    }

    // ============================================================
    // REQUESTS (Records - Java 21)
    // ============================================================
    
    public static TicketCreateRequest validTicketRequest() {
        return new TicketCreateRequest(
            "12345678",
            "+56912345678",
            "Sucursal Centro",
            QueueType.CAJA
        );
    }
    
    public static TicketCreateRequest ticketRequestSinTelefono() {
        return new TicketCreateRequest(
            "12345678",
            null,
            "Sucursal Centro",
            QueueType.CAJA
        );
    }

    // ============================================================
    // OUTBOX
    // ============================================================
    
    public static OutboxMessage.OutboxMessageBuilder outboxPending() {
        return OutboxMessage.builder()
            .id(1L)
            .aggregateType("TICKET")
            .aggregateId(1L)
            .eventType("TICKET_CREATED")
            .payload("""
                {
                    "ticketId": 1,
                    "numero": "C001",
                    "queueType": "CAJA"
                }
                """)
            .routingKey("caja-queue")
            .status("PENDING")
            .retryCount(0)
            .maxRetries(5)
            .createdAt(LocalDateTime.now());
    }
}
```

### 1.2 TicketServiceTest.java

```java
package com.example.ticketero.service;

import com.example.ticketero.exception.TicketNotFoundException;
import com.example.ticketero.model.dto.TicketCreateRequest;
import com.example.ticketero.model.dto.TicketResponse;
import com.example.ticketero.model.entity.OutboxMessage;
import com.example.ticketero.model.entity.Ticket;
import com.example.ticketero.model.enums.QueueType;
import com.example.ticketero.model.enums.TicketStatus;
import com.example.ticketero.repository.OutboxMessageRepository;
import com.example.ticketero.repository.TicketRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static com.example.ticketero.testutil.TestDataBuilder.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TicketService - Unit Tests")
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private OutboxMessageRepository outboxMessageRepository;

    @Mock
    private QueueManagementService queueManagementService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private MetricsService metricsService;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private TicketService ticketService;

    // ============================================================
    // CREAR TICKET
    // ============================================================
    
    @Nested
    @DisplayName("crearTicket()")
    class CrearTicket {

        @Test
        @DisplayName("con datos válidos → debe crear ticket, guardar en outbox y notificar")
        void crearTicket_conDatosValidos_debeCrearTicketOutboxYNotificar() {
            // Given
            TicketCreateRequest request = validTicketRequest();
            Ticket ticketGuardado = ticketWaiting()
                .numero("C001")
                .positionInQueue(3)
                .estimatedWaitMinutes(10)
                .build();

            when(queueManagementService.calcularPosicionEnCola(QueueType.CAJA)).thenReturn(3);
            when(queueManagementService.calcularTiempoEstimado(QueueType.CAJA, 3)).thenReturn(10);
            when(ticketRepository.saveAndFlush(any(Ticket.class))).thenReturn(ticketGuardado);

            // When
            TicketResponse response = ticketService.crearTicket(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.numero()).isEqualTo("C001");
            assertThat(response.positionInQueue()).isEqualTo(3);
            assertThat(response.estimatedWaitMinutes()).isEqualTo(10);
            assertThat(response.status()).isEqualTo(TicketStatus.WAITING);

            // Verificar orden: primero ticket, luego outbox
            var inOrder = inOrder(ticketRepository, outboxMessageRepository, notificationService);
            inOrder.verify(ticketRepository).saveAndFlush(any(Ticket.class));
            inOrder.verify(outboxMessageRepository).save(any(OutboxMessage.class));
            inOrder.verify(notificationService).notificarTicketCreado(any(Ticket.class));

            verify(metricsService).incrementTicketsCreated(QueueType.CAJA);
        }

        @Test
        @DisplayName("debe guardar mensaje en Outbox con datos correctos")
        void crearTicket_debeGuardarOutboxConDatosCorrectos() {
            // Given
            TicketCreateRequest request = validTicketRequest();
            Ticket ticketGuardado = ticketWaiting().id(99L).numero("C099").build();

            when(queueManagementService.calcularPosicionEnCola(any())).thenReturn(1);
            when(queueManagementService.calcularTiempoEstimado(any(), anyInt())).thenReturn(5);
            when(ticketRepository.saveAndFlush(any())).thenReturn(ticketGuardado);

            // When
            ticketService.crearTicket(request);

            // Then
            ArgumentCaptor<OutboxMessage> captor = ArgumentCaptor.forClass(OutboxMessage.class);
            verify(outboxMessageRepository).save(captor.capture());

            OutboxMessage outbox = captor.getValue();
            assertThat(outbox.getAggregateType()).isEqualTo("TICKET");
            assertThat(outbox.getAggregateId()).isEqualTo(99L);
            assertThat(outbox.getEventType()).isEqualTo("TICKET_CREATED");
            assertThat(outbox.getRoutingKey()).isEqualTo("caja-queue");
            assertThat(outbox.getStatus()).isEqualTo("PENDING");
            assertThat(outbox.getPayload()).contains("C099");
        }

        @Test
        @DisplayName("para cola PERSONAL → debe usar routing key personal-queue")
        void crearTicket_colaPersonal_debeUsarRoutingKeyCorrecto() {
            // Given
            TicketCreateRequest request = new TicketCreateRequest(
                "12345678", "+56912345678", "Sucursal Centro", QueueType.PERSONAL
            );
            Ticket ticketGuardado = ticketWaiting()
                .queueType(QueueType.PERSONAL)
                .numero("P001")
                .build();

            when(queueManagementService.calcularPosicionEnCola(any())).thenReturn(1);
            when(queueManagementService.calcularTiempoEstimado(any(), anyInt())).thenReturn(10);
            when(ticketRepository.saveAndFlush(any())).thenReturn(ticketGuardado);

            // When
            ticketService.crearTicket(request);

            // Then
            ArgumentCaptor<OutboxMessage> captor = ArgumentCaptor.forClass(OutboxMessage.class);
            verify(outboxMessageRepository).save(captor.capture());
            assertThat(captor.getValue().getRoutingKey()).isEqualTo("personal-queue");
        }

        @Test
        @DisplayName("sin teléfono → debe crear ticket y notificar igual")
        void crearTicket_sinTelefono_debeCrearYNotificar() {
            // Given
            TicketCreateRequest request = ticketRequestSinTelefono();
            Ticket ticketGuardado = ticketWaiting().telefono(null).build();

            when(queueManagementService.calcularPosicionEnCola(any())).thenReturn(1);
            when(queueManagementService.calcularTiempoEstimado(any(), anyInt())).thenReturn(5);
            when(ticketRepository.saveAndFlush(any())).thenReturn(ticketGuardado);

            // When
            TicketResponse response = ticketService.crearTicket(request);

            // Then
            assertThat(response).isNotNull();
            verify(notificationService).notificarTicketCreado(any());
        }
    }

    // ============================================================
    // OBTENER TICKET
    // ============================================================
    
    @Nested
    @DisplayName("obtenerTicketPorCodigo()")
    class ObtenerTicket {

        @Test
        @DisplayName("con UUID existente → debe retornar ticket")
        void obtenerTicket_conUuidExistente_debeRetornarTicket() {
            // Given
            UUID codigo = UUID.randomUUID();
            Ticket ticket = ticketWaiting()
                .codigoReferencia(codigo)
                .numero("C001")
                .build();

            when(ticketRepository.findByCodigoReferencia(codigo)).thenReturn(Optional.of(ticket));

            // When
            TicketResponse response = ticketService.obtenerTicketPorCodigo(codigo);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.codigoReferencia()).isEqualTo(codigo);
            assertThat(response.numero()).isEqualTo("C001");
        }

        @Test
        @DisplayName("con UUID inexistente → debe lanzar TicketNotFoundException")
        void obtenerTicket_conUuidInexistente_debeLanzarExcepcion() {
            // Given
            UUID codigo = UUID.randomUUID();
            when(ticketRepository.findByCodigoReferencia(codigo)).thenReturn(Optional.empty());

            // When + Then
            assertThatThrownBy(() -> ticketService.obtenerTicketPorCodigo(codigo))
                .isInstanceOf(TicketNotFoundException.class)
                .hasMessageContaining(codigo.toString());
        }
    }
}
```

### Validaciones:
```bash
mvn test -Dtest=TicketServiceTest
# Tests run: 6, Failures: 0
```

---

## CASOS DE PRUEBA CRÍTICOS POR SERVICIO

### TicketService (6 tests)
- ✅ Crear ticket con datos válidos
- ✅ Guardar en Outbox correctamente
- ✅ Routing keys por tipo de cola
- ✅ Manejo sin teléfono
- ✅ Obtener ticket existente
- ❌ Ticket inexistente → Exception

### TicketProcessingService (8 tests)
- ✅ Flujo completo: WAITING → CALLED → IN_PROGRESS → COMPLETED
- ✅ Idempotencia: ticket ya procesado
- ✅ Asignación atómica de advisor
- ✅ Actualización posiciones en cola
- ✅ Selección advisor menos ocupado
- ❌ Sin advisors → NoAdvisorAvailableException
- ❌ Ticket inexistente → RuntimeException
- ✅ Notificación turno activo

### AdvisorService (7 tests)
- ✅ Obtener advisor disponible
- ✅ Asignar ticket a advisor
- ✅ Completar atención
- ✅ Calcular tiempo promedio
- ✅ Cambiar estado advisor
- ❌ Advisor inexistente → Exception
- ✅ Obtener estadísticas

### QueueManagementService (6 tests)
- ✅ Calcular posición cola vacía
- ✅ Calcular posición con tickets esperando
- ✅ Calcular tiempo estimado
- ❌ Config inexistente → Exception
- ✅ Obtener siguiente ticket
- ✅ Estadísticas de cola

### OutboxPublisherService (5 tests)
- ✅ Procesar mensaje pendiente
- ✅ Sin mensajes pendientes
- ❌ Fallo publicación → retry
- ❌ Reintentos agotados → FAILED
- ✅ Parsear JSON correctamente

### RecoveryService (5 tests)
- ✅ Detectar worker muerto
- ✅ Sin workers muertos
- ✅ Registrar evento recovery
- ✅ Ticket completado no reencolar
- ✅ Recuperación manual

### NotificationService (4 tests)
- ✅ Notificar con teléfono
- ❌ Sin teléfono → no enviar
- ❌ Teléfono vacío → no enviar
- ❌ Telegram falla → no propagar

---

## PRINCIPIOS DE TESTING APLICADOS

### ✅ Aislamiento Total
- Mock de TODAS las dependencias
- Sin base de datos real
- Sin servicios externos

### ✅ AAA Pattern
- **Given:** Setup de datos y mocks
- **When:** Ejecución del método
- **Then:** Verificaciones y assertions

### ✅ Un Concepto por Test
- Cada test valida UN comportamiento específico
- Sin mezclar múltiples validaciones

### ✅ Nombres Descriptivos
- Patrón: `methodName_condition_expectedBehavior`
- Autodocumentados y legibles

### ✅ AssertJ
- Assertions fluidas y expresivas
- Mejor legibilidad que JUnit assertions

### ✅ ArgumentCaptor
- Validación de objetos complejos pasados a mocks
- Verificación de contenido específico

### ✅ InOrder
- Verificación de secuencia cuando es crítico
- Especialmente importante en transacciones

---

## FEATURES JAVA 21 EN TESTS

### Records para DTOs
```java
// ✅ Usar Records en requests/responses
public record TicketCreateRequest(
    String nationalId,
    String telefono,
    String branchOffice,
    QueueType queueType
) {}
```

### Text Blocks para JSON
```java
// ✅ JSON templates en tests
String expectedPayload = """
    {
        "ticketId": 1,
        "numero": "C001",
        "queueType": "CAJA"
    }
    """;
```

### Pattern Matching
```java
// ✅ En validaciones complejas
return switch (status) {
    case WAITING -> "En espera";
    case IN_PROGRESS -> "En atención";
    case COMPLETED -> "Completado";
    default -> "Desconocido";
};
```

---

## COBERTURA OBJETIVO

| Servicio | Líneas | Objetivo |
|----------|--------|----------|
| TicketService | 75% | ✅ |
| TicketProcessingService | 80% | ✅ |
| AdvisorService | 70% | ✅ |
| QueueManagementService | 75% | ✅ |
| OutboxPublisherService | 70% | ✅ |
| RecoveryService | 65% | ✅ |
| NotificationService | 80% | ✅ |
| **Total Services** | **>70%** | ✅ |

---

## COMANDOS DE EJECUCIÓN

```bash
# Ejecutar tests específicos
mvn test -Dtest=TicketServiceTest
mvn test -Dtest="*ServiceTest"

# Generar reporte de cobertura
mvn jacoco:report

# Ver reporte
open target/site/jacoco/index.html
```

---

## CHECKLIST FINAL

Antes de entregar:

- [ ] 41 tests implementados
- [ ] 7 servicios cubiertos
- [ ] Cobertura >70%
- [ ] Todos los tests pasan
- [ ] Principios de testing aplicados
- [ ] Java 21 features utilizadas
- [ ] Documentación completa

---

**Versión:** 1.0  
**Proyecto:** Sistema Ticketero  
**Enfoque:** Unit Testing con JUnit 5 + Mockito  
**Java:** 21 LTS