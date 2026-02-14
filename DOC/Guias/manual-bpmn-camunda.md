# Manual para Crear un Proceso BPMN con Camunda 7

## Tabla de Contenidos

1. [Que es BPMN](#1-que-es-bpmn)
2. [Que es Camunda](#2-que-es-camunda)
3. [Elementos BPMN Fundamentales](#3-elementos-bpmn-fundamentales)
4. [Estructura de un Archivo BPMN](#4-estructura-de-un-archivo-bpmn)
5. [Integracion con Spring Boot](#5-integracion-con-spring-boot)
6. [Arquitectura de Integracion Backend](#6-arquitectura-de-integracion-backend)
7. [Elementos Usados en el Proyecto](#7-elementos-usados-en-el-proyecto)
8. [Delegates (JavaDelegate)](#8-delegates-javadelegate)
9. [Listeners](#9-listeners)
10. [Variables de Proceso](#10-variables-de-proceso)
11. [Gateways y Condiciones](#11-gateways-y-condiciones)
12. [Ejemplo Completo: Proceso de Aprobacion](#12-ejemplo-completo-proceso-de-aprobacion)
13. [Herramientas de Diseño](#13-herramientas-de-diseno)
14. [Buenas Practicas](#14-buenas-practicas)
15. [Referencia Rapida](#15-referencia-rapida)

---

## 1. Que es BPMN

**BPMN** (Business Process Model and Notation) es un estandar grafico para modelar procesos de negocio. Permite representar visualmente el flujo de actividades, decisiones y eventos que componen un proceso empresarial.

### Caracteristicas principales

- **Estandar internacional** (ISO/IEC 19510) mantenido por el OMG (Object Management Group)
- **Notacion visual** comprensible tanto por analistas de negocio como por desarrolladores
- **Ejecutable**: los diagramas BPMN pueden ser ejecutados directamente por un motor de procesos
- **Interoperable**: formato XML estandarizado que permite exportar/importar entre herramientas

### Para que sirve

- Documentar procesos de negocio existentes
- Diseñar nuevos procesos
- Automatizar flujos de trabajo
- Comunicar requisitos entre areas tecnicas y de negocio

---

## 2. Que es Camunda

**Camunda** es un motor de procesos (BPM engine) que ejecuta diagramas BPMN. Permite orquestar procesos de negocio combinando tareas automaticas con tareas humanas.

### Camunda 7 vs Camunda 8

| Aspecto       | Camunda 7                   | Camunda 8              |
| ------------- | --------------------------- | ---------------------- |
| Arquitectura  | Embebido (dentro de la app) | Microservicios (Zeebe) |
| Integracion   | Spring Boot starter         | REST/gRPC externo      |
| Base de datos | Comparte BD con la app      | Base de datos propia   |
| Ideal para    | Monolitos, apps medianas    | Sistemas distribuidos  |

> Este proyecto usa **Camunda 7.20.0** embebido en Spring Boot.

### Componentes principales de Camunda 7

- **Process Engine**: Motor que ejecuta los procesos BPMN
- **RuntimeService**: API para iniciar y gestionar instancias de proceso
- **TaskService**: API para gestionar tareas de usuario (UserTasks)
- **HistoryService**: API para consultar historial de procesos
- **Camunda Webapps**: Interfaz web (Cockpit, Tasklist, Admin)

---

## 3. Elementos BPMN Fundamentales

### 3.1 Eventos (Events)

Los eventos representan algo que "sucede" durante el proceso.

| Elemento               | Simbolo             | Descripcion                          |
| ---------------------- | ------------------- | ------------------------------------ |
| **Start Event**        | Circulo verde       | Punto de inicio del proceso          |
| **End Event**          | Circulo rojo grueso | Punto de finalizacion del proceso    |
| **Intermediate Event** | Circulo doble       | Evento que ocurre durante el proceso |

```xml
<!-- Start Event -->
<bpmn:startEvent id="StartEvent_1" name="Inicio">
  <bpmn:outgoing>Flow_1</bpmn:outgoing>
</bpmn:startEvent>

<!-- End Event -->
<bpmn:endEvent id="EndEvent_1" name="Fin">
  <bpmn:incoming>Flow_N</bpmn:incoming>
</bpmn:endEvent>
```

### 3.2 Actividades (Activities)

Las actividades representan trabajo que se realiza.

| Elemento              | Descripcion                                  | Icono     |
| --------------------- | -------------------------------------------- | --------- |
| **Service Task**      | Tarea automatica ejecutada por codigo        | Engranaje |
| **User Task**         | Tarea manual que requiere interaccion humana | Persona   |
| **Script Task**       | Tarea que ejecuta un script inline           | Documento |
| **Send/Receive Task** | Envio/recepcion de mensajes                  | Sobre     |

```xml
<!-- Service Task (automatico) -->
<bpmn:serviceTask id="Task_Auto" name="Validacion"
                  camunda:delegateExpression="${validationDelegate}">
  <bpmn:incoming>Flow_In</bpmn:incoming>
  <bpmn:outgoing>Flow_Out</bpmn:outgoing>
</bpmn:serviceTask>

<!-- User Task (manual) -->
<bpmn:userTask id="Task_Manual" name="Revision"
               camunda:assignee="${initiator}">
  <bpmn:incoming>Flow_In</bpmn:incoming>
  <bpmn:outgoing>Flow_Out</bpmn:outgoing>
</bpmn:userTask>
```

### 3.3 Compuertas (Gateways)

Las compuertas controlan la divergencia y convergencia del flujo.

| Elemento              | Simbolo     | Descripcion                   |
| --------------------- | ----------- | ----------------------------- |
| **Exclusive Gateway** | Rombo con X | Solo un camino (decision)     |
| **Parallel Gateway**  | Rombo con + | Todos los caminos en paralelo |
| **Inclusive Gateway** | Rombo con O | Uno o mas caminos             |

```xml
<!-- Exclusive Gateway -->
<bpmn:exclusiveGateway id="Gateway_1" name="Aprobado?">
  <bpmn:incoming>Flow_In</bpmn:incoming>
  <bpmn:outgoing>Flow_Si</bpmn:outgoing>
  <bpmn:outgoing>Flow_No</bpmn:outgoing>
</bpmn:exclusiveGateway>
```

### 3.4 Flujos de Secuencia (Sequence Flows)

Conectan los elementos y definen el orden de ejecucion.

```xml
<!-- Flujo simple -->
<bpmn:sequenceFlow id="Flow_1" sourceRef="StartEvent_1" targetRef="Task_1" />

<!-- Flujo condicional -->
<bpmn:sequenceFlow id="Flow_Si" name="Si" sourceRef="Gateway_1" targetRef="Task_2">
  <bpmn:conditionExpression xsi:type="bpmn:tFormalExpression">
    ${approved == true}
  </bpmn:conditionExpression>
</bpmn:sequenceFlow>
```

---

## 4. Estructura de un Archivo BPMN

Un archivo `.bpmn` es un documento XML con la siguiente estructura:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<bpmn:definitions xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL"
                  xmlns:bpmndi="http://www.omg.org/spec/BPMN/20100524/DI"
                  xmlns:dc="http://www.omg.org/spec/DD/20100524/DC"
                  xmlns:di="http://www.omg.org/spec/DD/20100524/DI"
                  xmlns:camunda="http://camunda.org/schema/1.0/bpmn"
                  xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                  id="Definitions_1"
                  targetNamespace="http://bpmn.io/schema/bpmn">

  <!-- 1. DEFINICION DEL PROCESO -->
  <bpmn:process id="mi-proceso" name="Mi Proceso" isExecutable="true"
                camunda:historyTimeToLive="180">

    <!-- Listeners de proceso (opcional) -->
    <bpmn:extensionElements>
      <camunda:executionListener event="start" delegateExpression="${processStartListener}" />
      <camunda:executionListener event="end" delegateExpression="${processEndListener}" />
    </bpmn:extensionElements>

    <!-- Elementos del proceso: eventos, tareas, gateways, flujos -->
    <!-- ... -->

  </bpmn:process>

  <!-- 2. DIAGRAMA VISUAL (opcional, generado por el modelador) -->
  <bpmndi:BPMNDiagram id="BPMNDiagram_1">
    <bpmndi:BPMNPlane id="BPMNPlane_1" bpmnElement="mi-proceso">
      <!-- Posiciones y formas de los elementos visuales -->
    </bpmndi:BPMNPlane>
  </bpmndi:BPMNDiagram>

</bpmn:definitions>
```

### Secciones clave

| Seccion                | Descripcion                                                                         |
| ---------------------- | ----------------------------------------------------------------------------------- |
| `<bpmn:definitions>`   | Raiz del documento. Define namespaces XML                                           |
| `<bpmn:process>`       | Definicion logica del proceso (elementos, flujos)                                   |
| `<bpmndi:BPMNDiagram>` | Informacion visual (posiciones, tamanos). Generado automaticamente por herramientas |
| `camunda:` namespace   | Extensiones propias de Camunda (delegates, listeners, assignees)                    |

### Atributos importantes del proceso

```xml
<bpmn:process id="approval-process"      <!-- ID unico, usado para iniciar el proceso -->
              name="Proceso de Aprobacion" <!-- Nombre descriptivo -->
              isExecutable="true"          <!-- Debe ser true para que Camunda lo ejecute -->
              camunda:historyTimeToLive="180"> <!-- Dias de retencion del historial -->
```

---

## 5. Integracion con Spring Boot

### 5.1 Dependencia Maven

```xml
<dependency>
    <groupId>org.camunda.bpm.springboot</groupId>
    <artifactId>camunda-bpm-spring-boot-starter-webapp</artifactId>
    <version>7.20.0</version>
</dependency>
```

### 5.2 Configuracion (application.yml)

```yaml
camunda:
  bpm:
    admin-user:
      id: admin
      password: admin
      firstName: Admin
    filter:
      create: All Tasks
    database:
      schema-update: true # Crea/actualiza tablas de Camunda automaticamente
    history-level: full # Nivel de historial: none, activity, audit, full
    generic-properties:
      properties:
        history-time-to-live: P180D
```

### 5.3 Ubicacion del archivo BPMN

Los archivos `.bpmn` se colocan en:

```
src/main/resources/processes/    <-- Camunda auto-deploy desde aqui
    approval-process.bpmn
```

Camunda detecta y despliega automaticamente cualquier archivo `.bpmn` en esta carpeta al iniciar la aplicacion.

### 5.4 Iniciar un proceso desde Java

```java
@Autowired
private RuntimeService runtimeService;

// Iniciar proceso con variables
Map<String, Object> variables = new HashMap<>();
variables.put("businessKey", "SOL-2026-001");
variables.put("initiator", "admin");

ProcessInstance instance = runtimeService.startProcessInstanceByKey(
    "approval-process",           // ID del proceso en el BPMN
    "SOL-2026-001",               // Business Key (identificador de negocio)
    variables                     // Variables iniciales
);

String processInstanceId = instance.getProcessInstanceId();
```

### 5.5 Completar una tarea de usuario

```java
@Autowired
private TaskService taskService;

// Buscar tarea
Task task = taskService.createTaskQuery()
    .taskId(taskId)
    .singleResult();

// Completar con variables (las variables van al gateway)
Map<String, Object> variables = new HashMap<>();
variables.put("approved", true);
variables.put("comments", "Aprobado");

taskService.complete(taskId, variables);
```

---

## 6. Arquitectura de Integracion Backend

Esta seccion explica como el BPMN se integra con el backend Spring Boot del proyecto, mostrando la cadena completa desde una peticion HTTP hasta la ejecucion del proceso.

### 6.1 Diagrama de Arquitectura

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                         SPRING BOOT APPLICATION                            │
│                                                                             │
│  ┌──────────────┐    ┌────────────────────┐    ┌─────────────────────────┐  │
│  │  Controller   │───▶│  ProcessStateService │───▶│  Camunda RuntimeService │  │
│  │  (REST API)   │    │  (Logica negocio)    │    │  / TaskService          │  │
│  └──────────────┘    └────────────────────┘    └───────────┬─────────────┘  │
│         ▲                      ▲                           │                │
│         │                      │                           ▼                │
│  ┌──────┴───────┐    ┌────────┴───────────┐    ┌─────────────────────────┐  │
│  │  HTTP Request │    │  WebSocket Service  │    │  Motor BPMN (Camunda)   │  │
│  │  (Postman/    │    │  (Notificaciones   │    │                         │  │
│  │   Angular)    │    │   en tiempo real)   │    │  approval-process.bpmn  │  │
│  └──────────────┘    └────────────────────┘    └───────────┬─────────────┘  │
│                              ▲                             │                │
│                              │                             ▼                │
│                     ┌────────┴───────────┐    ┌─────────────────────────┐  │
│                     │   Repositories      │◀───│  Delegates + Listeners  │  │
│                     │   (JdbcTemplate +   │    │  (JavaDelegate,         │  │
│                     │    Stored Procs)    │    │   ExecutionListener,    │  │
│                     └────────┬───────────┘    │   TaskListener)         │  │
│                              │                └─────────────────────────┘  │
│                              ▼                                             │
│                     ┌────────────────────┐                                 │
│                     │    MySQL 8.x        │                                 │
│                     │  (process_state,    │                                 │
│                     │   stage_info)       │                                 │
│                     └────────────────────┘                                 │
└─────────────────────────────────────────────────────────────────────────────┘
```

### 6.2 Estructura de Carpetas del Backend

```
BPMN-JVA21-CMNDA/
├── src/main/java/com/bpmn/
│   ├── controller/
│   │   └── ProcessController.java          ← Endpoints REST (/api/process/*)
│   ├── service/
│   │   ├── ProcessStateService.java        ← Orquestador: conecta REST con Camunda
│   │   └── WebSocketNotificationService.java ← Envia actualizaciones en tiempo real
│   ├── delegate/
│   │   ├── ValidationDelegate.java         ← E1: Validacion Automatica (ServiceTask)
│   │   ├── TechnicalValidationDelegate.java ← E4: Validacion Tecnica (ServiceTask)
│   │   └── FinalRegistryDelegate.java      ← E6: Registro Final (ServiceTask)
│   ├── listener/
│   │   ├── ProcessStartListener.java       ← Al iniciar: crea registros en BD
│   │   ├── TaskAssignmentListener.java     ← Al crear UserTask: registra taskId
│   │   └── ProcessEndListener.java         ← Al finalizar: establece endTime
│   ├── repository/
│   │   ├── ProcessRepository.java          ← CRUD process_state (Stored Procedures)
│   │   ├── StageRepository.java            ← CRUD stage_info (Stored Procedures)
│   │   ├── TaskRepository.java             ← Consulta tareas pendientes
│   │   └── DashboardRepository.java        ← Metricas y KPIs
│   ├── model/
│   │   ├── ProcessStateDTO.java            ← JSON estandar del proceso
│   │   ├── StageInfoDTO.java               ← Informacion de cada etapa
│   │   ├── TaskInfoDTO.java                ← Informacion de tarea pendiente
│   │   └── ...                             ← Otros DTOs (Request, Dashboard, etc.)
│   ├── config/
│   │   ├── WebSocketConfig.java            ← STOMP + SockJS (/ws)
│   │   ├── CorsConfig.java                 ← CORS para Angular (localhost:4200)
│   │   └── OpenApiConfig.java              ← Swagger UI
│   └── exception/
│       ├── GlobalExceptionHandler.java     ← Manejo centralizado de errores
│       └── ResourceNotFoundException.java  ← Error 404 personalizado
├── src/main/resources/
│   ├── processes/
│   │   └── approval-process.bpmn          ← Definicion del proceso BPMN
│   └── application.yml                    ← Configuracion Spring Boot + Camunda
└── pom.xml                                ← Dependencias Maven
```

### 6.3 Flujo de Ejecucion: POST /api/process/start

Esta es la cadena completa que se ejecuta cuando se inicia un proceso:

```
1. HTTP POST /api/process/start
   Body: { "businessKey": "SOL-001", "description": "..." }
         │
         ▼
2. ProcessController.startProcess(request)
   → Recibe el request, delega al servicio
         │
         ▼
3. ProcessStateService.startProcess(request)
   → Prepara variables: {businessKey, description, initiator="admin"}
   → Llama: runtimeService.startProcessInstanceByKey("approval-process", ...)
         │
         ▼
4. CAMUNDA INICIA EJECUCION SINCRONA (todo ocurre en la misma transaccion):
         │
    4a.  ProcessStartListener.notify()       ← ExecutionListener event="start"
         → processRepository.saveProcessState()  (INSERT en process_state)
         → stageRepository.initializeStages()     (INSERT 6 registros en stage_info)
         → webSocketService.sendProcessUpdate()
         │
    4b.  ValidationDelegate.execute()        ← ServiceTask E1
         → stageRepository.updateStage(1, "IN_PROGRESS")
         → Valida businessKey → validationResult = true
         → stageRepository.updateStage(1, "COMPLETED")
         → execution.setVariable("validationResult", true)
         → webSocketService.sendProcessUpdate()
         │
    4c.  Gateway_Stage1 evalua: ${validationResult == true} → SI
         │
    4d.  TaskAssignmentListener.notify()     ← TaskListener event="create" en E2
         → stageRepository.updateStage(2, "IN_PROGRESS", assignee, taskId)
         → processRepository.saveProcessState(currentStage=2)
         → webSocketService.sendProcessUpdate()
         │
         ▼
5. CAMUNDA RETORNA (E2 queda en espera como UserTask)
         │
         ▼
6. ProcessStateService recupera estado desde BD
   → processRepository.getProcessState(processInstanceId)
   → Retorna ProcessStateDTO con E1=COMPLETED, E2=IN_PROGRESS
         │
         ▼
7. ProcessController retorna HTTP 201 con el JSON del estado
```

> **Punto clave**: Los pasos 4a-4d ocurren **sincronicamente** dentro de `startProcessInstanceByKey()`. Cuando esa llamada retorna, E1 ya esta completada y E2 ya tiene su taskId asignado.

### 6.4 Flujo de Ejecucion: POST /api/process/task/{taskId}/complete

```
1. HTTP POST /api/process/task/{taskId}/complete
   Body: { "decision": "approved", "comments": "OK" }
         │
         ▼
2. ProcessController.completeTask(taskId, request)
         │
         ▼
3. ProcessStateService.completeTask(taskId, request)
   → taskService.createTaskQuery().taskId(taskId) → Busca tarea en Camunda
   → Si no existe: throw ResourceNotFoundException → HTTP 404
   → Prepara variables: {approved=true, decision, comments}
   → taskService.complete(taskId, variables)
         │
         ▼
4. CAMUNDA EJECUTA SINCRONICAMENTE:
   → Gateway evalua ${approved == true}
   → Si siguiente es ServiceTask: ejecuta el delegate automaticamente
   → Si siguiente es UserTask: crea la tarea y ejecuta TaskAssignmentListener
         │
         ▼
5. ProcessStateService actualiza BD:
   → stageRepository.updateStage(stageN, "COMPLETED"/"REJECTED")
   → Si rechazado: processRepository.saveProcessState(REJECTED, endTime)
   → Recupera estado actualizado
   → webSocketService.sendProcessUpdate()
         │
         ▼
6. ProcessController retorna HTTP 200 con estado actualizado
```

### 6.5 Conexion BPMN ↔ Codigo Java

La conexion entre el archivo `.bpmn` y el codigo Java se hace mediante **nombres de beans Spring**:

| En el BPMN (XML)                                              | En Java                                     | Tipo              |
| ------------------------------------------------------------- | ------------------------------------------- | ----------------- |
| `camunda:delegateExpression="${validationDelegate}"`          | `@Component("validationDelegate")`          | JavaDelegate      |
| `camunda:delegateExpression="${technicalValidationDelegate}"` | `@Component("technicalValidationDelegate")` | JavaDelegate      |
| `camunda:delegateExpression="${finalRegistryDelegate}"`       | `@Component("finalRegistryDelegate")`       | JavaDelegate      |
| `camunda:delegateExpression="${processStartListener}"`        | `@Component("processStartListener")`        | ExecutionListener |
| `camunda:delegateExpression="${processEndListener}"`          | `@Component("processEndListener")`          | ExecutionListener |
| `camunda:delegateExpression="${taskAssignmentListener}"`      | `@Component("taskAssignmentListener")`      | TaskListener      |

> **Regla**: El valor dentro de `${}` en el BPMN debe coincidir **exactamente** con el valor del `@Component("...")` en Java. Si no coincide, Camunda lanza un error al desplegar o ejecutar.

### 6.6 Persistencia: Repositories + Stored Procedures

El proyecto NO usa JPA/Hibernate. Toda la persistencia se hace con `JdbcTemplate` + `SimpleJdbcCall` invocando Stored Procedures de MySQL:

```java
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
```

**Stored Procedures usados:**

| SP                       | Tabla                      | Descripcion                                   |
| ------------------------ | -------------------------- | --------------------------------------------- |
| `sp_process_save_state`  | process_state              | INSERT/UPDATE estado del proceso              |
| `sp_process_get_state`   | process_state + stage_info | SELECT estado completo con etapas             |
| `sp_process_list_active` | process_state + stage_info | SELECT procesos INITIATED/IN_PROGRESS         |
| `sp_stage_initialize`    | stage_info                 | INSERT 6 etapas como PENDING                  |
| `sp_stage_update`        | stage_info                 | UPDATE estado de una etapa                    |
| `sp_task_list_pending`   | stage_info                 | SELECT etapas IN_PROGRESS en posiciones 2,3,5 |

### 6.7 Notificaciones WebSocket

Cada vez que el estado del proceso cambia, se envia una notificacion via WebSocket:

```java
@Service
public class WebSocketNotificationService {
    private final SimpMessagingTemplate messagingTemplate;

    public void sendProcessUpdate(ProcessStateDTO state) {
        messagingTemplate.convertAndSend("/topic/process-updates", state);
    }
}
```

**Quien llama a `sendProcessUpdate()`:**

- `ProcessStartListener` → al crear el proceso
- `ValidationDelegate` → al completar/rechazar E1
- `TaskAssignmentListener` → al asignar una UserTask (E2, E3, E5)
- `TechnicalValidationDelegate` → al completar/rechazar E4
- `FinalRegistryDelegate` → al completar E6
- `ProcessEndListener` → al finalizar el proceso
- `ProcessStateService` → al iniciar proceso y completar tareas

El frontend Angular se suscribe a `/topic/process-updates` y actualiza el dashboard en tiempo real.

### 6.8 Dependencias Maven Clave (pom.xml)

```xml
<!-- Motor BPMN embebido + Webapps (Cockpit, Tasklist, Admin) -->
<dependency>
    <groupId>org.camunda.bpm.springboot</groupId>
    <artifactId>camunda-bpm-spring-boot-starter-webapp</artifactId>
    <version>7.20.0</version>
</dependency>

<!-- Spring Boot Web (REST + WebSocket) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>

<!-- WebSocket STOMP -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-websocket</artifactId>
</dependency>

<!-- MySQL (sin JPA - solo JdbcTemplate) -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-jdbc</artifactId>
</dependency>
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
    <scope>runtime</scope>
</dependency>

<!-- Swagger UI -->
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.3.0</version>
</dependency>
```

> **Nota**: Se usa `spring-boot-starter-jdbc` (no `spring-boot-starter-data-jpa`) para mantener el acceso a BD exclusivamente via Stored Procedures.

### 6.9 APIs de Camunda: Java (interna) vs REST (externa)

Camunda 7 ofrece **dos formas** de interactuar con el motor de procesos. Este proyecto usa ambas, pero de manera diferente:

```
┌──────────────────────────────────────────────────────────────┐
│                    Camunda Process Engine                     │
│                                                              │
│   API Java (interna)              REST API (externa)         │
│   ├── RuntimeService              /engine-rest/*             │
│   ├── TaskService                 (HTTP endpoints)           │
│   ├── HistoryService                                         │
│   └── RepositoryService                                      │
└──────────┬───────────────────────────────┬───────────────────┘
           │                               │
           ▼                               ▼
   Usada por nuestro               Expuesta por
   ProcessStateService             camunda-bpm-spring-
   (misma JVM, sin HTTP)           boot-starter-rest
                                   (cualquier cliente externo)
```

#### API Java (la que usa el proyecto)

Son clases Java que Camunda inyecta como beans de Spring. El proyecto las usa **directamente desde `ProcessStateService`** porque Camunda corre **embebido** en la misma JVM:

```java
@Service
public class ProcessStateService {
    private final RuntimeService runtimeService;   // API Java de Camunda
    private final TaskService taskService;          // API Java de Camunda

    // Iniciar proceso → usa RuntimeService
    public ProcessStateDTO startProcess(StartProcessRequestDTO request) {
        ProcessInstance instance = runtimeService.startProcessInstanceByKey(
            "approval-process", request.getBusinessKey(), variables);
        // ...
    }

    // Completar tarea → usa TaskService
    public ProcessStateDTO completeTask(String taskId, TaskCompleteRequestDTO request) {
        Task task = taskService.createTaskQuery().taskId(taskId).singleResult();
        taskService.complete(taskId, variables);
        // ...
    }
}
```

**Ventajas**: No hay overhead HTTP, acceso directo a objetos Java, transaccionalidad compartida.

#### REST API nativa de Camunda (`/engine-rest/`)

Habilitada por la dependencia `camunda-bpm-spring-boot-starter-rest` en el `pom.xml`. Camunda expone automaticamente endpoints HTTP bajo `/engine-rest/`:

| Endpoint                                          | Metodo | Descripcion                                 |
| ------------------------------------------------- | ------ | ------------------------------------------- |
| `/engine-rest/process-definition`                 | GET    | Listar definiciones de procesos desplegados |
| `/engine-rest/process-definition/key/{key}/start` | POST   | Iniciar un proceso directamente             |
| `/engine-rest/task`                               | GET    | Listar tareas pendientes                    |
| `/engine-rest/task/{id}/complete`                 | POST   | Completar una tarea                         |
| `/engine-rest/process-instance`                   | GET    | Listar instancias activas                   |
| `/engine-rest/process-instance/{id}`              | GET    | Detalle de una instancia                    |
| `/engine-rest/history/process-instance`           | GET    | Historial de procesos                       |
| `/engine-rest/history/activity-instance`          | GET    | Historial de actividades                    |
| `/engine-rest/deployment`                         | GET    | Listar deployments                          |

> **Importante**: Nuestro codigo **NO consume** esta REST API. Esta disponible para uso externo (herramientas, integraciones), pero `ProcessStateService` usa la API Java directamente por eficiencia.

#### Comparativa

| Aspecto               | API Java                               | REST API (`/engine-rest/`)              |
| --------------------- | -------------------------------------- | --------------------------------------- |
| **Protocolo**         | Llamada directa Java (in-process)      | HTTP/JSON                               |
| **Latencia**          | Minima (misma JVM)                     | Mayor (serializar/deserializar + red)   |
| **Usado por**         | `ProcessStateService`                  | Clientes externos (Postman, otras apps) |
| **Dependencia Maven** | Incluida en `starter-webapp`           | `camunda-bpm-spring-boot-starter-rest`  |
| **Transaccionalidad** | Comparte transaccion Spring            | Transaccion independiente por request   |
| **Logica de negocio** | Se puede agregar (BD, WebSocket, etc.) | Solo operaciones Camunda                |

#### Por que el proyecto usa la API Java y no la REST

Nuestro `POST /api/process/start` hace mucho mas que solo iniciar un proceso en Camunda:

```
Nuestra API (/api/process/start):
1. Prepara variables
2. runtimeService.startProcessInstanceByKey()    ← API Java
3. Listeners/Delegates actualizan BD propia       ← Logica nuestra
4. Recupera estado completo desde MySQL           ← Logica nuestra
5. Notifica via WebSocket                         ← Logica nuestra
6. Retorna JSON enriquecido con metricas          ← Logica nuestra

REST API de Camunda (/engine-rest/.../start):
1. Inicia el proceso
2. Retorna solo datos de Camunda (sin BD propia, sin WebSocket, sin metricas)
```

### 6.10 Webapps de Camunda

Ademas de las APIs, el starter `camunda-bpm-spring-boot-starter-webapp` incluye interfaces web de administracion:

| URL                                          | Aplicacion   | Descripcion                                                            |
| -------------------------------------------- | ------------ | ---------------------------------------------------------------------- |
| `http://localhost:8080/camunda/app/cockpit`  | **Cockpit**  | Monitor de procesos: ver instancias activas, historial, incidentes     |
| `http://localhost:8080/camunda/app/tasklist` | **Tasklist** | Lista de tareas pendientes para usuarios, completar tareas manualmente |
| `http://localhost:8080/camunda/app/admin`    | **Admin**    | Administracion de usuarios, grupos y autorizaciones                    |

**Credenciales**: `admin` / `admin` (configuradas en `application.yml`)

Estas webapps son utiles para:

- **Depurar** procesos (ver en que etapa esta una instancia)
- **Monitorear** incidentes y errores de ejecucion
- **Consultar historial** de procesos completados
- **Gestionar usuarios** y grupos (supervisors, managers)

> **Nota**: Las webapps de Camunda son herramientas de desarrollo/administracion. El frontend Angular (`BPMN-ANG20-CMNDA`) es la interfaz de usuario final del sistema.

---

## 7. Elementos Usados en el Proyecto

Este proyecto implementa un proceso de aprobacion de 6 etapas:

```
[Inicio] → [E1: Validacion Auto] → [E2: Revision Inicial] → [E3: Aprobacion Supervisor]
         → [E4: Validacion Tecnica] → [E5: Aprobacion Gerencia] → [E6: Registro Final] → [Fin]
```

### Tabla de etapas

| Etapa | Nombre                | Tipo BPMN   | Ejecucion                 | Asignacion                               |
| ----- | --------------------- | ----------- | ------------------------- | ---------------------------------------- |
| 1     | Validacion Automatica | ServiceTask | Automatica (JavaDelegate) | `validationDelegate`                     |
| 2     | Revision Inicial      | UserTask    | Manual (humano)           | `${initiator}` (quien inicio el proceso) |
| 3     | Aprobacion Supervisor | UserTask    | Manual (humano)           | Grupo: `supervisors`                     |
| 4     | Validacion Tecnica    | ServiceTask | Automatica (JavaDelegate) | `technicalValidationDelegate`            |
| 5     | Aprobacion Gerencia   | UserTask    | Manual (humano)           | Grupo: `managers`                        |
| 6     | Registro Final        | ServiceTask | Automatica (JavaDelegate) | `finalRegistryDelegate`                  |

### Gateways del proceso

Despues de cada etapa hay un **Exclusive Gateway** que evalua si el proceso continua o se rechaza:

| Gateway        | Evalua                | Variable                    | Condicion Aprobado                     | Condicion Rechazado                     |
| -------------- | --------------------- | --------------------------- | -------------------------------------- | --------------------------------------- |
| Gateway_Stage1 | Validacion Automatica | `validationResult`          | `${validationResult == true}`          | `${validationResult == false}`          |
| Gateway_Stage2 | Revision Inicial      | `approved`                  | `${approved == true}`                  | `${approved == false}`                  |
| Gateway_Stage3 | Aprobacion Supervisor | `approved`                  | `${approved == true}`                  | `${approved == false}`                  |
| Gateway_Stage4 | Validacion Tecnica    | `technicalValidationResult` | `${technicalValidationResult == true}` | `${technicalValidationResult == false}` |
| Gateway_Stage5 | Aprobacion Gerencia   | `approved`                  | `${approved == true}`                  | `${approved == false}`                  |

### End Events

| Evento            | Nombre             | Cuando                                   |
| ----------------- | ------------------ | ---------------------------------------- |
| EndEvent_Success  | Proceso Completado | Las 6 etapas se completaron exitosamente |
| EndEvent_Rejected | Proceso Rechazado  | Cualquier etapa rechazo la solicitud     |

---

## 8. Delegates (JavaDelegate)

Un **JavaDelegate** es una clase Java que Camunda ejecuta automaticamente cuando el flujo llega a un **ServiceTask**.

### Patron basico

```java
@Component("miDelegate")              // Nombre del bean Spring
public class MiDelegate implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {
        // 1. Obtener informacion del proceso
        String processInstanceId = execution.getProcessInstanceId();
        String businessKey = (String) execution.getVariable("businessKey");

        // 2. Ejecutar logica de negocio
        boolean resultado = validarDatos(businessKey);

        // 3. Establecer variables para el siguiente gateway/tarea
        execution.setVariable("validationResult", resultado);
    }
}
```

### Referencia en el BPMN

```xml
<bpmn:serviceTask id="Task_1" name="Validacion"
                  camunda:delegateExpression="${miDelegate}">
```

> **Importante**: El nombre en `delegateExpression` debe coincidir EXACTAMENTE con el nombre del `@Component`.

### Ejemplo real del proyecto: ValidationDelegate (Etapa 1)

```java
@Component("validationDelegate")
public class ValidationDelegate implements JavaDelegate {

    @Override
    public void execute(DelegateExecution execution) {
        String processInstanceId = execution.getProcessInstanceId();

        // Logica de validacion
        String businessKey = (String) execution.getVariable("businessKey");
        boolean validationResult = businessKey != null && !businessKey.trim().isEmpty();

        // Variable que el Gateway evaluara
        execution.setVariable("validationResult", validationResult);
    }
}
```

El gateway posterior evalua `${validationResult == true}` para decidir si el proceso continua o se rechaza.

---

## 9. Listeners

Los **Listeners** permiten ejecutar logica cuando ocurren eventos especificos en el proceso.

### 8.1 ExecutionListener (eventos de proceso)

Se ejecutan al iniciar/finalizar el proceso o al atravesar un flujo de secuencia.

```java
@Component("processStartListener")
public class ProcessStartListener implements ExecutionListener {

    @Override
    public void notify(DelegateExecution execution) throws Exception {
        String processInstanceId = execution.getProcessInstanceId();
        String businessKey = execution.getBusinessKey();

        // Logica al iniciar el proceso (ej: crear registros en BD)
    }
}
```

**Referencia en el BPMN** (a nivel de proceso):

```xml
<bpmn:process id="approval-process" ...>
  <bpmn:extensionElements>
    <camunda:executionListener event="start" delegateExpression="${processStartListener}" />
    <camunda:executionListener event="end" delegateExpression="${processEndListener}" />
  </bpmn:extensionElements>
</bpmn:process>
```

| Evento  | Cuando se ejecuta                            |
| ------- | -------------------------------------------- |
| `start` | Al iniciar el proceso                        |
| `end`   | Al finalizar el proceso (cualquier EndEvent) |

### 8.2 TaskListener (eventos de tareas)

Se ejecutan al crear, asignar o completar una UserTask.

```java
@Component("taskAssignmentListener")
public class TaskAssignmentListener implements TaskListener {

    @Override
    public void notify(DelegateTask delegateTask) {
        String taskId = delegateTask.getId();
        String taskDefinitionKey = delegateTask.getTaskDefinitionKey();
        String assignee = delegateTask.getAssignee();
        String processInstanceId = delegateTask.getProcessInstanceId();

        // Logica al crear/asignar la tarea
    }
}
```

**Referencia en el BPMN** (dentro de un UserTask):

```xml
<bpmn:userTask id="Stage2_InitialReview" name="Revision Inicial"
               camunda:assignee="${initiator}">
  <bpmn:extensionElements>
    <camunda:taskListener event="create" delegateExpression="${taskAssignmentListener}" />
  </bpmn:extensionElements>
</bpmn:userTask>
```

| Evento       | Cuando se ejecuta                              |
| ------------ | ---------------------------------------------- |
| `create`     | Al crear la tarea (el flujo llega al UserTask) |
| `assignment` | Al asignar un usuario a la tarea               |
| `complete`   | Al completar la tarea                          |
| `delete`     | Al eliminar la tarea                           |

---

## 10. Variables de Proceso

Las variables de proceso son datos que viajan a traves del flujo BPMN y pueden ser leidos/escritos por delegates, listeners y gateways.

### Establecer variables

```java
// Al iniciar el proceso
Map<String, Object> variables = new HashMap<>();
variables.put("businessKey", "SOL-2026-001");
variables.put("initiator", "admin");
runtimeService.startProcessInstanceByKey("approval-process", "SOL-2026-001", variables);

// Dentro de un Delegate
execution.setVariable("validationResult", true);

// Al completar una tarea
Map<String, Object> vars = new HashMap<>();
vars.put("approved", true);
taskService.complete(taskId, vars);
```

### Leer variables

```java
// Dentro de un Delegate o Listener
String businessKey = (String) execution.getVariable("businessKey");
Boolean approved = (Boolean) execution.getVariable("approved");
```

### Variables del proyecto

| Variable                    | Tipo    | Establecida en                   | Leida en                                       |
| --------------------------- | ------- | -------------------------------- | ---------------------------------------------- |
| `businessKey`               | String  | startProcess()                   | ValidationDelegate                             |
| `description`               | String  | startProcess()                   | -                                              |
| `additionalData`            | String  | startProcess()                   | -                                              |
| `initiator`                 | String  | startProcess() + BPMN            | UserTask E2 (assignee)                         |
| `validationResult`          | Boolean | ValidationDelegate (E1)          | Gateway_Stage1                                 |
| `approved`                  | Boolean | completeTask() (E2, E3, E5)      | Gateways 2, 3, 5 + TechnicalValidationDelegate |
| `technicalValidationResult` | Boolean | TechnicalValidationDelegate (E4) | Gateway_Stage4                                 |
| `decision`                  | String  | completeTask()                   | -                                              |
| `comments`                  | String  | completeTask()                   | -                                              |

### Flujo de variables

```
startProcess() → {businessKey, initiator}
    ↓
ValidationDelegate(E1) → {validationResult=true}
    ↓ Gateway evalua: validationResult == true
UserTask(E2) → se asigna al ${initiator}
    ↓
completeTask(E2) → {approved=true}
    ↓ Gateway evalua: approved == true
UserTask(E3) → se asigna a grupo supervisors
    ↓
completeTask(E3) → {approved=true}
    ↓ Gateway evalua: approved == true
TechnicalValidationDelegate(E4) → {technicalValidationResult=true}
    ↓ Gateway evalua: technicalValidationResult == true
UserTask(E5) → se asigna a grupo managers
    ↓
completeTask(E5) → {approved=true}
    ↓ Gateway evalua: approved == true
FinalRegistryDelegate(E6) → Proceso COMPLETADO
```

---

## 11. Gateways y Condiciones

### Exclusive Gateway (XOR)

El tipo mas usado. Solo **un camino** se toma basado en condiciones.

```xml
<!-- Gateway -->
<bpmn:exclusiveGateway id="Gateway_Stage1" name="Validacion OK?">
  <bpmn:incoming>Flow_Stage1_to_Gateway1</bpmn:incoming>
  <bpmn:outgoing>Flow_Gateway1_to_Stage2</bpmn:outgoing>       <!-- Camino SI -->
  <bpmn:outgoing>Flow_Gateway1_to_Rejected</bpmn:outgoing>     <!-- Camino NO -->
</bpmn:exclusiveGateway>

<!-- Flujo condicional: SI -->
<bpmn:sequenceFlow id="Flow_Gateway1_to_Stage2" name="Si"
                   sourceRef="Gateway_Stage1" targetRef="Stage2_InitialReview">
  <bpmn:conditionExpression xsi:type="bpmn:tFormalExpression">
    ${validationResult == true}
  </bpmn:conditionExpression>
</bpmn:sequenceFlow>

<!-- Flujo condicional: NO -->
<bpmn:sequenceFlow id="Flow_Gateway1_to_Rejected" name="No"
                   sourceRef="Gateway_Stage1" targetRef="EndEvent_Rejected">
  <bpmn:conditionExpression xsi:type="bpmn:tFormalExpression">
    ${validationResult == false}
  </bpmn:conditionExpression>
</bpmn:sequenceFlow>
```

### Sintaxis de expresiones

Las condiciones usan **UEL** (Unified Expression Language):

```
${variable == true}              // Comparacion booleana
${variable == false}             // Negacion
${variable == 'texto'}           // Comparacion de string
${variable > 100}                // Comparacion numerica
${variable != null}              // Null check
${variable1 && variable2}        // AND logico
${variable1 || variable2}        // OR logico
```

### Regla importante

En un Exclusive Gateway, **la primera condicion que se evalua como `true`** toma el flujo. Si ninguna condicion es `true`, Camunda lanza un error.

> **Tip**: Siempre defina todas las ramas posibles para evitar errores en runtime.

---

## 12. Ejemplo Completo: Proceso de Aprobacion

Este es un resumen de como se construyo el proceso de 6 etapas de este proyecto.

### Paso 1: Diseñar el diagrama

```
[Inicio] → [E1:ServiceTask] → (Gateway1) → [E2:UserTask] → (Gateway2)
    → [E3:UserTask] → (Gateway3) → [E4:ServiceTask] → (Gateway4)
    → [E5:UserTask] → (Gateway5) → [E6:ServiceTask] → [Fin Exitoso]

Cualquier gateway puede ir a → [Fin Rechazado]
```

### Paso 2: Definir el proceso XML

```xml
<bpmn:process id="approval-process" name="Proceso de Aprobacion" isExecutable="true"
              camunda:historyTimeToLive="180">

  <!-- Listeners de proceso -->
  <bpmn:extensionElements>
    <camunda:executionListener event="start" delegateExpression="${processStartListener}" />
    <camunda:executionListener event="end" delegateExpression="${processEndListener}" />
  </bpmn:extensionElements>

  <!-- Start Event con captura de initiator -->
  <bpmn:startEvent id="StartEvent_1" name="Inicio" camunda:initiator="initiator">
    <bpmn:outgoing>Flow_Start_to_Stage1</bpmn:outgoing>
  </bpmn:startEvent>
```

> El atributo `camunda:initiator="initiator"` almacena automaticamente el usuario que inicia el proceso en la variable `initiator`.

### Paso 3: Crear los ServiceTask con delegates

```xml
<bpmn:serviceTask id="Stage1_AutomaticValidation"
                  name="Etapa 1: Validacion Automatica"
                  camunda:delegateExpression="${validationDelegate}">
```

### Paso 4: Crear los UserTask con asignacion

```xml
<!-- Asignado a un usuario especifico -->
<bpmn:userTask id="Stage2_InitialReview"
               name="Etapa 2: Revision Inicial"
               camunda:assignee="${initiator}">
  <bpmn:extensionElements>
    <camunda:taskListener event="create" delegateExpression="${taskAssignmentListener}" />
  </bpmn:extensionElements>
</bpmn:userTask>

<!-- Asignado a un grupo de usuarios -->
<bpmn:userTask id="Stage3_SupervisorApproval"
               name="Etapa 3: Aprobacion Supervisor"
               camunda:candidateGroups="supervisors">
  <bpmn:extensionElements>
    <camunda:taskListener event="create" delegateExpression="${taskAssignmentListener}" />
  </bpmn:extensionElements>
</bpmn:userTask>
```

### Paso 5: Implementar los delegates en Java

```java
@Component("validationDelegate")
public class ValidationDelegate implements JavaDelegate {
    @Override
    public void execute(DelegateExecution execution) {
        // Logica de negocio
        execution.setVariable("validationResult", true);
    }
}
```

### Paso 6: Implementar listeners

```java
@Component("processStartListener")
public class ProcessStartListener implements ExecutionListener {
    @Override
    public void notify(DelegateExecution execution) throws Exception {
        // Crear registros iniciales en BD
    }
}
```

### Paso 7: Conectar con gateways

Cada gateway evalua variables establecidas por el delegate o la tarea completada.

### Paso 8: Auto-deploy

Colocar el archivo `.bpmn` en `src/main/resources/processes/` y Camunda lo desplegara automaticamente al iniciar Spring Boot.

---

## 13. Herramientas de Diseño

### Camunda Modeler (Recomendado)

- **Descarga**: https://camunda.com/download/modeler/
- Editor visual drag-and-drop para diagramas BPMN
- Panel de propiedades para configurar delegates, listeners, condiciones
- Exporta directamente a `.bpmn` listo para Camunda

### bpmn.io

- **URL**: https://demo.bpmn.io/
- Editor BPMN online gratuito
- Ideal para diagramas rapidos
- No incluye extensiones Camunda (se deben agregar manualmente al XML)

### Edicion manual XML

Para usuarios avanzados, el archivo `.bpmn` se puede editar directamente como XML en cualquier editor de texto o IDE.

---

## 14. Buenas Practicas

### Diseño del proceso

1. **IDs descriptivos**: Usar nombres significativos como `Stage2_InitialReview` en lugar de `Task_1`
2. **Nombres claros**: Cada elemento debe tener un atributo `name` legible
3. **Un EndEvent por resultado**: Un EndEvent para exito, otro para rechazo
4. **historyTimeToLive**: Siempre definir para evitar warnings de Camunda

### Delegates y Listeners

4. **Inyeccion por constructor**: Preferir constructor sobre `@Autowired` en campos
5. **Nombre de bean explicito**: `@Component("validationDelegate")` coincide con el BPMN
6. **Logging**: Registrar inicio y fin de cada delegate para trazabilidad
7. **Variables tipadas**: Usar `execution.setVariable()` con tipos consistentes

### Variables

8. **Nomenclatura consistente**: camelCase para nombres de variables
9. **Variables booleanas para gateways**: Los gateways evaluan condiciones boolean
10. **No sobrecargar variables**: Solo pasar lo necesario entre etapas

### Gestion de errores

11. **Cubrir todas las ramas**: Todo gateway debe tener caminos para todos los resultados posibles
12. **Validar variables antes de usar**: Verificar null antes de acceder a variables
13. **BoundaryEvents** (avanzado): Capturar errores/timeouts en tareas criticas

---

## 15. Referencia Rapida

### Namespaces XML requeridos

```xml
xmlns:bpmn="http://www.omg.org/spec/BPMN/20100524/MODEL"
xmlns:camunda="http://camunda.org/schema/1.0/bpmn"
xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
```

### Extensiones Camunda mas usadas

| Extension                              | Donde        | Para que                            |
| -------------------------------------- | ------------ | ----------------------------------- |
| `camunda:delegateExpression="${bean}"` | ServiceTask  | Ejecutar un JavaDelegate            |
| `camunda:assignee="${variable}"`       | UserTask     | Asignar a un usuario                |
| `camunda:candidateGroups="grupo"`      | UserTask     | Asignar a un grupo                  |
| `camunda:initiator="variable"`         | StartEvent   | Capturar quien inicio el proceso    |
| `camunda:executionListener`            | Process/Task | Ejecutar logica en eventos          |
| `camunda:taskListener`                 | UserTask     | Ejecutar logica en eventos de tarea |
| `camunda:historyTimeToLive`            | Process      | Retencion del historial             |

### APIs de Camunda en Spring Boot

```java
// Inyectar servicios de Camunda
@Autowired RuntimeService runtimeService;      // Gestionar procesos
@Autowired TaskService taskService;            // Gestionar tareas
@Autowired HistoryService historyService;      // Consultar historial
@Autowired RepositoryService repositoryService; // Gestionar deployments
```

### Archivos clave del proyecto

| Archivo                                                    | Descripcion                           |
| ---------------------------------------------------------- | ------------------------------------- |
| `src/main/resources/processes/approval-process.bpmn`       | Definicion del proceso BPMN           |
| `src/main/java/com/bpmn/delegate/`                         | JavaDelegates para ServiceTasks       |
| `src/main/java/com/bpmn/listener/`                         | Listeners de proceso y tareas         |
| `src/main/java/com/bpmn/service/ProcessStateService.java`  | Servicio que inicia/gestiona procesos |
| `src/main/java/com/bpmn/controller/ProcessController.java` | API REST                              |
| `src/main/resources/application.yml`                       | Configuracion de Camunda              |
