# Requerimientos Funcionales - Sistema Ticketero Digital

**Proyecto:** Sistema de Gestión de Tickets con Notificaciones en Tiempo Real  
**Cliente:** Institución Financiera  
**Versión:** 1.0  
**Fecha:** Diciembre 2025  
**Analista:** Analista de Negocio Senior

---

## 1. Introducción

### 1.1 Propósito

Este documento especifica los requerimientos funcionales del Sistema Ticketero Digital, diseñado para modernizar la experiencia de atención en sucursales mediante:
- Digitalización completa del proceso de tickets
- Notificaciones automáticas en tiempo real vía Telegram
- Movilidad del cliente durante la espera
- Asignación inteligente de clientes a ejecutivos
- Panel de monitoreo para supervisión operacional

### 1.2 Alcance

Este documento cubre:
- ✅ 8 Requerimientos Funcionales (RF-001 a RF-008)
- ✅ 13 Reglas de Negocio (RN-001 a RN-013)
- ✅ Criterios de aceptación en formato Gherkin
- ✅ Modelo de datos funcional
- ✅ Matriz de trazabilidad

Este documento NO cubre:
- ❌ Arquitectura técnica (ver documento ARQUITECTURA.md)
- ❌ Tecnologías de implementación
- ❌ Diseño de interfaces de usuario

### 1.3 Definiciones

| Término | Definición |
|---------|------------|
| Ticket | Turno digital asignado a un cliente para ser atendido |
| Cola | Fila virtual de tickets esperando atención |
| Asesor | Ejecutivo bancario que atiende clientes |
| Módulo | Estación de trabajo de un asesor (numerados 1-5) |
| Chat ID | Identificador único de usuario en Telegram |
| UUID | Identificador único universal para tickets |

---

## 2. Reglas de Negocio

Las siguientes reglas de negocio aplican transversalmente a todos los requerimientos funcionales:

**RN-001: Unicidad de Ticket Activo**  
Un cliente solo puede tener 1 ticket activo a la vez. Los estados activos son: EN_ESPERA, PROXIMO, ATENDIENDO. Si un cliente intenta crear un nuevo ticket teniendo uno activo, el sistema debe rechazar la solicitud con error HTTP 409 Conflict.

**RN-002: Prioridad de Colas**  
Las colas tienen prioridades numéricas para asignación automática:
- GERENCIA: prioridad 4 (máxima)
- EMPRESAS: prioridad 3
- PERSONAL_BANKER: prioridad 2
- CAJA: prioridad 1 (mínima)

Cuando un asesor se libera, el sistema asigna primero tickets de colas con mayor prioridad.

**RN-003: Orden FIFO Dentro de Cola**  
Dentro de una misma cola, los tickets se procesan en orden FIFO (First In, First Out). El ticket más antiguo (createdAt menor) se asigna primero.

**RN-004: Balanceo de Carga Entre Asesores**  
Al asignar un ticket, el sistema selecciona el asesor AVAILABLE con menor valor de assignedTicketsCount, distribuyendo equitativamente la carga de trabajo.

**RN-005: Formato de Número de Ticket**  
El número de ticket sigue el formato: [Prefijo][Número secuencial 01-99]
- Prefijo: 1 letra según el tipo de cola
- Número: 2 dígitos, del 01 al 99, reseteado diariamente

Ejemplos: C01, P15, E03, G02

**RN-006: Prefijos por Tipo de Cola**  
- CAJA → C
- PERSONAL_BANKER → P
- EMPRESAS → E
- GERENCIA → G

**RN-007: Reintentos Automáticos de Mensajes**  
Si el envío de un mensaje a Telegram falla, el sistema reintenta automáticamente hasta 3 veces antes de marcarlo como FALLIDO.

**RN-008: Backoff Exponencial en Reintentos**  
Los reintentos de mensajes usan backoff exponencial:
- Intento 1: inmediato
- Intento 2: después de 30 segundos
- Intento 3: después de 60 segundos
- Intento 4: después de 120 segundos

**RN-009: Estados de Ticket**  
Un ticket puede estar en uno de estos estados:
- EN_ESPERA: esperando asignación a asesor
- PROXIMO: próximo a ser atendido (posición ≤ 3)
- ATENDIENDO: siendo atendido por un asesor
- COMPLETADO: atención finalizada exitosamente
- CANCELADO: cancelado por cliente o sistema
- NO_ATENDIDO: cliente no se presentó cuando fue llamado

**RN-010: Cálculo de Tiempo Estimado**  
El tiempo estimado de espera se calcula como:

tiempoEstimado = posiciónEnCola × tiempoPromedioCola

Donde tiempoPromedioCola varía por tipo:
- CAJA: 5 minutos
- PERSONAL_BANKER: 15 minutos
- EMPRESAS: 20 minutos
- GERENCIA: 30 minutos

**RN-011: Auditoría Obligatoria**  
Todos los eventos críticos del sistema deben registrarse en auditoría con: timestamp, tipo de evento, actor involucrado, entityId afectado, y cambios de estado.

**RN-012: Umbral de Pre-aviso**  
El sistema envía el Mensaje 2 (pre-aviso) cuando la posición del ticket es ≤ 3, indicando que el cliente debe acercarse a la sucursal.

**RN-013: Estados de Asesor**  
Un asesor puede estar en uno de estos estados:
- AVAILABLE: disponible para recibir asignaciones
- BUSY: atendiendo un cliente (no recibe nuevas asignaciones)
- OFFLINE: no disponible (almuerzo, capacitación, etc.)

---

## 3. Enumeraciones

### 3.1 QueueType

Tipos de cola disponibles en el sistema:

| Valor | Display Name | Tiempo Promedio | Prioridad | Prefijo |
|-------|--------------|-----------------|-----------|---------|
| CAJA | Caja | 5 min | 1 | C |
| PERSONAL_BANKER | Personal Banker | 15 min | 2 | P |
| EMPRESAS | Empresas | 20 min | 3 | E |
| GERENCIA | Gerencia | 30 min | 4 | G |

### 3.2 TicketStatus

Estados posibles de un ticket:

| Valor | Descripción | Es Activo? |
|-------|-------------|------------|
| EN_ESPERA | Esperando asignación | Sí |
| PROXIMO | Próximo a ser atendido | Sí |
| ATENDIENDO | Siendo atendido | Sí |
| COMPLETADO | Atención finalizada | No |
| CANCELADO | Cancelado | No |
| NO_ATENDIDO | Cliente no se presentó | No |

### 3.3 AdvisorStatus

Estados posibles de un asesor:

| Valor | Descripción | Recibe Asignaciones? |
|-------|-------------|----------------------|
| AVAILABLE | Disponible | Sí |
| BUSY | Atendiendo cliente | No |
| OFFLINE | No disponible | No |

### 3.4 MessageTemplate

Plantillas de mensajes para Telegram:

| Valor | Descripción | Momento de Envío |
|-------|-------------|------------------|
| totem_ticket_creado | Confirmación de creación | Inmediato al crear ticket |
| totem_proximo_turno | Pre-aviso | Cuando posición ≤ 3 |
| totem_es_tu_turno | Turno activo | Al asignar a asesor |

---

## 4. Requerimientos Funcionales

### **RF-001: Crear Ticket Digital**

**Descripción:**
El sistema debe permitir al cliente crear un ticket digital para ser atendido en sucursal, ingresando su identificación nacional (RUT/ID), número de teléfono y seleccionando el tipo de atención requerida. El sistema generará un número único de ticket, calculará la posición actual en cola y el tiempo estimado de espera basado en datos reales de la operación.

**Prioridad:** Alta

**Actor Principal:** Cliente

**Precondiciones:**
- Terminal de autoservicio disponible y funcional
- Sistema de gestión de colas operativo
- Conexión a base de datos activa

**Modelo de Datos (Campos del Ticket):**
- codigoReferencia: UUID único (ej: "a1b2c3d4-e5f6-7g8h-9i0j-k1l2m3n4o5p6")
- numero: String formato específico por cola (ej: "C01", "P15", "E03", "G02")
- nationalId: String, identificación nacional del cliente
- telefono: String, número de teléfono para Telegram
- branchOffice: String, nombre de la sucursal
- queueType: Enum (CAJA, PERSONAL_BANKER, EMPRESAS, GERENCIA)
- status: Enum (EN_ESPERA, PROXIMO, ATENDIENDO, COMPLETADO, CANCELADO, NO_ATENDIDO)
- positionInQueue: Integer, posición actual en cola (calculada en tiempo real)
- estimatedWaitMinutes: Integer, minutos estimados de espera
- createdAt: Timestamp, fecha/hora de creación
- assignedAdvisor: Relación a entidad Advisor (null inicialmente)
- assignedModuleNumber: Integer 1-5 (null inicialmente)

**Reglas de Negocio Aplicables:**
- RN-001: Un cliente solo puede tener 1 ticket activo a la vez
- RN-005: Número de ticket formato: [Prefijo][Número secuencial 01-99]
- RN-006: Prefijos por cola: C=Caja, P=Personal Banker, E=Empresas, G=Gerencia
- RN-010: Cálculo de tiempo estimado: posiciónEnCola × tiempoPromedioCola

**Criterios de Aceptación (Gherkin):**

**Escenario 1: Creación exitosa de ticket para cola de Caja**
```gherkin
Given el cliente con nationalId "12345678-9" no tiene tickets activos
And el terminal está en pantalla de selección de servicio
When el cliente ingresa:
  | Campo        | Valor           |
  | nationalId   | 12345678-9      |
  | telefono     | +56912345678    |
  | branchOffice | Sucursal Centro |
  | queueType    | CAJA            |
Then el sistema genera un ticket con:
  | Campo                 | Valor Esperado                    |
  | codigoReferencia      | UUID válido                       |
  | numero                | "C[01-99]"                        |
  | status                | EN_ESPERA                         |
  | positionInQueue       | Número > 0                        |
  | estimatedWaitMinutes  | positionInQueue × 5               |
  | assignedAdvisor       | null                              |
  | assignedModuleNumber  | null                              |
And el sistema almacena el ticket en base de datos
And el sistema programa 3 mensajes de Telegram
And el sistema retorna HTTP 201 con JSON:
  {
    "identificador": "a1b2c3d4-e5f6-7g8h-9i0j-k1l2m3n4o5p6",
    "numero": "C01",
    "positionInQueue": 5,
    "estimatedWaitMinutes": 25,
    "queueType": "CAJA"
  }
```

**Escenario 2: Error - Cliente ya tiene ticket activo**
```gherkin
Given el cliente con nationalId "12345678-9" tiene un ticket activo:
  | numero | status     | queueType      |
  | P05    | EN_ESPERA  | PERSONAL_BANKER|
When el cliente intenta crear un nuevo ticket con queueType CAJA
Then el sistema rechaza la creación
And el sistema retorna HTTP 409 Conflict con JSON:
  {
    "error": "TICKET_ACTIVO_EXISTENTE",
    "mensaje": "Ya tienes un ticket activo: P05",
    "ticketActivo": {
      "numero": "P05",
      "positionInQueue": 3,
      "estimatedWaitMinutes": 45
    }
  }
And el sistema NO crea un nuevo ticket
```

**Escenario 3: Validación - RUT/ID inválido**
```gherkin
Given el terminal está en pantalla de ingreso de datos
When el cliente ingresa nationalId vacío
Then el sistema retorna HTTP 400 Bad Request con JSON:
  {
    "error": "VALIDACION_FALLIDA",
    "campos": {
      "nationalId": "El RUT/ID es obligatorio"
    }
  }
And el sistema NO crea el ticket
```

**Escenario 4: Validación - Teléfono en formato inválido**
```gherkin
Given el terminal está en pantalla de ingreso de datos
When el cliente ingresa telefono "123"
Then el sistema retorna HTTP 400 Bad Request
And el mensaje de error especifica formato requerido "+56XXXXXXXXX"
```

**Escenario 5: Cálculo de posición - Primera persona en cola**
```gherkin
Given la cola de tipo PERSONAL_BANKER está vacía
When el cliente crea un ticket para PERSONAL_BANKER
Then el sistema calcula positionInQueue = 1
And estimatedWaitMinutes = 15
And el número de ticket es "P01"
```

**Escenario 6: Cálculo de posición - Cola con tickets existentes**
```gherkin
Given la cola de tipo EMPRESAS tiene 4 tickets EN_ESPERA
When el cliente crea un nuevo ticket para EMPRESAS
Then el sistema calcula positionInQueue = 5
And estimatedWaitMinutes = 100
And el cálculo es: 5 × 20min = 100min
```

**Escenario 7: Creación sin teléfono (cliente no quiere notificaciones)**
```gherkin
Given el cliente no proporciona número de teléfono
When el cliente crea un ticket
Then el sistema crea el ticket exitosamente
And el sistema NO programa mensajes de Telegram
```

**Postcondiciones:**
- Ticket almacenado en base de datos con estado EN_ESPERA
- 3 mensajes programados (si hay teléfono)
- Evento de auditoría registrado: "TICKET_CREADO"

**Endpoints HTTP:**
- POST /api/tickets - Crear nuevo ticket

---

### **RF-002: Enviar Notificaciones Automáticas vía Telegram**

**Descripción:**
El sistema debe enviar automáticamente tres tipos de mensajes vía Telegram Bot para mantener informado al cliente sobre el progreso de su ticket: confirmación de creación, pre-aviso cuando esté próximo a ser atendido, y notificación cuando sea su turno. El sistema debe manejar fallos de envío con reintentos automáticos y backoff exponencial.

**Prioridad:** Alta

**Actor Principal:** Sistema (automatizado)

**Precondiciones:**
- Ticket creado con teléfono válido
- Telegram Bot configurado y activo
- Cliente tiene cuenta de Telegram

**Modelo de Datos (Entidad Mensaje):**
- id: BIGSERIAL (primary key)
- ticket_id: BIGINT (foreign key a ticket)
- plantilla: String (totem_ticket_creado, totem_proximo_turno, totem_es_tu_turno)
- estadoEnvio: Enum (PENDIENTE, ENVIADO, FALLIDO)
- fechaProgramada: Timestamp
- fechaEnvio: Timestamp (nullable)
- telegramMessageId: String (nullable, retornado por Telegram API)
- intentos: Integer (contador de reintentos, default 0)

**Plantillas de Mensajes:**

**1. totem_ticket_creado:**
```
✅ <b>Ticket Creado</b>
Tu número de turno: <b>{numero}</b>
Posición en cola: <b>#{posicion}</b>
Tiempo estimado: <b>{tiempo} minutos</b>

Te notificaremos cuando estés próximo.
```

**2. totem_proximo_turno:**
```
⏰ <b>¡Pronto será tu turno!</b>
Turno: <b>{numero}</b>
Faltan aproximadamente 3 turnos.

Por favor, acércate a la sucursal.
```

**3. totem_es_tu_turno:**
```
🔔 <b>¡ES TU TURNO {numero}!</b>
Dirígete al módulo: <b>{modulo}</b>
Asesor: <b>{nombreAsesor}</b>
```

**Reglas de Negocio Aplicables:**
- RN-007: 3 reintentos automáticos para mensajes fallidos
- RN-008: Backoff exponencial (30s, 60s, 120s)
- RN-011: Auditoría obligatoria de envíos
- RN-012: Mensaje 2 cuando posición ≤ 3

**Criterios de Aceptación (Gherkin):**

**Escenario 1: Envío exitoso del Mensaje 1 (confirmación)**
```gherkin
Given un ticket "C05" fue creado con telefono "+56912345678"
And el sistema programó el mensaje "totem_ticket_creado"
When el scheduler procesa mensajes pendientes
Then el sistema envía mensaje a Telegram API
And Telegram API retorna status 200 con messageId "12345"
And el sistema actualiza mensaje con:
  | Campo              | Valor    |
  | estadoEnvio        | ENVIADO  |
  | fechaEnvio         | now()    |
  | telegramMessageId  | "12345"  |
  | intentos           | 1        |
And el sistema registra auditoría "MENSAJE_ENVIADO"
```

**Escenario 2: Envío exitoso del Mensaje 2 (pre-aviso)**
```gherkin
Given un ticket "P03" tiene positionInQueue = 3
And el ticket cambió de posición 4 a 3
When el sistema detecta posición ≤ 3
Then el sistema programa mensaje "totem_proximo_turno"
And el mensaje contiene texto "⏰ ¡Pronto será tu turno!"
And el mensaje incluye "Turno: P03"
```

**Escenario 3: Envío exitoso del Mensaje 3 (es tu turno)**
```gherkin
Given un ticket "E02" fue asignado al asesor "María González" en módulo 3
When el sistema programa mensaje "totem_es_tu_turno"
Then el mensaje contiene "🔔 ¡ES TU TURNO E02!"
And el mensaje incluye "Dirígete al módulo: 3"
And el mensaje incluye "Asesor: María González"
```

**Escenario 4: Fallo de red en primer intento, éxito en segundo**
```gherkin
Given un mensaje está en estado PENDIENTE con intentos = 0
When el sistema intenta enviar a Telegram API
And Telegram API retorna error de red (timeout)
Then el sistema actualiza intentos = 1
And el sistema programa reintento en 30 segundos
When el scheduler procesa el reintento después de 30s
And Telegram API retorna status 200
Then el sistema marca estadoEnvio = ENVIADO
```

**Escenario 5: Tres reintentos fallidos → estado FALLIDO**
```gherkin
Given un mensaje tiene intentos = 3
And todos los intentos anteriores fallaron
When el sistema intenta el 4to envío
And Telegram API retorna error 400 (Bad Request)
Then el sistema actualiza estadoEnvio = FALLIDO
And el sistema NO programa más reintentos
And el sistema registra auditoría "MENSAJE_FALLIDO"
```

**Escenario 6: Backoff exponencial entre reintentos**
```gherkin
Given un mensaje falló en el primer intento a las 10:00:00
When el sistema programa el segundo intento
Then el segundo intento se programa para 10:00:30 (30s después)
Given el segundo intento falla a las 10:00:30
When el sistema programa el tercer intento
Then el tercer intento se programa para 10:01:30 (60s después)
Given el tercer intento falla a las 10:01:30
When el sistema programa el cuarto intento
Then el cuarto intento se programa para 10:03:30 (120s después)
```

**Escenario 7: Cliente sin teléfono - no se programan mensajes**
```gherkin
Given un ticket fue creado sin campo telefono
When el sistema evalúa si programar mensajes
Then el sistema NO crea registros en tabla Mensaje
And el sistema NO intenta envíos a Telegram
```

**Postcondiciones:**
- Mensaje insertado en BD con estado según resultado
- telegram_message_id almacenado si éxito
- Intentos incrementado en cada reintento
- Auditoría registrada para cada envío

**Endpoints HTTP:**
- Ninguno (proceso interno automatizado por scheduler)

---

### **RF-003: Calcular Posición y Tiempo Estimado**

**Descripción:**
El sistema debe calcular en tiempo real la posición exacta del cliente en cola y estimar el tiempo de espera basado en: posición actual, tiempo promedio de atención por tipo de cola, y cantidad de asesores disponibles. Los cálculos deben actualizarse automáticamente cuando cambie el estado de otros tickets o asesores.

**Prioridad:** Alta

**Actor Principal:** Sistema (automatizado)

**Precondiciones:**
- Ticket existe en estado activo (EN_ESPERA, PROXIMO, ATENDIENDO)
- Base de datos con información actualizada de tickets y asesores
- Configuración de tiempos promedio por cola

**Algoritmos de Cálculo:**

**1. Cálculo de Posición:**
```
posición = COUNT(tickets EN_ESPERA con createdAt < ticket.createdAt 
             AND queueType = ticket.queueType) + 1
```

**2. Cálculo de Tiempo Estimado:**
```
tiempoEstimado = posición × tiempoPromedioCola
```

**Tiempos Promedio por Cola:**
- CAJA: 5 minutos
- PERSONAL_BANKER: 15 minutos
- EMPRESAS: 20 minutos
- GERENCIA: 30 minutos

**Reglas de Negocio Aplicables:**
- RN-003: Orden FIFO dentro de cada cola
- RN-010: Fórmula de cálculo de tiempo estimado
- RN-012: Cambio a estado PROXIMO cuando posición ≤ 3

**Criterios de Aceptación (Gherkin):**

**Escenario 1: Cálculo inicial - primer ticket en cola vacía**
```gherkin
Given la cola CAJA está vacía
When se crea el ticket "C01" a las 10:00:00
Then el sistema calcula:
  | Campo                | Valor |
  | positionInQueue      | 1     |
  | estimatedWaitMinutes | 5     |
And el cálculo es: 1 × 5min = 5min
```

**Escenario 2: Cálculo con tickets existentes en cola**
```gherkin
Given la cola PERSONAL_BANKER tiene tickets:
  | numero | createdAt | status    |
  | P01    | 09:00:00  | EN_ESPERA |
  | P02    | 09:05:00  | EN_ESPERA |
  | P03    | 09:10:00  | EN_ESPERA |
When se crea el ticket "P04" a las 09:15:00
Then el sistema calcula:
  | Campo                | Valor |
  | positionInQueue      | 4     |
  | estimatedWaitMinutes | 60    |
And el cálculo es: 4 × 15min = 60min
```

**Escenario 3: Recalculo automático cuando ticket anterior es atendido**
```gherkin
Given el ticket "E03" tiene positionInQueue = 3
And hay tickets "E01" y "E02" delante en cola EMPRESAS
When el ticket "E01" cambia a estado ATENDIENDO
Then el sistema recalcula automáticamente:
  | Ticket | Nueva Posición | Nuevo Tiempo |
  | E02    | 1              | 20 min       |
  | E03    | 2              | 40 min       |
```

**Escenario 4: Cambio a estado PROXIMO cuando posición ≤ 3**
```gherkin
Given el ticket "G05" tiene positionInQueue = 4 y status = EN_ESPERA
When otros tickets son atendidos y "G05" pasa a posición 3
Then el sistema actualiza:
  | Campo           | Valor   |
  | positionInQueue | 3       |
  | status          | PROXIMO |
And el sistema programa mensaje "totem_proximo_turno"
```

**Escenario 5: Consulta de posición por número de ticket**
```gherkin
Given existe el ticket "C07" con posición actual 3
When el cliente consulta GET /api/tickets/C07/position
Then el sistema retorna HTTP 200 con JSON:
  {
    "numero": "C07",
    "positionInQueue": 3,
    "estimatedWaitMinutes": 15,
    "status": "PROXIMO",
    "queueType": "CAJA",
    "ticketsAhead": 2
  }
```

**Escenario 6: Manejo de colas con diferentes prioridades**
```gherkin
Given hay tickets en múltiples colas:
  | Cola            | Tickets EN_ESPERA | Prioridad |
  | GERENCIA        | 2                 | 4         |
  | EMPRESAS        | 3                 | 3         |
  | PERSONAL_BANKER | 5                 | 2         |
  | CAJA            | 8                 | 1         |
When se consulta la posición de cada tipo
Then cada cola mantiene su orden FIFO independiente
And los cálculos son:
  | Cola            | Tiempo por Ticket | Total Estimado |
  | GERENCIA        | 30 min            | 60 min         |
  | EMPRESAS        | 20 min            | 60 min         |
  | PERSONAL_BANKER | 15 min            | 75 min         |
  | CAJA            | 5 min             | 40 min         |
```

**Postcondiciones:**
- Posición actualizada en tiempo real
- Tiempo estimado recalculado
- Estado cambiado a PROXIMO si posición ≤ 3
- Mensaje programado si aplica cambio de estado

**Endpoints HTTP:**
- GET /api/tickets/{numero}/position - Consultar posición por número
- GET /api/tickets/{codigoReferencia} - Consultar ticket completo por UUID

---

### **RF-004: Asignar Ticket a Ejecutivo Automáticamente**

**Descripción:**
El sistema debe asignar automáticamente el siguiente ticket en cola cuando un ejecutivo se libere, considerando: prioridad de colas (GERENCIA > EMPRESAS > PERSONAL_BANKER > CAJA), balanceo de carga entre ejecutivos disponibles, y orden FIFO dentro de cada cola. La asignación debe ser inmediata y notificar tanto al cliente como al ejecutivo.

**Prioridad:** Alta

**Actor Principal:** Sistema (automatizado)

**Precondiciones:**
- Al menos un asesor en estado AVAILABLE
- Al menos un ticket en estado EN_ESPERA o PROXIMO
- Sistema de notificaciones operativo

**Modelo de Datos (Entidad Advisor):**
- id: BIGSERIAL (primary key)
- name: String, nombre completo del asesor
- email: String, correo electrónico corporativo
- status: Enum (AVAILABLE, BUSY, OFFLINE)
- moduleNumber: Integer 1-5, número de módulo asignado
- assignedTicketsCount: Integer, contador de tickets asignados actualmente
- queueTypes: Array, tipos de cola que puede atender
- lastAssignedAt: Timestamp, última asignación recibida

**Algoritmo de Asignación:**

**1. Selección de Cola (por prioridad):**
```
FOR cada cola en orden de prioridad (GERENCIA=4, EMPRESAS=3, PERSONAL_BANKER=2, CAJA=1):
  IF existe ticket EN_ESPERA en cola:
    RETURN primer ticket (orden FIFO por createdAt)
```

**2. Selección de Asesor (balanceo de carga):**
```
FILTER asesores con status = AVAILABLE
FILTER asesores que pueden atender queueType del ticket
ORDER BY assignedTicketsCount ASC, lastAssignedAt ASC
RETURN primer asesor
```

**Reglas de Negocio Aplicables:**
- RN-002: Prioridad de colas (GERENCIA=4 > EMPRESAS=3 > PERSONAL_BANKER=2 > CAJA=1)
- RN-003: Orden FIFO dentro de cada cola
- RN-004: Balanceo de carga (menor assignedTicketsCount)
- RN-011: Auditoría obligatoria de asignaciones

**Criterios de Aceptación (Gherkin):**

**Escenario 1: Asignación exitosa con un asesor disponible**
```gherkin
Given existe el asesor "María González" con:
  | Campo                | Valor     |
  | status               | AVAILABLE |
  | moduleNumber         | 3         |
  | assignedTicketsCount | 0         |
And existe el ticket "C05" en estado EN_ESPERA
When el sistema detecta asesor disponible
Then el sistema asigna el ticket al asesor
And actualiza el ticket con:
  | Campo                | Valor            |
  | status               | ATENDIENDO       |
  | assignedAdvisor      | María González   |
  | assignedModuleNumber | 3                |
And actualiza el asesor con:
  | Campo                | Valor |
  | status               | BUSY  |
  | assignedTicketsCount | 1     |
And programa mensaje "totem_es_tu_turno"
And registra auditoría "TICKET_ASIGNADO"
```

**Escenario 2: Prioridad de colas - GERENCIA antes que CAJA**
```gherkin
Given hay tickets en espera:
  | numero | queueType | createdAt | prioridad |
  | C10    | CAJA      | 09:00:00  | 1         |
  | G02    | GERENCIA  | 09:05:00  | 4         |
And hay un asesor AVAILABLE que atiende ambas colas
When el sistema selecciona el próximo ticket
Then el sistema asigna "G02" (GERENCIA) antes que "C10" (CAJA)
And el ticket "C10" permanece EN_ESPERA
```

**Escenario 3: Balanceo de carga entre múltiples asesores**
```gherkin
Given hay asesores disponibles:
  | nombre    | status    | assignedTicketsCount | moduleNumber |
  | Ana López | AVAILABLE | 2                    | 1            |
  | Juan Pérez| AVAILABLE | 1                    | 2            |
  | Luis Martín| AVAILABLE | 0                    | 4            |
And existe ticket "P08" en cola PERSONAL_BANKER
When el sistema asigna el ticket
Then el sistema selecciona "Luis Martín" (assignedTicketsCount = 0)
And NO selecciona "Ana López" (assignedTicketsCount = 2)
```

**Escenario 4: Orden FIFO dentro de la misma cola**
```gherkin
Given hay tickets en cola EMPRESAS:
  | numero | createdAt | status    |
  | E03    | 08:30:00  | EN_ESPERA |
  | E04    | 08:45:00  | EN_ESPERA |
  | E05    | 09:00:00  | EN_ESPERA |
When un asesor se libera
Then el sistema asigna "E03" (createdAt más antiguo)
And "E04" y "E05" permanecen EN_ESPERA
```

**Escenario 5: Asesor especializado - solo atiende ciertas colas**
```gherkin
Given el asesor "Gerente Regional" solo atiende queueTypes [GERENCIA]
And hay tickets:
  | numero | queueType      | status    |
  | C15    | CAJA           | EN_ESPERA |
  | G03    | GERENCIA       | EN_ESPERA |
When "Gerente Regional" se libera
Then el sistema asigna "G03" (GERENCIA)
And NO asigna "C15" (CAJA) porque no está en queueTypes del asesor
```

**Escenario 6: Actualización de posiciones tras asignación**
```gherkin
Given hay tickets en cola CAJA:
  | numero | positionInQueue | status    |
  | C08    | 1               | EN_ESPERA |
  | C09    | 2               | EN_ESPERA |
  | C10    | 3               | PROXIMO   |
When "C08" es asignado y cambia a ATENDIENDO
Then el sistema recalcula posiciones:
  | numero | nueva_posicion | nuevo_status |
  | C09    | 1              | EN_ESPERA    |
  | C10    | 2              | PROXIMO      |
```

**Escenario 7: No hay asesores disponibles - ticket permanece en espera**
```gherkin
Given todos los asesores están en estado BUSY u OFFLINE
And existe ticket "P12" en estado EN_ESPERA
When el sistema intenta asignar tickets
Then el ticket "P12" permanece EN_ESPERA
And NO se realiza ninguna asignación
And el sistema espera hasta que un asesor cambie a AVAILABLE
```

**Postcondiciones:**
- Ticket actualizado con asesor y módulo asignado
- Estado del ticket cambiado a ATENDIENDO
- Asesor marcado como BUSY
- Contador assignedTicketsCount incrementado
- Mensaje "totem_es_tu_turno" programado
- Posiciones de otros tickets recalculadas
- Auditoría registrada

**Endpoints HTTP:**
- Ninguno (proceso interno automatizado)
- PUT /api/admin/advisors/{id}/status - Cambiar estado de asesor (manual)

---

### **RF-005: Gestionar Múltiples Colas**

**Descripción:**
El sistema debe gestionar cuatro tipos de cola con diferentes características: Caja (transacciones básicas, 5min, prioridad 1), Personal Banker (productos financieros, 15min, prioridad 2), Empresas (clientes corporativos, 20min, prioridad 3), y Gerencia (casos especiales, 30min, prioridad 4). Cada cola mantiene su orden FIFO independiente y estadísticas en tiempo real.

**Prioridad:** Media

**Actor Principal:** Sistema

**Precondiciones:**
- Sistema de colas inicializado
- Configuración de tipos de cola cargada
- Base de datos operativa

**Características de las Colas:**

| Cola | Tiempo Promedio | Prioridad | Prefijo | Descripción |
|------|-----------------|-----------|---------|---------------|
| CAJA | 5 min | 1 | C | Transacciones básicas, depósitos, retiros |
| PERSONAL_BANKER | 15 min | 2 | P | Productos financieros, créditos |
| EMPRESAS | 20 min | 3 | E | Clientes corporativos, cuentas empresariales |
| GERENCIA | 30 min | 4 | G | Casos especiales, reclamos complejos |

**Criterios de Aceptación (Gherkin):**

**Escenario 1: Consulta de estado de cola específica**
```gherkin
Given la cola CAJA tiene 5 tickets EN_ESPERA
When se consulta GET /api/admin/queues/CAJA
Then el sistema retorna HTTP 200 con JSON:
  {
    "queueType": "CAJA",
    "displayName": "Caja",
    "averageTimeMinutes": 5,
    "priority": 1,
    "prefix": "C",
    "ticketsWaiting": 5,
    "estimatedWaitTime": 25,
    "tickets": [
      {"numero": "C08", "positionInQueue": 1, "waitTime": 5},
      {"numero": "C09", "positionInQueue": 2, "waitTime": 10}
    ]
  }
```

**Escenario 2: Estadísticas de cola con métricas**
```gherkin
Given la cola PERSONAL_BANKER tiene actividad histórica
When se consulta GET /api/admin/queues/PERSONAL_BANKER/stats
Then el sistema retorna estadísticas:
  {
    "queueType": "PERSONAL_BANKER",
    "today": {
      "ticketsCreated": 45,
      "ticketsCompleted": 38,
      "averageWaitTime": 18,
      "maxWaitTime": 35
    },
    "currentStatus": {
      "waiting": 7,
      "attending": 3,
      "availableAdvisors": 2
    }
  }
```

**Escenario 3: Orden FIFO independiente por cola**
```gherkin
Given hay tickets creados en diferentes momentos:
  | numero | queueType | createdAt | positionInQueue |
  | C15    | CAJA      | 10:00:00  | 1               |
  | P08    | PERSONAL_BANKER | 10:01:00 | 1        |
  | C16    | CAJA      | 10:02:00  | 2               |
  | E05    | EMPRESAS  | 10:03:00  | 1               |
Then cada cola mantiene su orden FIFO independiente
And las posiciones son correctas dentro de cada cola
```

**Escenario 4: Gestión de prioridades entre colas**
```gherkin
Given hay tickets esperando en múltiples colas:
  | queueType       | tickets | prioridad |
  | GERENCIA        | 1       | 4         |
  | EMPRESAS        | 2       | 3         |
  | PERSONAL_BANKER | 3       | 2         |
  | CAJA            | 5       | 1         |
When un asesor universal se libera
Then el sistema asigna primero ticket de GERENCIA (prioridad 4)
And los tickets de menor prioridad esperan
```

**Escenario 5: Resumen de todas las colas**
```gherkin
When se consulta GET /api/admin/queues
Then el sistema retorna resumen de todas las colas:
  {
    "totalTicketsWaiting": 15,
    "queues": [
      {"type": "CAJA", "waiting": 8, "avgWait": 5},
      {"type": "PERSONAL_BANKER", "waiting": 4, "avgWait": 15},
      {"type": "EMPRESAS", "waiting": 2, "avgWait": 20},
      {"type": "GERENCIA", "waiting": 1, "avgWait": 30}
    ]
  }
```

**Postcondiciones:**
- Cada cola mantiene orden FIFO independiente
- Estadísticas actualizadas en tiempo real
- Prioridades respetadas en asignaciones

**Endpoints HTTP:**
- GET /api/admin/queues - Resumen de todas las colas
- GET /api/admin/queues/{type} - Estado de cola específica
- GET /api/admin/queues/{type}/stats - Estadísticas de cola

---

### **RF-006: Consultar Estado del Ticket**

**Descripción:**
El sistema debe permitir al cliente consultar en cualquier momento el estado de su ticket, mostrando: estado actual, posición en cola, tiempo estimado actualizado, y ejecutivo asignado si aplica. Las consultas pueden realizarse por UUID o número de ticket.

**Prioridad:** Alta

**Actor Principal:** Cliente

**Precondiciones:**
- Ticket existe en el sistema
- Base de datos con información actualizada

**Criterios de Aceptación (Gherkin):**

**Escenario 1: Consulta por UUID - ticket EN_ESPERA**
```gherkin
Given existe ticket con codigoReferencia "a1b2c3d4-e5f6-7g8h-9i0j-k1l2m3n4o5p6"
And el ticket tiene estado EN_ESPERA y posición 3
When se consulta GET /api/tickets/a1b2c3d4-e5f6-7g8h-9i0j-k1l2m3n4o5p6
Then el sistema retorna HTTP 200 con JSON:
  {
    "codigoReferencia": "a1b2c3d4-e5f6-7g8h-9i0j-k1l2m3n4o5p6",
    "numero": "P05",
    "status": "EN_ESPERA",
    "positionInQueue": 3,
    "estimatedWaitMinutes": 45,
    "queueType": "PERSONAL_BANKER",
    "createdAt": "2025-12-09T10:30:00Z",
    "assignedAdvisor": null,
    "assignedModuleNumber": null
  }
```

**Escenario 2: Consulta por número - ticket ATENDIENDO**
```gherkin
Given el ticket "C08" está siendo atendido por "Ana López" en módulo 2
When se consulta GET /api/tickets/C08/position
Then el sistema retorna HTTP 200 con JSON:
  {
    "numero": "C08",
    "status": "ATENDIENDO",
    "positionInQueue": 0,
    "estimatedWaitMinutes": 0,
    "assignedAdvisor": "Ana López",
    "assignedModuleNumber": 2,
    "message": "Dirígete al módulo 2 - Asesor: Ana López"
  }
```

**Escenario 3: Consulta de ticket COMPLETADO**
```gherkin
Given el ticket "E03" fue completado hace 30 minutos
When se consulta el estado del ticket
Then el sistema retorna:
  {
    "numero": "E03",
    "status": "COMPLETADO",
    "completedAt": "2025-12-09T11:45:00Z",
    "totalWaitTime": 25,
    "serviceTime": 18,
    "message": "Tu atención ha sido completada. Gracias por tu visita."
  }
```

**Escenario 4: Ticket no existe**
```gherkin
When se consulta un ticket inexistente "X99"
Then el sistema retorna HTTP 404 con JSON:
  {
    "error": "TICKET_NO_ENCONTRADO",
    "mensaje": "El ticket X99 no existe o ha expirado"
  }
```

**Escenario 5: Consulta de ticket PROXIMO**
```gherkin
Given el ticket "G02" tiene posición 2 y estado PROXIMO
When se consulta el estado
Then el sistema retorna:
  {
    "numero": "G02",
    "status": "PROXIMO",
    "positionInQueue": 2,
    "estimatedWaitMinutes": 60,
    "message": "¡Pronto será tu turno! Acércate a la sucursal."
  }
```

**Endpoints HTTP:**
- GET /api/tickets/{codigoReferencia} - Consultar por UUID
- GET /api/tickets/{numero}/position - Consultar por número

---

### **RF-007: Panel de Monitoreo para Supervisor**

**Descripción:**
El sistema debe proveer un dashboard en tiempo real que muestre: resumen de tickets por estado, cantidad de clientes en espera por cola, estado de ejecutivos, tiempos promedio de atención, y alertas de situaciones críticas. Actualización automática cada 5 segundos.

**Prioridad:** Media

**Actor Principal:** Supervisor

**Precondiciones:**
- Usuario con permisos de supervisor
- Dashboard web operativo
- Conexión en tiempo real establecida

**Criterios de Aceptación (Gherkin):**

**Escenario 1: Dashboard principal con métricas generales**
```gherkin
When el supervisor accede a GET /api/admin/dashboard
Then el sistema retorna métricas en tiempo real:
  {
    "timestamp": "2025-12-09T14:30:00Z",
    "summary": {
      "totalTicketsToday": 156,
      "ticketsWaiting": 23,
      "ticketsAttending": 8,
      "ticketsCompleted": 125,
      "averageWaitTime": 18,
      "advisorsAvailable": 3,
      "advisorsBusy": 5
    },
    "alerts": [
      {"type": "HIGH_QUEUE", "message": "Cola CAJA tiene 15+ tickets"}
    ]
  }
```

**Escenario 2: Estado detallado de asesores**
```gherkin
When se consulta GET /api/admin/advisors
Then el sistema retorna estado de todos los asesores:
  {
    "advisors": [
      {
        "id": 1,
        "name": "María González",
        "status": "BUSY",
        "moduleNumber": 3,
        "currentTicket": "P08",
        "assignedTicketsCount": 1,
        "avgServiceTime": 16
      },
      {
        "id": 2,
        "name": "Juan Pérez",
        "status": "AVAILABLE",
        "moduleNumber": 1,
        "assignedTicketsCount": 0
      }
    ]
  }
```

**Escenario 3: Estadísticas por cola en tiempo real**
```gherkin
When se consulta GET /api/admin/summary
Then el sistema retorna resumen por colas:
  {
    "queues": [
      {
        "type": "CAJA",
        "waiting": 12,
        "attending": 3,
        "completed": 45,
        "avgWaitTime": 8,
        "maxWaitTime": 15,
        "status": "NORMAL"
      },
      {
        "type": "GERENCIA",
        "waiting": 3,
        "attending": 1,
        "completed": 8,
        "avgWaitTime": 35,
        "maxWaitTime": 60,
        "status": "ALERT"
      }
    ]
  }
```

**Escenario 4: Alertas automáticas**
```gherkin
Given la cola CAJA tiene 18 tickets esperando
When el sistema evalúa alertas
Then genera alerta:
  {
    "type": "HIGH_QUEUE",
    "severity": "WARNING",
    "message": "Cola CAJA tiene 18 tickets (límite: 15)",
    "timestamp": "2025-12-09T14:35:00Z",
    "action": "Considerar abrir más módulos de caja"
  }
```

**Escenario 5: Cambio manual de estado de asesor**
```gherkin
Given el asesor ID 3 está en estado AVAILABLE
When el supervisor ejecuta PUT /api/admin/advisors/3/status con:
  {"status": "OFFLINE", "reason": "Almuerzo"}
Then el sistema actualiza el estado del asesor
And retorna HTTP 200
And el asesor no recibe más asignaciones
```

**Escenario 6: Actualización automática cada 5 segundos**
```gherkin
Given el dashboard está abierto en el navegador
When transcurren 5 segundos
Then el sistema actualiza automáticamente todas las métricas
And muestra los datos más recientes sin recargar la página
```

**Endpoints HTTP:**
- GET /api/admin/dashboard - Métricas generales
- GET /api/admin/summary - Resumen por colas
- GET /api/admin/advisors - Estado de asesores
- GET /api/admin/advisors/stats - Estadísticas de asesores
- PUT /api/admin/advisors/{id}/status - Cambiar estado de asesor

---

### **RF-008: Registrar Auditoría de Eventos**

**Descripción:**
El sistema debe registrar todos los eventos relevantes: creación de tickets, asignaciones, cambios de estado, envío de mensajes, y acciones de usuarios. La información debe incluir timestamp, tipo de evento, actor involucrado y cambios de estado para trazabilidad completa.

**Prioridad:** Media

**Actor Principal:** Sistema (automatizado)

**Precondiciones:**
- Sistema de auditoría configurado
- Base de datos de auditoría disponible
- Eventos del sistema operativos

**Modelo de Datos (Entidad AuditLog):**
- id: BIGSERIAL (primary key)
- timestamp: Timestamp, momento del evento
- eventType: String, tipo de evento (TICKET_CREADO, TICKET_ASIGNADO, etc.)
- actor: String, quién ejecutó la acción (SYSTEM, USER, ADVISOR)
- entityId: String, ID de la entidad afectada
- entityType: String, tipo de entidad (TICKET, ADVISOR, MESSAGE)
- oldState: JSON, estado anterior (nullable)
- newState: JSON, estado nuevo
- additionalData: JSON, datos adicionales del contexto

**Tipos de Eventos a Auditar:**
- TICKET_CREADO: Creación de nuevo ticket
- TICKET_ASIGNADO: Asignación a asesor
- TICKET_COMPLETADO: Finalización de atención
- MENSAJE_ENVIADO: Envío exitoso de mensaje
- MENSAJE_FALLIDO: Fallo en envío de mensaje
- ADVISOR_STATUS_CHANGED: Cambio de estado de asesor
- POSITION_UPDATED: Actualización de posición en cola

**Criterios de Aceptación (Gherkin):**

**Escenario 1: Auditoría de creación de ticket**
```gherkin
When se crea el ticket "C15" para cliente "12345678-9"
Then el sistema registra auditoría:
  {
    "eventType": "TICKET_CREADO",
    "actor": "SYSTEM",
    "entityId": "C15",
    "entityType": "TICKET",
    "oldState": null,
    "newState": {
      "numero": "C15",
      "status": "EN_ESPERA",
      "queueType": "CAJA",
      "positionInQueue": 3
    },
    "additionalData": {
      "nationalId": "12345678-9",
      "branchOffice": "Sucursal Centro"
    }
  }
```

**Escenario 2: Auditoría de asignación de ticket**
```gherkin
When el ticket "P08" es asignado al asesor "María González"
Then el sistema registra:
  {
    "eventType": "TICKET_ASIGNADO",
    "actor": "SYSTEM",
    "entityId": "P08",
    "entityType": "TICKET",
    "oldState": {"status": "EN_ESPERA", "assignedAdvisor": null},
    "newState": {"status": "ATENDIENDO", "assignedAdvisor": "María González"},
    "additionalData": {
      "advisorId": 1,
      "moduleNumber": 3
    }
  }
```

**Escenario 3: Auditoría de envío de mensaje**
```gherkin
When se envía exitosamente mensaje "totem_es_tu_turno" para ticket "E05"
Then el sistema registra:
  {
    "eventType": "MENSAJE_ENVIADO",
    "actor": "SYSTEM",
    "entityId": "msg_12345",
    "entityType": "MESSAGE",
    "newState": {
      "plantilla": "totem_es_tu_turno",
      "estadoEnvio": "ENVIADO",
      "telegramMessageId": "67890"
    },
    "additionalData": {
      "ticketNumero": "E05",
      "intentos": 1
    }
  }
```

**Escenario 4: Auditoría de cambio manual de asesor**
```gherkin
When el supervisor cambia el estado del asesor ID 2 a OFFLINE
Then el sistema registra:
  {
    "eventType": "ADVISOR_STATUS_CHANGED",
    "actor": "USER",
    "entityId": "2",
    "entityType": "ADVISOR",
    "oldState": {"status": "AVAILABLE"},
    "newState": {"status": "OFFLINE"},
    "additionalData": {
      "reason": "Almuerzo",
      "changedBy": "supervisor@banco.com"
    }
  }
```

**Escenario 5: Consulta de auditoría por ticket**
```gherkin
Given existen registros de auditoría para ticket "C20"
When se consulta GET /api/admin/audit/ticket/C20
Then el sistema retorna historial completo:
  {
    "ticketNumero": "C20",
    "events": [
      {
        "timestamp": "2025-12-09T10:00:00Z",
        "eventType": "TICKET_CREADO",
        "status": "EN_ESPERA"
      },
      {
        "timestamp": "2025-12-09T10:15:00Z",
        "eventType": "POSITION_UPDATED",
        "oldPosition": 5,
        "newPosition": 3
      },
      {
        "timestamp": "2025-12-09T10:25:00Z",
        "eventType": "TICKET_ASIGNADO",
        "advisor": "Juan Pérez"
      }
    ]
  }
```

**Postcondiciones:**
- Todos los eventos críticos registrados
- Trazabilidad completa de cambios
- Datos disponibles para análisis y reportes
- Cumplimiento de requisitos de auditoría

**Endpoints HTTP:**
- GET /api/admin/audit/ticket/{numero} - Auditoría por ticket
- GET /api/admin/audit/events - Eventos recientes
- GET /api/admin/audit/search - Búsqueda de eventos

---

## 5. Matriz de Trazabilidad

### 5.1 Requerimientos Funcionales vs Beneficios vs Endpoints

| RF | Nombre | Beneficio Principal | Endpoints HTTP |
|----|--------|--------------------|-----------------|
| RF-001 | Crear Ticket Digital | Digitalización del proceso | POST /api/tickets |
| RF-002 | Notificaciones Telegram | Movilidad del cliente | Ninguno (automatizado) |
| RF-003 | Calcular Posición | Transparencia de tiempos | GET /api/tickets/{numero}/position |
| RF-004 | Asignar Automáticamente | Eficiencia operacional | PUT /api/admin/advisors/{id}/status |
| RF-005 | Gestionar Colas | Organización por prioridades | GET /api/admin/queues/{type} |
| RF-006 | Consultar Estado | Visibilidad para cliente | GET /api/tickets/{uuid} |
| RF-007 | Panel Monitoreo | Supervisión operacional | GET /api/admin/dashboard |
| RF-008 | Auditoría | Trazabilidad y cumplimiento | GET /api/admin/audit/events |

### 5.2 Matriz de Dependencias entre RFs

| RF Origen | RF Dependiente | Tipo de Dependencia | Descripción |
|-----------|----------------|--------------------|--------------|
| RF-001 | RF-002 | Secuencial | Ticket debe existir para enviar mensajes |
| RF-001 | RF-003 | Simultánea | Posición se calcula al crear ticket |
| RF-003 | RF-004 | Condicional | Asignación actualiza posiciones |
| RF-004 | RF-002 | Trigger | Asignación dispara mensaje 3 |
| RF-001 | RF-008 | Simultánea | Creación genera evento de auditoría |
| RF-004 | RF-008 | Simultánea | Asignación genera evento de auditoría |

---

## 6. Modelo de Datos Consolidado

### 6.1 Entidades Principales

**Entidad Ticket:**
- codigoReferencia: UUID (PK)
- numero: String (UK)
- nationalId: String
- telefono: String (nullable)
- branchOffice: String
- queueType: Enum
- status: Enum
- positionInQueue: Integer
- estimatedWaitMinutes: Integer
- createdAt: Timestamp
- assignedAdvisor: FK a Advisor (nullable)
- assignedModuleNumber: Integer (nullable)

**Entidad Advisor:**
- id: BIGSERIAL (PK)
- name: String
- email: String
- status: Enum
- moduleNumber: Integer
- assignedTicketsCount: Integer
- queueTypes: Array
- lastAssignedAt: Timestamp

**Entidad Mensaje:**
- id: BIGSERIAL (PK)
- ticket_id: FK a Ticket
- plantilla: String
- estadoEnvio: Enum
- fechaProgramada: Timestamp
- fechaEnvio: Timestamp (nullable)
- telegramMessageId: String (nullable)
- intentos: Integer

**Entidad AuditLog:**
- id: BIGSERIAL (PK)
- timestamp: Timestamp
- eventType: String
- actor: String
- entityId: String
- entityType: String
- oldState: JSON (nullable)
- newState: JSON
- additionalData: JSON

---

## 7. Casos de Uso Principales

### CU-001: Flujo Completo de Atención
**Actor:** Cliente
**Flujo:**
1. Cliente crea ticket (RF-001)
2. Sistema envía confirmación (RF-002)
3. Cliente sale de sucursal
4. Sistema calcula posición continuamente (RF-003)
5. Sistema envía pre-aviso (RF-002)
6. Cliente regresa a sucursal
7. Sistema asigna a asesor (RF-004)
8. Sistema envía notificación final (RF-002)
9. Cliente es atendido
10. Todos los eventos auditados (RF-008)

### CU-002: Supervisión Operacional
**Actor:** Supervisor
**Flujo:**
1. Supervisor accede al dashboard (RF-007)
2. Revisa métricas en tiempo real
3. Identifica colas con alta demanda
4. Cambia estado de asesores según necesidad
5. Monitorea alertas automáticas
6. Consulta auditoría para análisis (RF-008)

### CU-003: Gestión de Múltiples Prioridades
**Actor:** Sistema
**Flujo:**
1. Tickets creados en diferentes colas (RF-005)
2. Sistema mantiene orden FIFO por cola
3. Asesor se libera
4. Sistema selecciona cola de mayor prioridad (RF-004)
5. Asigna ticket más antiguo de esa cola
6. Actualiza posiciones de otros tickets (RF-003)

---

## 8. Matriz de Endpoints HTTP

| Método | Endpoint | RF | Descripción |
|--------|----------|----|--------------|
| POST | /api/tickets | RF-001 | Crear nuevo ticket |
| GET | /api/tickets/{uuid} | RF-006 | Consultar ticket por UUID |
| GET | /api/tickets/{numero}/position | RF-003 | Consultar posición por número |
| GET | /api/admin/dashboard | RF-007 | Métricas generales del dashboard |
| GET | /api/admin/queues | RF-005 | Resumen de todas las colas |
| GET | /api/admin/queues/{type} | RF-005 | Estado de cola específica |
| GET | /api/admin/queues/{type}/stats | RF-005 | Estadísticas de cola |
| GET | /api/admin/advisors | RF-007 | Estado de todos los asesores |
| GET | /api/admin/advisors/stats | RF-007 | Estadísticas de asesores |
| PUT | /api/admin/advisors/{id}/status | RF-004 | Cambiar estado de asesor |
| GET | /api/admin/summary | RF-007 | Resumen ejecutivo |
| GET | /api/admin/audit/ticket/{numero} | RF-008 | Auditoría por ticket |
| GET | /api/admin/audit/events | RF-008 | Eventos de auditoría recientes |
| GET | /api/health | - | Health check del sistema |

**Total: 14 endpoints HTTP**

---

## 9. Validaciones y Reglas de Formato

### 9.1 Validaciones de Entrada

**RUT/ID Nacional:**
- Formato: 12345678-9 (Chile) o equivalente por país
- Obligatorio para crear ticket
- Validación de dígito verificador

**Teléfono:**
- Formato: +56XXXXXXXXX (internacional)
- Opcional (si no se proporciona, no se envían mensajes)
- Validación de formato internacional

**Tipo de Cola:**
- Valores permitidos: CAJA, PERSONAL_BANKER, EMPRESAS, GERENCIA
- Obligatorio para crear ticket

### 9.2 Reglas de Formato de Respuesta

**Timestamps:**
- Formato ISO 8601: "2025-12-09T14:30:00Z"
- Zona horaria UTC en APIs
- Conversión a hora local en interfaces

**Números de Ticket:**
- Formato: [Prefijo][01-99]
- Reinicio diario del contador
- Único por sucursal y día

**UUIDs:**
- Formato UUID v4 estándar
- Ejemplo: "a1b2c3d4-e5f6-7g8h-9i0j-k1l2m3n4o5p6"

---

## 10. Checklist de Validación

### 10.1 Completitud

- ✅ 8 Requerimientos Funcionales documentados
- ✅ 13 Reglas de Negocio numeradas
- ✅ 44+ Escenarios Gherkin totales
- ✅ 4 Enumeraciones especificadas
- ✅ 3 Entidades principales definidas
- ✅ 14 Endpoints HTTP mapeados
- ✅ Matriz de trazabilidad completa

### 10.2 Claridad

- ✅ Cada RF tiene descripción clara
- ✅ Precondiciones y postcondiciones definidas
- ✅ Ejemplos JSON válidos
- ✅ Algoritmos de cálculo especificados
- ✅ Plantillas de mensajes con formato HTML
- ✅ Estados y transiciones claras

### 10.3 Trazabilidad

- ✅ RFs vinculados a beneficios de negocio
- ✅ Reglas de negocio aplicadas a RFs
- ✅ Dependencias entre RFs identificadas
- ✅ Casos de uso principales documentados
- ✅ Eventos de auditoría mapeados

### 10.4 Formato Profesional

- ✅ Numeración consistente (RF-XXX, RN-XXX)
- ✅ Tablas bien formateadas
- ✅ Jerarquía clara con ## y ###
- ✅ Formato Gherkin correcto
- ✅ Sin menciones de tecnologías específicas

---

## 11. Glosario

| Término | Definición |
|---------|-------------|
| **Asesor** | Ejecutivo bancario que atiende clientes en módulos |
| **Backoff Exponencial** | Técnica de reintentos con intervalos crecientes |
| **Chat ID** | Identificador único de usuario en Telegram |
| **Cola** | Fila virtual de tickets esperando atención |
| **FIFO** | First In, First Out - Primero en entrar, primero en salir |
| **Gherkin** | Lenguaje para escribir criterios de aceptación |
| **Módulo** | Estación de trabajo de un asesor (numerados 1-5) |
| **NPS** | Net Promoter Score - Métrica de satisfacción |
| **Scheduler** | Componente que ejecuta tareas programadas |
| **Ticket** | Turno digital asignado a un cliente |
| **UUID** | Identificador único universal |

---

**Documento preparado por:** Analista de Negocio Senior  
**Fecha de finalización:** Diciembre 2025  
**Versión:** 1.0  
**Estado:** Completo para revisión

**Próximos pasos:**
1. Revisión por stakeholders
2. Diseño de arquitectura técnica
3. Planificación de desarrollo
4. Definición de casos de prueba