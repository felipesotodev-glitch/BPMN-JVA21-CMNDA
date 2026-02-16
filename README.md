# BPMN-JVA21-CMNDA

Sistema BPMN (Business Process Model and Notation) de aprobaciones con 6 etapas, dashboard en tiempo real via WebSocket y JSON estandar entre etapas.

---

## Stack Tecnologico

| Componente | Tecnologia | Version |
|---|---|---|
| Lenguaje | Java | 21 (Temurin) |
| Framework | Spring Boot | 3.2.0 |
| Motor BPMN | Camunda BPM | 7.20.0 |
| Base de datos | MySQL | 8.x |
| Acceso a datos | JdbcTemplate + SimpleJdbcCall (Stored Procedures, sin JPA/ORM) | - |
| Comunicacion RT | WebSocket (STOMP + SockJS) | - |
| Documentacion API | SpringDoc OpenAPI (Swagger UI) | 2.3.0 |
| Serializacion | Jackson + jackson-datatype-jsr310 | - |
| Build | Maven | 3.9+ |
| Contenedor | Docker (multi-stage build) | - |
| Deploy | Railway | - |

---

## Arquitectura General

```
┌─────────────┐      REST / WS       ┌──────────────────────────────────────┐
│   Frontend   │ ◄──────────────────► │           Spring Boot 3.2           │
│ (Angular 20) │   STOMP + SockJS    │                                      │
└─────────────┘                      │  ┌────────────┐  ┌───────────────┐  │
                                     │  │ Controller │  │   Camunda     │  │
                                     │  │  (REST)    │──│   Engine      │  │
                                     │  └─────┬──────┘  └───┬───────────┘  │
                                     │        │             │              │
                                     │  ┌─────▼──────┐  ┌──▼───────────┐  │
                                     │  │  Service   │  │  Delegates   │  │
                                     │  │  Layer     │  │  + Listeners │  │
                                     │  └─────┬──────┘  └──┬───────────┘  │
                                     │        │             │              │
                                     │  ┌─────▼─────────────▼───────────┐  │
                                     │  │    Repository Layer           │  │
                                     │  │  (JdbcTemplate + SimpleJdbcCall) │
                                     │  └─────────────┬────────────────┘  │
                                     │                │                    │
                                     │  ┌─────────────▼────────────────┐  │
                                     │  │   WebSocket Notification     │  │
                                     │  │   Service (STOMP)            │  │
                                     │  └──────────────────────────────┘  │
                                     └──────────────────┬─────────────────┘
                                                        │
                                              ┌─────────▼─────────┐
                                              │   MySQL 8.x       │
                                              │   bpmn_approval   │
                                              │  (Stored Procs)   │
                                              └───────────────────┘
```

---

## Estructura del Proyecto

```
BPMN-JVA21-CMNDA/
├── src/
│   ├── main/
│   │   ├── java/com/bpmn/
│   │   │   ├── BpmnApplication.java              # Punto de entrada Spring Boot
│   │   │   ├── config/
│   │   │   │   ├── CorsConfig.java                # Configuracion CORS (API + WS)
│   │   │   │   ├── WebSocketConfig.java           # STOMP broker + endpoint /ws
│   │   │   │   └── OpenApiConfig.java             # Swagger UI metadata
│   │   │   ├── controller/
│   │   │   │   ├── ProcessController.java         # Endpoints REST del proceso
│   │   │   │   └── HealthController.java          # Health check /api/process/health
│   │   │   ├── delegate/
│   │   │   │   ├── ValidationDelegate.java        # Etapa 1 - Validacion Automatica
│   │   │   │   ├── TechnicalValidationDelegate.java # Etapa 4 - Validacion Tecnica
│   │   │   │   └── FinalRegistryDelegate.java     # Etapa 6 - Registro Final
│   │   │   ├── listener/
│   │   │   │   ├── ProcessStartListener.java      # Inicializa proceso + 6 etapas en BD
│   │   │   │   ├── ProcessEndListener.java        # Establece estado final del proceso
│   │   │   │   └── TaskAssignmentListener.java    # Asigna UserTasks a etapas
│   │   │   ├── model/
│   │   │   │   ├── ProcessStateDTO.java           # DTO principal del proceso
│   │   │   │   ├── StageInfoDTO.java              # DTO de cada etapa
│   │   │   │   ├── ProcessMetricsDTO.java         # Metricas calculadas
│   │   │   │   ├── DashboardSummaryDTO.java       # Resumen del dashboard
│   │   │   │   ├── TaskInfoDTO.java               # Info de tarea pendiente
│   │   │   │   ├── StartProcessRequestDTO.java    # Request para iniciar proceso
│   │   │   │   ├── TaskCompleteRequestDTO.java    # Request para completar tarea
│   │   │   │   ├── ProcessStatus.java             # Enum: INITIATED, IN_PROGRESS, COMPLETED, REJECTED, CANCELLED
│   │   │   │   └── StageStatus.java               # Enum: PENDING, IN_PROGRESS, COMPLETED, REJECTED, SKIPPED
│   │   │   ├── repository/
│   │   │   │   ├── ProcessRepository.java         # CRUD proceso via Stored Procedures
│   │   │   │   ├── StageRepository.java           # CRUD etapas via Stored Procedures
│   │   │   │   ├── TaskRepository.java            # Consulta tareas pendientes via SP
│   │   │   │   └── DashboardRepository.java       # KPIs y resumen via SP
│   │   │   ├── service/
│   │   │   │   ├── ProcessStateService.java       # Logica de negocio principal
│   │   │   │   └── WebSocketNotificationService.java # Notificaciones en tiempo real
│   │   │   └── exception/
│   │   │       ├── GlobalExceptionHandler.java    # Manejo global de errores REST
│   │   │       ├── ResourceNotFoundException.java # Excepcion 404
│   │   │       └── ErrorResponse.java             # DTO estandar de error
│   │   └── resources/
│   │       ├── processes/
│   │       │   └── approval-process.bpmn          # Definicion del proceso BPMN
│   │       ├── application.yml                    # Config local (dev)
│   │       └── application-railway.yml            # Config produccion (Railway)
│   └── test/
├── DOC/
│   ├── BD/                                        # Scripts SQL
│   │   ├── schema.sql                             # Schema completo (tablas + SPs)
│   │   ├── schema-railway.sql                     # Schema para Railway
│   │   ├── fix-collation-railway.sql              # Fix collation para Railway
│   │   └── railway-sp/                            # SPs especificos Railway
│   ├── Bitacora/                                  # Registro de sesiones de trabajo
│   ├── Guias/                                     # Guias de uso e instalacion
│   ├── Postman/                                   # Colecciones Postman
│   ├── Tecnico/                                   # Documentacion tecnica
│   └── requisitos.txt                             # Documento de requisitos completo
├── .github/
│   ├── workflows/
│   │   └── sonarqube-analysis.yml                 # CI: Build + Tests + SonarQube
│   └── copilot-instructions.md                    # Instrucciones Copilot
├── Dockerfile                                     # Multi-stage build (Maven -> JRE 21)
├── railway.json                                   # Config de deploy Railway
├── nixpacks.toml                                  # Config alternativa Railway (Nixpacks)
├── start.sh                                       # Script de inicio para Railway/Docker
├── start-backend.bat                              # Script de inicio para Windows
├── .env.railway.example                           # Variables de entorno Railway (ejemplo)
├── pom.xml                                        # Dependencias Maven
└── README.md
```

---

## Proceso BPMN - 6 Etapas

El proceso de aprobacion (`approval-process`) consta de 6 etapas secuenciales con gateways exclusivos entre cada una. Si cualquier etapa rechaza, el proceso termina inmediatamente.

```
[Inicio] ──► [E1: Validacion Automatica] ──► [Gateway] ──► [E2: Revision Inicial]
                                                  │                    │
                                                  ▼                    ▼
                                             [Rechazado]          [Gateway] ──► [E3: Aprobacion Supervisor]
                                                                       │                    │
                                                                       ▼                    ▼
                                                                  [Rechazado]          [Gateway] ──► [E4: Validacion Tecnica]
                                                                                            │                    │
                                                                                            ▼                    ▼
                                                                                       [Rechazado]          [Gateway] ──► [E5: Aprobacion Gerencia]
                                                                                                                 │                    │
                                                                                                                 ▼                    ▼
                                                                                                            [Rechazado]          [Gateway] ──► [E6: Registro Final] ──► [Completado]
                                                                                                                                      │
                                                                                                                                      ▼
                                                                                                                                 [Rechazado]
```

### Detalle de Etapas

| Etapa | Nombre | Tipo | Clase/Componente | Asignacion |
|---|---|---|---|---|
| 1 | Validacion Automatica | ServiceTask | `ValidationDelegate` | Automatica |
| 2 | Revision Inicial | UserTask | `TaskAssignmentListener` | `${initiator}` (usuario que inicio el proceso) |
| 3 | Aprobacion Supervisor | UserTask | `TaskAssignmentListener` | Grupo: `supervisors` |
| 4 | Validacion Tecnica | ServiceTask | `TechnicalValidationDelegate` | Automatica |
| 5 | Aprobacion Gerencia | UserTask | `TaskAssignmentListener` | Grupo: `managers` |
| 6 | Registro Final | ServiceTask | `FinalRegistryDelegate` | Automatica |

### Flujo de Ejecucion

1. **ProcessStartListener** (event: `start`): Crea el registro en `process_state` e inicializa las 6 etapas como `PENDING` en `stage_info`.
2. **Etapa 1** (automatica): `ValidationDelegate` valida que `businessKey` no este vacio. Resultado: `validationResult = true/false`.
3. **Gateway 1**: Si `validationResult == false` -> proceso rechazado. Si `true` -> continua a Etapa 2.
4. **Etapa 2** (manual): `TaskAssignmentListener` asigna la tarea. El usuario debe aprobar o rechazar via API.
5. **Gateway 2**: Si `approved == false` -> proceso rechazado. Si `true` -> continua a Etapa 3.
6. **Etapa 3** (manual): Similar a Etapa 2 pero asignada al grupo `supervisors`.
7. **Gateway 3**: Evaluacion de aprobacion.
8. **Etapa 4** (automatica): `TechnicalValidationDelegate` verifica que la aprobacion previa fue positiva.
9. **Gateway 4**: Si `technicalValidationResult == false` -> rechazado.
10. **Etapa 5** (manual): Aprobacion final por grupo `managers`.
11. **Gateway 5**: Evaluacion final.
12. **Etapa 6** (automatica): `FinalRegistryDelegate` marca el proceso como `COMPLETED`.
13. **ProcessEndListener** (event: `end`): Establece `endTime` y estado final (`COMPLETED` o `REJECTED`).

Cada cambio de estado notifica al frontend via WebSocket (`/topic/process-updates`).

---

## API REST

Base path: `/api/process`

### Endpoints

| Metodo | Ruta | Descripcion | Request Body | Response |
|---|---|---|---|---|
| `POST` | `/start` | Iniciar nuevo proceso | `StartProcessRequestDTO` | `201` - `ProcessStateDTO` |
| `GET` | `/{processInstanceId}` | Obtener estado completo de un proceso | - | `200` - `ProcessStateDTO` / `404` |
| `GET` | `/active` | Listar todos los procesos activos | - | `200` - `List<ProcessStateDTO>` |
| `POST` | `/task/{taskId}/complete` | Completar tarea manual (UserTask) | `TaskCompleteRequestDTO` | `200` - `ProcessStateDTO` / `404` |
| `GET` | `/tasks` | Listar tareas pendientes (UserTasks) | - | `200` - `List<TaskInfoDTO>` |
| `GET` | `/dashboard` | Resumen del dashboard con KPIs | - | `200` - `DashboardSummaryDTO` |
| `GET` | `/health` | Health check del servicio | - | `200` - `{status, service, timestamp}` |

### Swagger UI

Disponible en: `http://localhost:8080/swagger-ui.html`

API Docs JSON: `http://localhost:8080/api-docs`

### Ejemplos de Request/Response

**Iniciar proceso:**

```bash
POST /api/process/start
Content-Type: application/json

{
  "businessKey": "SOL-2026-001",
  "description": "Solicitud de aprobacion de proyecto",
  "additionalData": {
    "departamento": "TI",
    "monto": 50000
  }
}
```

**Completar tarea:**

```bash
POST /api/process/task/{taskId}/complete
Content-Type: application/json

{
  "decision": "APPROVED",
  "comments": "Documentacion revisada y aprobada"
}
```

La decision acepta: `"APPROVED"` o `"REJECTED"`.

---

## WebSocket (Tiempo Real)

| Configuracion | Valor |
|---|---|
| Endpoint | `/ws` (SockJS) |
| Protocolo | STOMP |
| Broker prefix | `/topic` |
| App prefix | `/app` |
| Topico de actualizaciones | `/topic/process-updates` |

El servicio `WebSocketNotificationService` envia un `ProcessStateDTO` completo al topico cada vez que cambia el estado de un proceso o etapa (inicio, progreso, completado, rechazado).

### Conexion desde cliente

```javascript
const socket = new SockJS('http://localhost:8080/ws');
const stompClient = Stomp.over(socket);

stompClient.connect({}, () => {
  stompClient.subscribe('/topic/process-updates', (message) => {
    const processState = JSON.parse(message.body);
    console.log('Actualizacion:', processState);
  });
});
```

---

## JSON Estandar

Estructura JSON unificada que fluye entre todas las etapas del proceso:

```json
{
  "processInstanceId": "12345",
  "processDefinitionKey": "approval-process",
  "businessKey": "SOL-2026-001",
  "additionalData": "{\"departamento\":\"TI\"}",
  "status": "IN_PROGRESS",
  "currentStage": 3,
  "startTime": "2026-02-16T10:30:00",
  "endTime": null,
  "stages": [
    {
      "stageNumber": 1,
      "stageName": "Validacion Automatica",
      "status": "COMPLETED",
      "assignee": null,
      "startTime": "2026-02-16T10:30:00",
      "completionTime": "2026-02-16T10:30:01",
      "durationInMillis": 1000,
      "taskId": null,
      "comments": "Validacion exitosa"
    },
    {
      "stageNumber": 2,
      "stageName": "Revision Inicial",
      "status": "COMPLETED",
      "assignee": "admin",
      "startTime": "2026-02-16T10:30:01",
      "completionTime": "2026-02-16T10:35:00",
      "durationInMillis": 299000,
      "taskId": "67890",
      "comments": "Aprobado sin observaciones"
    },
    {
      "stageNumber": 3,
      "stageName": "Aprobacion Supervisor",
      "status": "IN_PROGRESS",
      "assignee": null,
      "startTime": "2026-02-16T10:35:00",
      "completionTime": null,
      "durationInMillis": null,
      "taskId": "67891",
      "comments": null
    }
  ],
  "metrics": {
    "totalDurationInMillis": 300000,
    "completedStages": 2,
    "pendingStages": 3,
    "completionPercentage": 33.33,
    "bottleneckStage": "Revision Inicial"
  }
}
```

### Enums

**ProcessStatus:** `INITIATED` | `IN_PROGRESS` | `COMPLETED` | `REJECTED` | `CANCELLED`

**StageStatus:** `PENDING` | `IN_PROGRESS` | `COMPLETED` | `REJECTED` | `SKIPPED`

---

## Base de Datos

### Motor y Esquema

- **Motor:** MySQL 8.x
- **Base de datos:** `bpmn_approval`
- **Charset:** `utf8mb4` / `utf8mb4_unicode_ci`
- **Acceso:** JdbcTemplate + SimpleJdbcCall (sin JPA/Hibernate)

### Tablas

#### `process_state`

Estado principal de cada proceso de aprobacion.

| Columna | Tipo | Descripcion |
|---|---|---|
| `id` | BIGINT (PK, AI) | Identificador interno |
| `process_instance_id` | VARCHAR(64) UNIQUE | ID de instancia Camunda |
| `process_definition_key` | VARCHAR(64) | Clave de definicion del proceso |
| `business_key` | VARCHAR(100) | Clave de negocio |
| `additional_data` | TEXT | Datos adicionales en formato JSON |
| `status` | ENUM | INITIATED, IN_PROGRESS, COMPLETED, REJECTED, CANCELLED |
| `current_stage` | INT | Etapa actual (1-6) |
| `start_time` | DATETIME | Fecha/hora de inicio |
| `end_time` | DATETIME | Fecha/hora de finalizacion |
| `created_at` | TIMESTAMP | Fecha de creacion del registro |
| `updated_at` | TIMESTAMP | Ultima actualizacion |

Indices: `idx_status`, `idx_business_key`, `idx_current_stage`

#### `stage_info`

Informacion detallada de cada etapa por proceso.

| Columna | Tipo | Descripcion |
|---|---|---|
| `id` | BIGINT (PK, AI) | Identificador interno |
| `process_instance_id` | VARCHAR(64) FK | Referencia a `process_state` |
| `stage_number` | INT | Numero de etapa (1-6) |
| `stage_name` | VARCHAR(100) | Nombre de la etapa |
| `status` | ENUM | PENDING, IN_PROGRESS, COMPLETED, REJECTED, SKIPPED |
| `assignee` | VARCHAR(64) | Usuario asignado |
| `start_time` | DATETIME | Inicio de la etapa |
| `completion_time` | DATETIME | Finalizacion de la etapa |
| `duration_in_millis` | BIGINT | Duracion en milisegundos |
| `task_id` | VARCHAR(64) | ID de tarea Camunda |
| `comments` | TEXT | Comentarios de la decision |
| `created_at` | TIMESTAMP | Fecha de creacion |
| `updated_at` | TIMESTAMP | Ultima actualizacion |

Constraint unico: `(process_instance_id, stage_number)`

### Stored Procedures

| Procedimiento | Descripcion | Parametros |
|---|---|---|
| `sp_process_get_state` | Obtener estado completo de un proceso (2 result sets: proceso + etapas) | `p_process_instance_id` |
| `sp_process_list_active` | Listar procesos activos (INITIATED, IN_PROGRESS) con conteo de etapas | - |
| `sp_process_save_state` | Insertar o actualizar estado de un proceso (UPSERT) | `p_process_instance_id`, `p_process_definition_key`, `p_business_key`, `p_additional_data`, `p_status`, `p_current_stage`, `p_start_time`, `p_end_time` |
| `sp_stage_update` | Insertar o actualizar una etapa (UPSERT con calculo automatico de duracion) | `p_process_instance_id`, `p_stage_number`, `p_stage_name`, `p_status`, `p_assignee`, `p_task_id`, `p_comments` |
| `sp_dashboard_summary` | Resumen del dashboard (4 result sets: KPIs, tareas pendientes, distribucion por etapa, ultimos 10 procesos) | - |
| `sp_task_list_pending` | Listar tareas pendientes (UserTasks en etapas 2, 3, 5 con status IN_PROGRESS) | - |

---

## Capas de la Arquitectura

### 1. Controller Layer

- **ProcessController** (`/api/process`): Expone los 6 endpoints REST principales. Usa anotaciones OpenAPI/Swagger para documentacion automatica.
- **HealthController** (`/api/process/health`): Endpoint de salud para monitoreo externo (Kubernetes, ELB, Railway).

### 2. Service Layer

- **ProcessStateService**: Orquesta la logica de negocio. Interactua con Camunda `RuntimeService` y `TaskService` para iniciar procesos y completar tareas. Coordina la persistencia con los repositorios y la notificacion via WebSocket.
- **WebSocketNotificationService**: Publica actualizaciones de estado al topico STOMP `/topic/process-updates` usando `SimpMessagingTemplate`.

### 3. Delegate Layer (Camunda JavaDelegates)

Los delegates implementan `JavaDelegate` y ejecutan la logica de las tareas automaticas (ServiceTasks):

- **ValidationDelegate** (Etapa 1): Valida que el `businessKey` no sea nulo ni vacio. Establece `validationResult`.
- **TechnicalValidationDelegate** (Etapa 4): Verifica que la variable `approved` sea `true` de la etapa anterior. Establece `technicalValidationResult`.
- **FinalRegistryDelegate** (Etapa 6): Registra la aprobacion final. Marca el proceso como `COMPLETED` y establece `endTime`.

Cada delegate actualiza la etapa en BD, notifica via WebSocket, y establece variables del proceso para los gateways.

### 4. Listener Layer (Camunda Event Listeners)

- **ProcessStartListener** (ExecutionListener, event: `start`): Crea el registro inicial en `process_state`, inicializa las 6 etapas como `PENDING`, y notifica via WebSocket.
- **ProcessEndListener** (ExecutionListener, event: `end`): Establece `endTime` y determina el estado final (`COMPLETED` o `REJECTED` segun la variable `rejected`).
- **TaskAssignmentListener** (TaskListener, event: `create`): Mapea el `taskDefinitionKey` al numero de etapa, actualiza la etapa como `IN_PROGRESS` con `taskId` y `assignee`, y notifica via WebSocket.

### 5. Repository Layer

Acceso a datos exclusivamente via Stored Procedures usando `SimpleJdbcCall`:

- **ProcessRepository**: `sp_process_get_state`, `sp_process_list_active`, `sp_process_save_state`. Incluye mappers de `ResultSet` a DTOs y calculo de metricas.
- **StageRepository**: `sp_stage_update` e inicializacion de las 6 etapas.
- **TaskRepository**: `sp_task_list_pending`.
- **DashboardRepository**: `sp_dashboard_summary` (4 result sets: KPIs, tareas pendientes, distribucion por etapa, procesos recientes).

### 6. Exception Handling

`GlobalExceptionHandler` (`@RestControllerAdvice`) maneja las siguientes excepciones:

| Excepcion | HTTP Status | Descripcion |
|---|---|---|
| `ResourceNotFoundException` | 404 | Tarea o proceso no encontrado |
| `HttpMessageNotReadableException` | 400 | JSON malformado en request body |
| `DataIntegrityViolationException` | 409 | Violacion de FK o unique constraint |
| `ProcessEngineException` | 500 / 409 | Error del motor Camunda (detecta FK constraint como 409) |
| `NoResourceFoundException` | 404 | Recurso estatico no encontrado |
| `Exception` (generico) | 500 | Cualquier error no controlado |

Todas las respuestas de error usan el DTO `ErrorResponse` con campos: `status`, `error`, `message`, `path`, `timestamp`.

---

## Configuracion

### Perfiles Spring

| Perfil | Archivo | Uso |
|---|---|---|
| default | `application.yml` | Desarrollo local |
| railway | `application-railway.yml` | Produccion en Railway |

### Configuracion Local (`application.yml`)

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/bpmn_approval
    username: root
    password: 12345678

camunda:
  bpm:
    admin-user:
      id: admin
      password: admin
    database:
      schema-update: true
    history-level: full

app:
  cors:
    allowed-origins: http://localhost:4200,http://localhost:4202
```

### Variables de Entorno (Railway)

| Variable | Descripcion | Ejemplo |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Perfil activo | `railway` |
| `DATABASE_URL` | JDBC URL de MySQL | `jdbc:mysql://host:port/bpmn_approval?...` |
| `MYSQL_USER` | Usuario MySQL | `root` |
| `MYSQL_PASSWORD` | Password MySQL | - |
| `DB_POOL_SIZE` | Tamano del pool de conexiones | `5` |
| `CAMUNDA_ADMIN_USER` | Usuario admin Camunda | `admin` |
| `CAMUNDA_ADMIN_PASSWORD` | Password admin Camunda | - |
| `FRONTEND_URL` | URL del frontend para CORS | `https://frontend.up.railway.app` |
| `PORT` | Puerto del servidor (asignado por Railway) | `8080` |

---

## Deploy

### Docker (Multi-stage Build)

El `Dockerfile` usa un build en dos etapas:

1. **Build stage** (`maven:3.9-eclipse-temurin-21-alpine`): Compila el proyecto con Maven.
2. **Runtime stage** (`eclipse-temurin:21-jre-alpine`): Ejecuta el JAR con un usuario no-root (`spring`).

```bash
docker build -t bpmn-approval .
docker run -p 8080:8080 \
  -e DATABASE_URL=jdbc:mysql://host:port/bpmn_approval \
  -e MYSQL_USER=root \
  -e MYSQL_PASSWORD=password \
  bpmn-approval
```

Caracteristicas del contenedor:
- Usuario no-root por seguridad
- Health check integrado (`/api/process/health`)
- JVM optimizada: `-Xmx512m -Xms256m -XX:+UseG1GC`
- Script `start.sh` con espera de MySQL (wait-for-db)

### Railway

Configurado via `railway.json`:
- Builder: `DOCKERFILE`
- Health check: `/api/process/health` (timeout: 600s)
- Restart policy: `ON_FAILURE` (max 3 reintentos)

---

## CI/CD

### GitHub Actions

Workflow: `.github/workflows/sonarqube-analysis.yml`

Se ejecuta en push/PR a las ramas `main`, `master`, `develop`.

**Jobs:**

1. **backend-build**: Java 21 + Maven -> `mvn clean verify` + `mvn jacoco:report` + SonarQube scan (si `SONAR_TOKEN` esta configurado).
2. **frontend-build**: Node.js 18 -> `npm ci` + `ng lint` + `ng test` (ChromeHeadless) + `ng build --configuration production`.

---

## Desarrollo Local

### Prerequisitos

- Java 21 (Temurin)
- Maven 3.9+
- MySQL 8.x
- Git

### Configurar Base de Datos

```bash
mysql -u root -p < DOC/BD/schema.sql
```

Esto crea la base de datos `bpmn_approval`, las tablas `process_state` y `stage_info`, y los 6 stored procedures.

### Ejecutar

```bash
# Linux / macOS
mvn spring-boot:run

# Windows
start-backend.bat
```

### URLs Locales

| Servicio | URL |
|---|---|
| API REST | http://localhost:8080/api/process |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| API Docs (JSON) | http://localhost:8080/api-docs |
| Camunda Cockpit | http://localhost:8080/camunda/app/cockpit/ |
| Camunda Tasklist | http://localhost:8080/camunda/app/tasklist/ |
| WebSocket | ws://localhost:8080/ws |
| Health Check | http://localhost:8080/api/process/health |

### Credenciales por defecto (desarrollo)

| Servicio | Usuario | Password |
|---|---|---|
| MySQL | root | 12345678 |
| Camunda Admin | admin | admin |

---

## CORS

La configuracion CORS (`CorsConfig`) soporta:
- Origenes exactos y patrones con wildcard
- Rutas: `/api/**` y `/ws/**`
- Metodos: GET, POST, PUT, DELETE, OPTIONS
- Credentials: habilitado
- Max age: 3600 segundos

Origenes por defecto (dev): `http://localhost:4200`, `http://localhost:4202`, `http://127.0.0.1:4200`

---

## Camunda BPM

### Configuracion

- Auto-create schema: habilitado (`schema-update: true`)
- History level: `full`
- Serializacion: `application/json`
- Authorization: deshabilitada
- History TTL: 180 dias

### Definicion del Proceso

Archivo: `src/main/resources/processes/approval-process.bpmn`

- Process ID: `approval-process`
- Nombre: "Proceso de Aprobacion"
- Executable: `true`
- Listeners de proceso: `processStartListener` (start), `processEndListener` (end)
- Listeners de tarea: `taskAssignmentListener` (create) en UserTasks

### Componentes Camunda

| Componente Spring | Nombre Bean | Uso en BPMN |
|---|---|---|
| `ValidationDelegate` | `validationDelegate` | `delegateExpression` en Stage1 |
| `TechnicalValidationDelegate` | `technicalValidationDelegate` | `delegateExpression` en Stage4 |
| `FinalRegistryDelegate` | `finalRegistryDelegate` | `delegateExpression` en Stage6 |
| `ProcessStartListener` | `processStartListener` | `delegateExpression` en ExecutionListener |
| `ProcessEndListener` | `processEndListener` | `delegateExpression` en ExecutionListener |
| `TaskAssignmentListener` | `taskAssignmentListener` | `delegateExpression` en TaskListener |

### Variables del Proceso

| Variable | Tipo | Establecida por | Usada por |
|---|---|---|---|
| `businessKey` | String | `ProcessStateService.startProcess()` | `ValidationDelegate` |
| `description` | String | `ProcessStateService.startProcess()` | - |
| `additionalData` | String | `ProcessStateService.startProcess()` | `ProcessStartListener` |
| `initiator` | String | `ProcessStateService.startProcess()` | BPMN (assignee Etapa 2) |
| `validationResult` | Boolean | `ValidationDelegate` | Gateway 1 |
| `approved` | Boolean | `ProcessStateService.completeTask()` | Gateways 2, 3, 5 / `TechnicalValidationDelegate` |
| `decision` | String | `ProcessStateService.completeTask()` | - |
| `comments` | String | `ProcessStateService.completeTask()` | - |
| `technicalValidationResult` | Boolean | `TechnicalValidationDelegate` | Gateway 4 |
| `rejected` | Boolean | Motor Camunda | `ProcessEndListener` |
