# Proyecto 1 - IA con Amazon Q

## Descripción

Proyecto de capacitación que incluye documentación completa de requerimientos funcionales para un sistema ticketero digital con notificaciones en tiempo real.

## Estructura del Proyecto

```
capacitacionjava/
├── .amazonq/
│   ├── agents/          # Configuración de agentes Amazon Q
│   └── rules/           # Reglas de desarrollo (Java 21, Spring Boot)
├── docs/
│   ├── REQUERIMIENTOS-FUNCIONALES.md  # Documento principal de RFs
│   └── project-requirements.md        # Requerimientos de negocio
├── .mcp-config.json     # Configuración MCP para GitHub
├── .env.example         # Ejemplo de variables de entorno
└── README.md
```

## Documentación

### Requerimientos Funcionales

El documento principal `docs/REQUERIMIENTOS-FUNCIONALES.md` contiene:

- **8 Requerimientos Funcionales** (RF-001 a RF-008)
- **13 Reglas de Negocio** numeradas
- **48 Escenarios Gherkin** con criterios de aceptación
- **4 Entidades** de datos principales
- **14 Endpoints HTTP** mapeados
- **Matrices de trazabilidad** completas

### Características del Sistema

- **Sistema Ticketero Digital** para instituciones financieras
- **Notificaciones automáticas** vía Telegram
- **Gestión de múltiples colas** con prioridades
- **Panel de monitoreo** en tiempo real
- **Auditoría completa** de eventos

## Configuración

1. Copiar `.env.example` a `.env`
2. Configurar tu token de GitHub personal
3. Configurar el MCP según necesidades

## Tecnologías

- **Java 21** con features modernas
- **Spring Boot 3.x** con mejores prácticas
- **Telegram Bot API** para notificaciones
- **Arquitectura en capas** estándar

## Reglas de Desarrollo

El proyecto incluye reglas específicas para:
- **Java 21 Features**: Records, Text Blocks, Pattern Matching, Virtual Threads
- **Spring Boot Patterns**: Inyección de dependencias, arquitectura en capas

## Autor

Proyecto de capacitación - Ciclo completo de desarrollo de software