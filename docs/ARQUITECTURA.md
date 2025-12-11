# Arquitectura de Software - Sistema Ticketero Digital

**Proyecto:** Sistema de Gestión de Tickets con Notificaciones en Tiempo Real  
**Versión:** 1.0  
**Fecha:** Diciembre 2024  
**Arquitecto:** Amazon Q Developer

---

## 1. Resumen Ejecutivo

Este documento presenta la arquitectura de software para el Sistema Ticketero Digital, diseñado para instituciones financieras que requieren gestión automatizada de colas con notificaciones en tiempo real vía Telegram. El sistema maneja 25,000 tickets diarios distribuidos en 4 tipos de cola con diferentes prioridades, asignación automática a asesores, y auditoría completa de eventos.

La arquitectura propuesta utiliza Java 21 + Spring Boot 3.2.11 con PostgreSQL 16, priorizando simplicidad y mantenibilidad sobre complejidad prematura, siguiendo el principio 80/20 para maximizar valor con mínima complejidad técnica.

---

## 2. Stack Tecnológico

### 2.1 Backend Framework

**Selección:** Java 21 + Spring Boot 3.2.11

**Justificación:**

#### ¿Por qué Java 21?
- **Virtual Threads (Project Loom):** Manejo eficiente de concurrencia para schedulers que procesan mensajes cada 60 segundos
- **Records:** DTOs inmutables sin boilerplate para TicketRequest/Response
- **Pattern Matching:** Código más limpio para validaciones y transformaciones
- **Text Blocks:** Queries SQL multilinea legibles (JPQL y nativas)
- **LTS (Long Term Support):** Soporte hasta 2029, crítico para aplicaciones financieras
- **Ecosistema maduro:** 95% de instituciones financieras usan Java

#### ¿Por qué Spring Boot 3.2.11?
- **Spring Data JPA:** Reducción de 80% de código de acceso a datos
- **Spring Scheduling:** `@Scheduled` para procesamiento asíncrono de mensajes
- **Bean Validation:** Validación declarativa con `@Valid` en controllers
- **Actuator:** Endpoints de salud y métricas out-of-the-box
- **Amplia adopción:** Estándar en sector financiero

#### Alternativas Consideradas:

| Tecnología      | Pros                          | Contras                           | Decisión |
|-----------------|-------------------------------|-----------------------------------|----------|
| Node.js + NestJS| Async nativo, menor footprint | Menos maduro para apps críticas   | ❌ No    |
| Go + Gin        | Performance superior          | Ecosistema menos maduro para CRUD | ❌ No    |
| .NET Core       | Excelente tooling             | Licenciamiento, menos adopción    | ❌ No    |

### 2.2 Base de Datos

**Selección:** PostgreSQL 16

**Justificación:**

#### ¿Por qué PostgreSQL 16?
- **ACID compliant:** Crítico para transacciones financieras y asignación de tickets
- **JSONB:** Flexibilidad para almacenar metadata de mensajes Telegram
- **Índices avanzados:** B-tree, GiST para queries complejas de colas
- **Row-level locking:** Concurrencia segura para asignación automática de tickets
- **Particionamiento:** Escalabilidad para auditoría (millones de registros)
- **Open source:** Sin costos de licenciamiento

#### Alternativas Consideradas:

| Base de Datos | Pros                    | Contras                      | Decisión |
|---------------|-------------------------|------------------------------|----------|
| MySQL         | Amplia adopción         | Menor soporte de JSON        | ❌ No    |
| MongoDB       | Flexible schema         | No ACID para múltiples docs  | ❌ No    |
| Oracle        | Features empresariales  | Costos prohibitivos          | ❌ No    |

### 2.3 Migraciones de Base de Datos

**Selección:** Flyway

**Justificación:**

#### ¿Por qué Flyway?
- **Versionamiento automático:** Control de esquema de BD con V1__, V2__...
- **Rollback seguro:** Crítico para producción financiera
- **Integración nativa:** Spring Boot auto-configuración
- **Validación de checksums:** Detecta cambios manuales no autorizados
- **Simplicidad:** Archivos SQL planos, fácil de revisar

#### Alternativa:
- **Liquibase:** Más verboso (XML/YAML), overkill para este proyecto

### 2.4 Integración con Telegram

**Selección:** Telegram Bot HTTP API + RestTemplate

**Justificación:**

#### ¿Por qué Telegram Bot API?
- **Canal preferido:** Especificado por el cliente en requerimientos
- **API HTTP simple:** Bien documentada, fácil integración
- **Sin costo:** vs WhatsApp Business API ($0.005/mensaje)
- **Rate limits generosos:** 30 mensajes/segundo
- **HTML formatting:** Mensajes enriquecidos con emojis

#### ¿Por qué RestTemplate (no WebClient)?
- **Simplicidad:** API síncrona más fácil de debuggear
- **Volumen apropiado:** 75,000 mensajes/día = 0.9 msg/segundo
- **Menor curva de aprendizaje:** Equipo familiarizado
- **WebClient overkill:** Reactivo innecesario para este throughput

### 2.5 Containerización

**Selección:** Docker + Docker Compose

**Justificación:**

#### ¿Por qué Docker?
- **Paridad dev/prod:** "Funciona en mi máquina" → "Funciona en todas"
- **Multi-stage builds:** Imagen final <150MB
- **Aislamiento de dependencias:** Java 21 + PostgreSQL 16
- **Estándar industria:** 90% adopción en empresas

#### ¿Por qué Docker Compose?
- **Orquestación simple:** Dev/staging sin Kubernetes
- **Definición declarativa:** API + PostgreSQL + redes automáticas
- **Migración fácil:** A ECS/Fargate en AWS para producción

### 2.6 Build Tool

**Selección:** Maven 3.9+

**Justificación:**

#### ¿Por qué Maven?
- **Convención sobre configuración:** Estructura estándar
- **Repositorio central:** 10M+ artifacts disponibles
- **Plugins maduros:** Spring Boot Maven Plugin
- **Estándar empresarial:** Usado en 80% de proyectos Java financieros

#### Alternativa:
- **Gradle:** Más flexible pero mayor curva de aprendizaje

---

## 2.7 Resumen del Stack

| Componente | Tecnología | Versión | Justificación Principal |
|------------|------------|---------|-------------------------|
| Runtime | Java | 21 LTS | Virtual Threads + Records |
| Framework | Spring Boot | 3.2.11 | Ecosistema maduro + productividad |
| Base de Datos | PostgreSQL | 16 | ACID + JSONB + performance |
| Migraciones | Flyway | Auto | Versionamiento + simplicidad |
| Mensajería | Telegram Bot API | v6.0 | Requerimiento del cliente |
| HTTP Client | RestTemplate | Spring | Simplicidad para bajo volumen |
| Containerización | Docker | 24+ | Paridad dev/prod |
| Build | Maven | 3.9+ | Estándar empresarial |
