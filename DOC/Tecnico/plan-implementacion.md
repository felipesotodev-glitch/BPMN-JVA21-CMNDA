# Plan de Implementacion - BPMN Approval System

## Fase 1: Backend (Spring Boot 3.2.0 + Camunda 7.20.0)

### 1.1 Estructura Maven + Configuracion Base

| #   | Archivo                                               | Descripcion                                                                                     |
| --- | ----------------------------------------------------- | ----------------------------------------------------------------------------------------------- |
| 1   | `BPMN-JVA21-CMNDA/pom.xml`                                     | Maven POM con Spring Boot 3.2.0, Camunda 7.20.0, MySQL connector, spring-websocket, spring-jdbc |
| 2   | `BPMN-JVA21-CMNDA/src/main/resources/application.yml`          | Puerto 8080, datasource MySQL (bpmn_approval), Camunda config, WebSocket endpoints              |
| 3   | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/BpmnApplication.java` | Clase main Spring Boot                                                                          |

### 1.2 Modelo (DTOs - JSON Estandar)

| #   | Archivo                                                            | Descripcion                                                                                                                                          |
| --- | ------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------- |
| 4   | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/model/ProcessStateDTO.java`        | DTO principal: processInstanceId, processDefinitionKey, businessKey, status, currentStage, startTime, endTime, List<StageInfoDTO>, ProcessMetricsDTO |
| 5   | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/model/StageInfoDTO.java`           | DTO etapa: stageNumber, stageName, status, assignee, startTime, completionTime, durationInMillis, taskId, comments                                   |
| 6   | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/model/ProcessMetricsDTO.java`      | DTO metricas: totalDurationInMillis, completedStages, pendingStages, completionPercentage, bottleneckStage                                           |
| 7   | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/model/DashboardSummaryDTO.java`    | DTO dashboard: totalProcesses, activeCount, completedCount, rejectedCount, cancelledCount, pendingTasks, stageDistribution                           |
| 8   | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/model/TaskInfoDTO.java`            | DTO tarea: taskId, processInstanceId, businessKey, stageNumber, stageName, assignee, startTime                                                       |
| 9   | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/model/TaskCompleteRequestDTO.java` | DTO request: decision (APPROVED/REJECTED), comments                                                                                                  |
| 10  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/model/StartProcessRequestDTO.java` | DTO request: businessKey, description, additionalData                                                                                                |
| 11  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/model/ProcessStatus.java`          | Enum: INITIATED, IN_PROGRESS, COMPLETED, REJECTED, CANCELLED                                                                                         |
| 12  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/model/StageStatus.java`            | Enum: PENDING, IN_PROGRESS, COMPLETED, REJECTED, SKIPPED                                                                                             |

### 1.3 Configuracion

| #   | Archivo                                                      | Descripcion                                                        |
| --- | ------------------------------------------------------------ | ------------------------------------------------------------------ |
| 13  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/config/WebSocketConfig.java` | STOMP over SockJS. Endpoint: /ws, Broker: /topic, App prefix: /app |
| 14  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/config/CorsConfig.java`      | Permitir origen http://localhost:4200                              |

### 1.4 Repository (MySQL Stored Procedures via JdbcTemplate)

| #   | Archivo                                                              | Descripcion                                                                                                                                  |
| --- | -------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------- |
| 15  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/repository/ProcessRepository.java`   | getProcessState(id) -> sp_process_get_state, listActiveProcesses() -> sp_process_list_active, saveProcessState(...) -> sp_process_save_state |
| 16  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/repository/StageRepository.java`     | updateStage(...) -> sp_stage_update                                                                                                          |
| 17  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/repository/DashboardRepository.java` | getDashboardSummary() -> sp_dashboard_summary                                                                                                |
| 18  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/repository/TaskRepository.java`      | listPendingTasks() -> sp_task_list_pending                                                                                                   |

### 1.5 Service (Logica de Negocio)

| #   | Archivo                                                                    | Descripcion                                                                                                                  |
| --- | -------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------- |
| 19  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/service/ProcessStateService.java`          | Orquesta: iniciar proceso Camunda, construir JSON estandar, guardar estado en BD, calcular metricas, enviar WebSocket update |
| 20  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/service/WebSocketNotificationService.java` | Envia ProcessStateDTO via SimpMessagingTemplate a /topic/process-updates                                                     |

### 1.6 Controller (REST API)

| #   | Archivo                                                            | Descripcion                                                                                                                               |
| --- | ------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------- |
| 21  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/controller/ProcessController.java` | POST /api/process/start, GET /api/process/{id}, GET /api/process/active, POST /api/process/task/{taskId}/complete, GET /api/process/tasks |

### 1.7 Delegates (Camunda JavaDelegate - Tareas Automaticas)

| #   | Archivo                                                                    | Descripcion                                                                                                    |
| --- | -------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------- |
| 22  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/delegate/ValidationDelegate.java`          | Etapa 1: valida datos formulario, setVariable("validationResult", true/false), actualiza stage_info via SP     |
| 23  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/delegate/TechnicalValidationDelegate.java` | Etapa 4: valida criterios tecnicos, setVariable("technicalValidationResult", true/false), actualiza stage_info |
| 24  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/delegate/FinalRegistryDelegate.java`       | Etapa 6: registra aprobacion final, cierra proceso, status=COMPLETED, actualiza stage_info                     |

### 1.8 Listeners (Eventos Camunda)

| #   | Archivo                                                               | Descripcion                                                                                      |
| --- | --------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------ |
| 25  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/listener/ProcessStartListener.java`   | Al iniciar proceso: crea registro en process_state + inicializa 6 stages en stage_info, envia WS |
| 26  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/listener/TaskAssignmentListener.java` | Al asignar tarea: actualiza stage con taskId y assignee, envia WS                                |
| 27  | `BPMN-JVA21-CMNDA/src/main/java/com/bpmn/listener/ProcessEndListener.java`     | Al finalizar proceso: sets endTime, status=COMPLETED/REJECTED, envia WS                          |

### 1.9 Proceso BPMN

| #   | Archivo                                                      | Descripcion                                                                                                                                                                                                                                                                                                          |
| --- | ------------------------------------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 28  | `BPMN-JVA21-CMNDA/src/main/resources/processes/approval-process.bpmn` | XML BPMN 2.0: StartEvent -> Stage1(ServiceTask, validationDelegate) -> Gateway -> Stage2(UserTask, ${initiator}) -> Stage3(UserTask, group:supervisors) -> Stage4(ServiceTask, technicalValidationDelegate) -> Gateway -> Stage5(UserTask, group:managers) -> Stage6(ServiceTask, finalRegistryDelegate) -> EndEvent |

### Resumen Backend: 28 archivos

---

## Fase 2: Frontend (Angular 20)

### 2.1 Proyecto Angular + Configuracion

| #   | Archivo                                         | Descripcion                                                  |
| --- | ----------------------------------------------- | ------------------------------------------------------------ |
| 1   | `BPMN-ANG20-CMNDA/` (ng new)                            | Crear proyecto Angular 20 con: standalone, SCSS, sin SSR     |
| 2   | `BPMN-ANG20-CMNDA/proxy.conf.json`                      | Proxy /api -> http://localhost:8080, /ws -> ws (websocket)   |
| 3   | `BPMN-ANG20-CMNDA/src/environments/environment.ts`      | apiUrl: http://localhost:8080, wsUrl: ws://localhost:8080/ws |
| 4   | `BPMN-ANG20-CMNDA/src/environments/environment.prod.ts` | URLs de produccion                                           |
| 5   | `BPMN-ANG20-CMNDA/src/styles.scss`                      | Estilos globales, paleta colores estados, tipografia         |

### 2.2 Modelos TypeScript

| #   | Archivo                                          | Descripcion                                                                            |
| --- | ------------------------------------------------ | -------------------------------------------------------------------------------------- |
| 6   | `BPMN-ANG20-CMNDA/src/app/models/process-state.model.ts` | Interfaces: ProcessState, StageInfo, ProcessMetrics. Enums: ProcessStatus, StageStatus |
| 7   | `BPMN-ANG20-CMNDA/src/app/models/task.model.ts`          | Interfaces: TaskInfo, TaskCompleteRequest                                              |
| 8   | `BPMN-ANG20-CMNDA/src/app/models/dashboard.model.ts`     | Interfaces: DashboardSummary, ChartData                                                |

### 2.3 Servicios

| #   | Archivo                                          | Descripcion                                                                                                 |
| --- | ------------------------------------------------ | ----------------------------------------------------------------------------------------------------------- |
| 9   | `BPMN-ANG20-CMNDA/src/app/services/process.service.ts`   | HttpClient: startProcess(), getProcessState(), getActiveProcesses(), completeTask(), getPendingTasks()      |
| 10  | `BPMN-ANG20-CMNDA/src/app/services/websocket.service.ts` | STOMP + SockJS: connect(), disconnect(), onProcessUpdate(): Observable<ProcessState>, reconexion automatica |
| 11  | `BPMN-ANG20-CMNDA/src/app/services/dashboard.service.ts` | Combina ProcessService + WebSocketService, calcula KPIs, formatea datos Chart.js, BehaviorSubjects          |

### 2.4 Componentes de Pagina

| #   | Archivo                                                                              | Descripcion                                                                                            |
| --- | ------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------ |
| 12  | `BPMN-ANG20-CMNDA/src/app/components/dashboard/dashboard.component.ts\|html\|scss`           | 4 KPI cards, grafico dona (estados), grafico barras (etapas), tabla ultimos 10 procesos                |
| 13  | `BPMN-ANG20-CMNDA/src/app/components/process-list/process-list.component.ts\|html\|scss`     | Tabla paginada, filtros estado/fecha, ordenacion, columnas: ID, BK, Estado, Etapa, %, Inicio, Duracion |
| 14  | `BPMN-ANG20-CMNDA/src/app/components/process-detail/process-detail.component.ts\|html\|scss` | Cabecera datos proceso, linea de tiempo 6 etapas, metricas, boton completar tarea                      |
| 15  | `BPMN-ANG20-CMNDA/src/app/components/task-list/task-list.component.ts\|html\|scss`           | Tabla tareas pendientes, filtro por asignado/grupo                                                     |
| 16  | `BPMN-ANG20-CMNDA/src/app/components/task-complete/task-complete.component.ts\|html\|scss`   | Formulario reactivo: decision (Aprobar/Rechazar), comentarios, validacion, confirmacion                |
| 17  | `BPMN-ANG20-CMNDA/src/app/components/new-process/new-process.component.ts\|html\|scss`       | Formulario reactivo: businessKey, descripcion, datos adicionales JSON                                  |

### 2.5 Componentes Compartidos

| #   | Archivo                                                                                       | Descripcion                                                     |
| --- | --------------------------------------------------------------------------------------------- | --------------------------------------------------------------- |
| 18  | `BPMN-ANG20-CMNDA/src/app/components/shared/header/header.component.ts\|html\|scss`                   | Barra superior con titulo y navegacion                          |
| 19  | `BPMN-ANG20-CMNDA/src/app/components/shared/sidebar/sidebar.component.ts\|html\|scss`                 | Menu lateral con enlaces a rutas                                |
| 20  | `BPMN-ANG20-CMNDA/src/app/components/shared/status-badge/status-badge.component.ts\|html\|scss`       | Badge con color segun estado (verde, azul, gris, rojo, naranja) |
| 21  | `BPMN-ANG20-CMNDA/src/app/components/shared/stage-timeline/stage-timeline.component.ts\|html\|scss`   | Linea de tiempo horizontal 6 etapas reutilizable                |
| 22  | `BPMN-ANG20-CMNDA/src/app/components/shared/confirm-dialog/confirm-dialog.component.ts\|html\|scss`   | Dialogo confirmacion generico                                   |
| 23  | `BPMN-ANG20-CMNDA/src/app/components/shared/loading-spinner/loading-spinner.component.ts\|html\|scss` | Indicador de carga                                              |

### 2.6 Routing + Config + Interceptors

| #   | Archivo                                              | Descripcion                                                                                                                                          |
| --- | ---------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- |
| 24  | `BPMN-ANG20-CMNDA/src/app/app.routes.ts`                     | Rutas: / -> Dashboard, /processes -> List, /processes/:id -> Detail, /tasks -> TaskList, /tasks/:taskId/complete -> TaskComplete, /new -> NewProcess |
| 25  | `BPMN-ANG20-CMNDA/src/app/app.config.ts`                     | provideRouter, provideHttpClient (withInterceptors), provideAnimations                                                                               |
| 26  | `BPMN-ANG20-CMNDA/src/app/app.component.ts\|html\|scss`      | Layout: header + sidebar + router-outlet                                                                                                             |
| 27  | `BPMN-ANG20-CMNDA/src/app/interceptors/error.interceptor.ts` | Manejo global errores HTTP, toast de error                                                                                                           |

### Resumen Frontend: 27 items (muchos con 3 archivos .ts+.html+.scss)

---

## Fase 3: Integracion y Verificacion

| #   | Tarea                  | Descripcion                                                                          |
| --- | ---------------------- | ------------------------------------------------------------------------------------ |
| 1   | Compilar backend       | `cd BPMN-JVA21-CMNDA && mvn clean compile`                                                    |
| 2   | Iniciar backend        | `cd BPMN-JVA21-CMNDA && mvn spring-boot:run` (verifica Camunda auto-deploy BPMN)              |
| 3   | Instalar deps frontend | `cd BPMN-ANG20-CMNDA && npm install` (Chart.js, ng2-charts, @stomp/stompjs, sockjs-client)   |
| 4   | Iniciar frontend       | `cd BPMN-ANG20-CMNDA && ng serve --proxy-config proxy.conf.json`                             |
| 5   | Test E2E basico        | Iniciar proceso desde /new, verificar en /processes, completar tareas, ver dashboard |

---

## Orden de Ejecucion Propuesto

```
BACKEND (primero - el frontend depende de los endpoints):
  Bloque 1: pom.xml + application.yml + BpmnApplication.java
  Bloque 2: Enums + DTOs (model/)
  Bloque 3: Config (WebSocket + CORS)
  Bloque 4: Repository (4 archivos - SP calls)
  Bloque 5: Service (ProcessStateService + WebSocketNotificationService)
  Bloque 6: Controller (ProcessController)
  Bloque 7: Delegates (3 JavaDelegates)
  Bloque 8: Listeners (3 event listeners)
  Bloque 9: approval-process.bpmn
  Bloque 10: Compilar y verificar

FRONTEND (despues del backend):
  Bloque 1: ng new + proxy + environments + styles
  Bloque 2: Modelos TypeScript (3 archivos)
  Bloque 3: Servicios (process, websocket, dashboard)
  Bloque 4: Componentes compartidos (6 shared components)
  Bloque 5: App shell (app.component + routes + config + interceptor)
  Bloque 6: Componentes de pagina (6 page components)
  Bloque 7: Instalar dependencias adicionales (chart.js, stomp, sockjs)
  Bloque 8: Compilar y verificar
```

---

## Dependencias Maven (pom.xml)

```xml
<!-- Core -->
spring-boot-starter-web          3.2.0
spring-boot-starter-websocket    3.2.0
spring-boot-starter-jdbc         3.2.0

<!-- Camunda -->
camunda-bpm-spring-boot-starter  7.20.0

<!-- MySQL -->
mysql-connector-j                8.x (runtime)

<!-- Utilidades -->
lombok                           (optional)
jackson-databind                 (incluido en spring-web)
```

## Dependencias NPM (package.json)

```json
"@stomp/stompjs": "^7.0.0",
"sockjs-client": "^1.6.1",
"chart.js": "^4.4.0",
"ng2-charts": "^5.0.0",
"rxjs": "^7.8.0"
```

---

## Notas Importantes

1. **NO JPA/Hibernate** - Todo acceso a BD via JdbcTemplate + SimpleJdbcCall + Stored Procedures
2. **NO Quarkus** - Solo Spring Boot annotations (@RestController, @Autowired, @Component)
3. **Angular Standalone** - Sin NgModules, todos los componentes standalone: true
4. **WebSocket** - Cada cambio de estado del proceso envia update por STOMP a /topic/process-updates
5. **Camunda embebido** - El motor BPMN corre dentro del Spring Boot, auto-deploy del .bpmn al iniciar
6. **BD existente** - bpmn_approval ya esta creada en MySQL con 2 tablas + 6 SPs
