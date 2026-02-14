# BPMN Approval System - Copilot Instructions

## Contexto del Proyecto

Sistema BPMN (Business Process Model and Notation) de aprobaciones con 6 etapas,
dashboard en tiempo real via WebSocket, y JSON estandar entre etapas.

## Stack Tecnologico

- **Motor BPMN:** Camunda 7.20.0
- **Backend:** Spring Boot 3.2.0 + Java 21 (C:\Program Files\Java\jdk-21)
- **Frontend:** Angular 20 (Standalone Components)
- **Base de datos:** MySQL 8.x (C:\Program Files\MySQL\MySQL Server 8.0) - Stored Procedures, sin ORM
- **Comunicacion RT:** WebSocket (STOMP + SockJS)
- **Charts:** Chart.js 4.4 + ng2-charts 5.x
- **Build Backend:** Maven
- **Build Frontend:** Angular CLI 20.x

## Proceso de Negocio - 6 Etapas

```
[Inicio] -> [E1: Validacion Auto] -> [E2: Revision Inicial] -> [E3: Aprobacion Supervisor]
         -> [E4: Validacion Tecnica] -> [E5: Aprobacion Gerencia] -> [E6: Registro Final] -> [Fin]
```

| Etapa | Nombre                | Tipo        | Asignado                    |
| ----- | --------------------- | ----------- | --------------------------- |
| 1     | Validacion Automatica | ServiceTask | validationDelegate          |
| 2     | Revision Inicial      | UserTask    | ${initiator}                |
| 3     | Aprobacion Supervisor | UserTask    | grupo: supervisors          |
| 4     | Validacion Tecnica    | ServiceTask | technicalValidationDelegate |
| 5     | Aprobacion Gerencia   | UserTask    | grupo: managers             |
| 6     | Registro Final        | ServiceTask | finalRegistryDelegate       |

## JSON Estandar (entre etapas)

```json
{
  "processInstanceId": "string",
  "processDefinitionKey": "string",
  "businessKey": "string",
  "status": "INITIATED | IN_PROGRESS | COMPLETED | REJECTED | CANCELLED",
  "currentStage": 1-6,
  "startTime": "ISO 8601",
  "endTime": "ISO 8601 | null",
  "stages": [{
    "stageNumber": 1,
    "stageName": "string",
    "status": "PENDING | IN_PROGRESS | COMPLETED | REJECTED | SKIPPED",
    "assignee": "string | null",
    "startTime": "ISO 8601 | null",
    "completionTime": "ISO 8601 | null",
    "durationInMillis": "number | null",
    "taskId": "string | null",
    "comments": "string | null"
  }],
  "metrics": {
    "totalDurationInMillis": 0,
    "completedStages": 0,
    "pendingStages": 6,
    "completionPercentage": 0.0,
    "bottleneckStage": "N/A"
  }
}
```

## REGLAS CRITICAS (NUNCA IGNORAR)

### Framework Backend: Spring Boot (NO Quarkus)

```java
// CORRECTO - Spring Boot
@RestController
@RequestMapping("/api/process")
@CrossOrigin(origins = "http://localhost:4200")
public class ProcessController {
    @Autowired private RuntimeService runtimeService;
}

// PROHIBIDO - Quarkus
@Path("/api/process")  // NO USAR
@Inject RuntimeService runtimeService;  // NO USAR
```

### Camunda JavaDelegate Pattern

```java
// CORRECTO - Delegate para tareas automaticas
@Component("validationDelegate")
public class ValidationDelegate implements JavaDelegate {
    @Override
    public void execute(DelegateExecution execution) {
        String processInstanceId = execution.getProcessInstanceId();
        execution.setVariable("validationResult", true);
    }
}
```

### WebSocket - Actualizacion en Tiempo Real

```java
// Backend: Enviar actualizacion
@Autowired private SimpMessagingTemplate messagingTemplate;
messagingTemplate.convertAndSend("/topic/process-updates", processState);

// Frontend: Recibir actualizacion
webSocketService.onProcessUpdate().subscribe(state => {
    this.updateDashboard(state);
});
```

### Angular 20 - Standalone Components

```typescript
@Component({
  standalone: true,
  imports: [CommonModule, RouterModule, BaseChartDirective],
  selector: "app-dashboard",
  templateUrl: "./dashboard.component.html",
})
export class DashboardComponent {}
```

### Base de Datos: MySQL + Stored Procedures (NO JPA/Hibernate)

```java
// CORRECTO - Repository con JdbcTemplate + Stored Procedures
@Repository
public class ProcessRepository {
    private final JdbcTemplate jdbcTemplate;

    public ProcessStateDTO getProcessState(String processInstanceId) {
        SimpleJdbcCall call = new SimpleJdbcCall(jdbcTemplate)
            .withProcedureName("sp_process_get_state");
        Map<String, Object> result = call.execute(
            new MapSqlParameterSource("p_process_instance_id", processInstanceId));
        return mapToDTO(result);
    }
}

// PROHIBIDO - JPA / Hibernate
@Entity // NO USAR
public interface ProcessRepository extends JpaRepository<...> {} // NO USAR
```

## Endpoints REST API

```
POST   /api/process/start                  - Iniciar nuevo proceso
GET    /api/process/{processInstanceId}     - Obtener estado
GET    /api/process/active                  - Listar procesos activos
POST   /api/process/task/{taskId}/complete  - Completar tarea manual
GET    /api/process/tasks                   - Listar tareas pendientes
WS     /ws (STOMP)                          - Canal WebSocket
       /topic/process-updates               - Topico de actualizaciones
```

## Arquitectura de Carpetas

```
BPMN/
├── BPMN-JVA21-CMNDA/                 # Spring Boot + Camunda (Backend)
│   ├── src/main/java/com/bpmn/
│   │   ├── config/                   # WebSocketConfig, CorsConfig
│   │   ├── controller/               # ProcessController
│   │   ├── delegate/                 # ValidationDelegate, TechnicalValidationDelegate, FinalRegistryDelegate
│   │   ├── listener/                 # Event listeners Camunda
│   │   ├── model/                    # ProcessStateDTO (JSON estandar)
│   │   ├── repository/              # Acceso a BD via Stored Procedures (JdbcTemplate)
│   │   └── service/                  # ProcessStateService
│   ├── src/main/resources/
│   │   ├── processes/                # approval-process.bpmn
│   │   └── application.yml
│   └── pom.xml
├── BPMN-ANG20-CMNDA/                 # Angular 20 Dashboard (Frontend)
│   └── src/app/
│       ├── components/
│       │   ├── dashboard/            # KPI cards + graficos Chart.js
│       │   ├── process-list/         # Tabla paginada de procesos
│       │   ├── process-detail/       # Linea de tiempo 6 etapas
│       │   ├── task-list/            # Tareas pendientes
│       │   ├── task-complete/        # Formulario completar tarea
│       │   ├── new-process/          # Iniciar nuevo proceso
│       │   └── shared/              # StatusBadge, StageTimeline, Header, Sidebar
│       ├── services/
│       │   ├── process.service.ts    # HTTP calls
│       │   ├── websocket.service.ts  # STOMP + SockJS
│       │   └── dashboard.service.ts  # Logica dashboard
│       ├── models/
│       │   ├── process-state.model.ts
│       │   ├── task.model.ts
│       │   └── dashboard.model.ts
│       ├── guards/
│       ├── interceptors/
│       ├── app.routes.ts
│       └── app.config.ts
└── DOC/
    ├── Bitacora/                     # Registro cronologico de sesiones
    │   └── YYYY-MM-DD_descripcion.md
    ├── BD/                           # Scripts SQL (schema, stored procedures)
    │   └── schema.sql                # Schema completo actualizado
    ├── Postman/                      # Colecciones Postman para pruebas API
    │   └── BPMN-Approval-System.postman_collection.json
    └── requisitos.txt
```

## Frontend Routes

| Ruta                    | Componente             | Descripcion               |
| ----------------------- | ---------------------- | ------------------------- |
| /                       | DashboardComponent     | Vista principal con KPIs  |
| /processes              | ProcessListComponent   | Tabla procesos activos    |
| /processes/:id          | ProcessDetailComponent | Detalle + linea de tiempo |
| /tasks                  | TaskListComponent      | Tareas pendientes         |
| /tasks/:taskId/complete | TaskCompleteComponent  | Completar tarea manual    |
| /new                    | NewProcessComponent    | Iniciar nuevo proceso     |

## Dashboard - Metricas

- 4 KPI cards: Activos, Completados, Rechazados, Tareas Pendientes
- Grafico de dona: distribucion por estado
- Grafico de barras: procesos por etapa actual
- Tabla rapida: ultimos 10 procesos
- Actualizacion en tiempo real via WebSocket

## Paleta de Colores (Estados)

| Estado      | Color   | Hex     |
| ----------- | ------- | ------- |
| COMPLETED   | Verde   | #28a745 |
| IN_PROGRESS | Azul    | #007bff |
| PENDING     | Gris    | #6c757d |
| REJECTED    | Rojo    | #dc3545 |
| CANCELLED   | Naranja | #fd7e14 |

## Regla de Bitacora (DOC/Bitacora/)

Al finalizar cada sesion de trabajo, crear un archivo Markdown en `DOC/Bitacora/` con el siguiente formato:

**Nombre del archivo:** `YYYY-MM-DD_descripcion-breve.md`

**Plantilla:**

```markdown
# Bitacora - YYYY-MM-DD - Descripcion Breve

## Resumen

Breve descripcion de lo realizado en la sesion.

## Cambios Realizados

- [ ] Archivo/componente modificado o creado
- [ ] Archivo/componente modificado o creado

## Decisiones Tecnicas

- Descripcion de decisiones tomadas y su justificacion.

## Problemas Encontrados

- Problema y solucion aplicada (o pendiente).

## Pendientes / Siguiente Sesion

- Tareas que quedaron pendientes para la proxima sesion.

## Archivos Afectados

| Archivo      | Accion                      | Descripcion |
| ------------ | --------------------------- | ----------- |
| path/archivo | Creado/Modificado/Eliminado | Detalle     |
```

**Reglas:**

- Un archivo por sesion de trabajo
- Nombre sin tildes ni caracteres especiales
- Registrar TODOS los archivos creados, modificados o eliminados
- Si se trabaja multiples sesiones el mismo dia, agregar sufijo: `YYYY-MM-DD_sesion2_descripcion.md`

## Regla de Documentacion (DOC/)

Todo archivo de documentacion generado durante el proyecto debe alojarse en `DOC/` bajo subcarpetas semanticas. **NUNCA** crear documentos sueltos fuera de `DOC/`.

```
DOC/
├── Tecnico/                  # Documentacion tecnica del proyecto
│   ├── requisitos.md         # Requisitos funcionales y no funcionales
│   ├── arquitectura.md       # Patrones y diseño arquitectonico
│   ├── base-datos.md         # Schema, tablas, stored procedures
│   ├── api-endpoints.md      # Documentacion de endpoints REST
│   └── proceso-bpmn.md       # Detalle del proceso de 6 etapas
├── Guias/                    # Guias de uso e instalacion
│   ├── pauta-instalacion.md  # Pasos para instalar y configurar
│   ├── guia-desarrollo.md    # Convenciones y patrones de desarrollo
│   └── guia-rapida.md        # Quick start para nuevos desarrolladores
├── Seguridad/                # Checklists y politicas de seguridad
│   └── checklist-seguridad.md
├── QA/                       # Calidad y testing
│   ├── estrategia-testing.md
│   └── quality-gates.md
├── DevOps/                   # CI/CD e infraestructura
│   └── infraestructura.md
├── Postman/                  # Colecciones Postman para pruebas API
│   └── BPMN-Approval-System.postman_collection.json
├── BD/                       # Scripts SQL (schema, stored procedures, migraciones)
│   └── schema.sql            # Schema completo actualizado
└── Bitacora/                 # Registro cronologico de sesiones
    └── YYYY-MM-DD_descripcion.md
```

**Reglas de DOC/:**

- Subcarpetas con nombres semanticos y sin tildes
- Archivos en formato Markdown (.md) u otros formatos relevantes (.json para Postman, .sql para BD)
- Nombre descriptivo en minusculas con guiones: `pauta-instalacion.md`
- Cada subcarpeta agrupa documentos por ambito/dominio
- Si se necesita una nueva categoria, crear subcarpeta con nombre semantico
- **NUNCA crear archivos sueltos en la raiz de DOC/.** Todo archivo DEBE ir dentro de una subcarpeta semantica
- Antes de crear un archivo, verificar si existe una subcarpeta adecuada. Si no existe, crearla primero
- Ejemplos de subcarpetas por tipo de archivo:
  - Colecciones Postman → `DOC/Postman/`
  - Scripts SQL → `DOC/BD/`
  - Documentacion tecnica → `DOC/Tecnico/`
  - Registros de sesion → `DOC/Bitacora/`

**Reglas de DOC/BD/ (Scripts SQL):**

- Toda modificacion a la BD DEBE: actualizar `DOC/BD/schema.sql` Y ejecutarse de inmediato en MySQL
- `schema.sql` contiene el schema completo y actualizado (CREATE DATABASE, tablas, SPs, vistas)
- Ejecutar archivos .sql desde PowerShell: `cmd /c '"C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p12345678 --default-character-set=utf8mb4 < "path\archivo.sql"'`
- Ejecutar queries inline: `& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p12345678 -e "SQL;"`
- PowerShell NO soporta `<` para redireccion de input, siempre usar `cmd /c` con comillas simples
- Verificar cambios despues de ejecutar con SHOW TABLES / INFORMATION_SCHEMA

## Development Commands

```bash
# Backend (port 8080)
cd BPMN-JVA21-CMNDA
mvn spring-boot:run

# Frontend (port 4200)
cd BPMN-ANG20-CMNDA
ng serve --proxy-config proxy.conf.json

# Tests
cd BPMN-JVA21-CMNDA && mvn test
cd BPMN-ANG20-CMNDA && ng test

# Build
cd BPMN-JVA21-CMNDA && mvn clean package
cd BPMN-ANG20-CMNDA && ng build --configuration production
```

## Referencia Completa

Para detalles avanzados consultar: `.copilot/skills/`

- `tech-stack-reference.json` - Stack completo con versiones
- `architecture-patterns.json` - Patrones backend + frontend + BPMN
- `bpmn-process-model.json` - Detalle completo del proceso de 6 etapas
- `database-design.json` - Schema MySQL + Stored Procedures + Camunda tables
- `development-patterns.json` - Patrones de codigo Spring Boot + Angular
- `framework-detection.json` - Validacion de framework (Spring Boot, NO Quarkus)
- `security-checklist.json` - Checklist de seguridad
- `testing-strategy.json` - Estrategia de testing
- `project-execution.json` - Comandos de ejecucion
- `project-lifecycle.json` - Fases del proyecto
- `quality-assurance.json` - QA y quality gates
- `quick-start.json` - Guia rapida de inicio
