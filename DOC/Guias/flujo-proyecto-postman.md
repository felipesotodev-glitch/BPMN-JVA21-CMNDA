# Flujo del Proyecto BPMN - Guia de Uso con Postman

## Tabla de Contenidos

1. [Descripcion General del Flujo](#1-descripcion-general-del-flujo)
2. [Configuracion de Postman](#2-configuracion-de-postman)
3. [Endpoints Disponibles](#3-endpoints-disponibles)
4. [Flujo Completo Paso a Paso](#4-flujo-completo-paso-a-paso)
5. [Flujo con Rechazo](#5-flujo-con-rechazo)
6. [Variables Automaticas de Postman](#6-variables-automaticas-de-postman)
7. [Respuestas Esperadas por Etapa](#7-respuestas-esperadas-por-etapa)
8. [Errores Comunes](#8-errores-comunes)
9. [Endpoints de Consulta](#9-endpoints-de-consulta)
10. [Resumen Rapido](#10-resumen-rapido)

---

## 1. Descripcion General del Flujo

El sistema implementa un **proceso de aprobacion de 6 etapas** donde se alternan tareas automaticas (ejecutadas por el sistema) y tareas manuales (que requieren accion humana via API).

### Diagrama del flujo

```
[POST /start] → E1 (auto) → E2 (manual) → E3 (manual) → E4 (auto) → E5 (manual) → E6 (auto) → [COMPLETED]
                  ↓              ↓              ↓              ↓              ↓
              [REJECTED]     [REJECTED]     [REJECTED]     [REJECTED]     [REJECTED]
```

### Tipos de etapas

| Tipo                         | Etapas     | Comportamiento                                  | Accion requerida                      |
| ---------------------------- | ---------- | ----------------------------------------------- | ------------------------------------- |
| **ServiceTask** (automatica) | E1, E4, E6 | Se ejecutan instantaneamente al llegar el flujo | Ninguna - el sistema las ejecuta      |
| **UserTask** (manual)        | E2, E3, E5 | Quedan en espera hasta que alguien las complete | Llamar `POST /task/{taskId}/complete` |

### Detalle de cada etapa

| #   | Nombre                | Tipo        | Que hace                                   | Variable que evalua el gateway |
| --- | --------------------- | ----------- | ------------------------------------------ | ------------------------------ |
| E1  | Validacion Automatica | ServiceTask | Valida que el `businessKey` no este vacio  | `validationResult`             |
| E2  | Revision Inicial      | UserTask    | El iniciador revisa la solicitud           | `approved`                     |
| E3  | Aprobacion Supervisor | UserTask    | Un supervisor aprueba o rechaza            | `approved`                     |
| E4  | Validacion Tecnica    | ServiceTask | Valida criterios tecnicos automaticamente  | `technicalValidationResult`    |
| E5  | Aprobacion Gerencia   | UserTask    | Un gerente da aprobacion final             | `approved`                     |
| E6  | Registro Final        | ServiceTask | Registra la aprobacion y cierra el proceso | - (fin)                        |

---

## 2. Configuracion de Postman

### Importar la coleccion

1. Abrir Postman
2. Click en **Import**
3. Seleccionar el archivo: `DOC/Postman/BPMN-Approval-System.postman_collection.json`
4. La coleccion se importara con 4 carpetas y todas las variables preconfiguradas

### Variables de coleccion

La coleccion incluye 3 variables que se gestionan automaticamente:

| Variable            | Valor inicial           | Descripcion                                    |
| ------------------- | ----------------------- | ---------------------------------------------- |
| `baseUrl`           | `http://localhost:8080` | URL base del backend                           |
| `processInstanceId` | (vacio)                 | Se llena automaticamente al iniciar un proceso |
| `taskId`            | (vacio)                 | Se llena automaticamente al listar tareas      |

### Prerequisito

El backend debe estar corriendo en `http://localhost:8080`:

```bash
cd BPMN-JVA21-CMNDA
mvn spring-boot:run
```

O usar el script `start-backend.bat` en la raiz del proyecto backend.

---

## 3. Endpoints Disponibles

### Mapa de endpoints

| Metodo | Endpoint                              | Descripcion                | Cuando usar                             |
| ------ | ------------------------------------- | -------------------------- | --------------------------------------- |
| `POST` | `/api/process/start`                  | Inicia un nuevo proceso    | Para crear una nueva solicitud          |
| `GET`  | `/api/process/{processInstanceId}`    | Obtiene el estado completo | Para ver en que etapa esta              |
| `GET`  | `/api/process/active`                 | Lista procesos activos     | Para ver todas las solicitudes abiertas |
| `GET`  | `/api/process/tasks`                  | Lista tareas pendientes    | Para ver que tareas necesitan atencion  |
| `POST` | `/api/process/task/{taskId}/complete` | Completa una tarea manual  | Para aprobar o rechazar una etapa       |
| `GET`  | `/api/process/dashboard`              | Resumen del dashboard      | Para ver KPIs y estadisticas            |

---

## 4. Flujo Completo Paso a Paso

La carpeta **"4. Flujo Completo"** de la coleccion Postman contiene los 10 requests en orden para ejecutar un flujo completo de aprobacion.

### Paso 1: Iniciar el proceso

**Request:** `POST /api/process/start`

```json
{
  "businessKey": "SOL-2026-001",
  "description": "Solicitud de aprobacion de proyecto"
}
```

**Que sucede internamente:**

1. Camunda crea la instancia del proceso
2. `ProcessStartListener` crea el registro en BD e inicializa las 6 etapas como PENDING
3. **E1 (Validacion Automatica)** se ejecuta instantaneamente:
   - Valida que `businessKey` no este vacio → `validationResult = true`
   - Gateway evalua: si es `true`, avanza a E2
4. **E2 (Revision Inicial)** se crea como UserTask:
   - `TaskAssignmentListener` registra el taskId y assignee
   - El proceso queda **en espera** aqui

**Respuesta esperada (HTTP 201):**

```json
{
    "processInstanceId": "abc123...",
    "processDefinitionKey": "approval-process",
    "businessKey": "SOL-2026-001",
    "status": "IN_PROGRESS",
    "currentStage": 2,
    "startTime": "2026-02-14T10:00:00",
    "endTime": null,
    "stages": [
        {
            "stageNumber": 1,
            "stageName": "Validacion Automatica",
            "status": "COMPLETED",
            "assignee": null,
            "taskId": null,
            "comments": "Validacion exitosa"
        },
        {
            "stageNumber": 2,
            "stageName": "Revision Inicial",
            "status": "IN_PROGRESS",
            "assignee": "admin",
            "taskId": "task123...",     ← Este es el taskId que necesitas
            "comments": null
        },
        { "stageNumber": 3, "status": "PENDING" },
        { "stageNumber": 4, "status": "PENDING" },
        { "stageNumber": 5, "status": "PENDING" },
        { "stageNumber": 6, "status": "PENDING" }
    ],
    "metrics": {
        "completedStages": 1,
        "pendingStages": 5,
        "completionPercentage": 16.67
    }
}
```

> **Nota:** Postman guarda automaticamente `processInstanceId` y `stages[1].taskId` en las variables de coleccion.

---

### Paso 2: Verificar estado (opcional)

**Request:** `GET /api/process/{{processInstanceId}}`

Confirma que E1 esta COMPLETED y E2 esta IN_PROGRESS.

---

### Paso 3: Listar tareas pendientes

**Request:** `GET /api/process/tasks`

**Respuesta esperada:**

```json
[
  {
    "taskId": "task123...",
    "taskName": "Etapa 2: Revision Inicial",
    "processInstanceId": "abc123...",
    "businessKey": "SOL-2026-001",
    "stageNumber": 2,
    "assignee": "admin",
    "createTime": "2026-02-14T10:00:00"
  }
]
```

> **Nota:** Postman guarda automaticamente el `taskId` del primer resultado.

---

### Paso 4: Aprobar E2 (Revision Inicial)

**Request:** `POST /api/process/task/{{taskId}}/complete`

```json
{
  "decision": "approved",
  "comments": "Revision inicial OK"
}
```

**Que sucede internamente:**

1. Camunda completa la tarea E2
2. Se establece la variable `approved = true`
3. El gateway evalua `${approved == true}` → avanza a E3
4. **E3 (Aprobacion Supervisor)** se crea como UserTask
5. `TaskAssignmentListener` registra el nuevo taskId

**Respuesta:** El proceso ahora esta en `currentStage: 3`

---

### Paso 5: Listar tareas (obtener taskId de E3)

**Request:** `GET /api/process/tasks`

Ahora muestra la tarea de E3. Postman guarda automaticamente el nuevo `taskId`.

---

### Paso 6: Aprobar E3 (Aprobacion Supervisor)

**Request:** `POST /api/process/task/{{taskId}}/complete`

```json
{
  "decision": "approved",
  "comments": "Supervisor aprueba"
}
```

**Que sucede internamente:**

1. Camunda completa E3 con `approved = true`
2. Gateway evalua → avanza a E4
3. **E4 (Validacion Tecnica)** se ejecuta instantaneamente:
   - Verifica que `approved` sea `true` → `technicalValidationResult = true`
   - Gateway evalua → avanza a E5
4. **E5 (Aprobacion Gerencia)** se crea como UserTask

**Respuesta:** El proceso salta de E3 a `currentStage: 5` (E4 se ejecuto automaticamente)

---

### Paso 7: Verificar estado (opcional)

**Request:** `GET /api/process/{{processInstanceId}}`

Confirma: E1=COMPLETED, E2=COMPLETED, E3=COMPLETED, E4=COMPLETED, E5=IN_PROGRESS, E6=PENDING.

---

### Paso 8: Listar tareas (obtener taskId de E5)

**Request:** `GET /api/process/tasks`

Muestra la tarea de E5. Postman guarda el `taskId`.

---

### Paso 9: Aprobar E5 (Aprobacion Gerencia)

**Request:** `POST /api/process/task/{{taskId}}/complete`

```json
{
  "decision": "approved",
  "comments": "Gerencia aprueba"
}
```

**Que sucede internamente:**

1. Camunda completa E5 con `approved = true`
2. Gateway evalua → avanza a E6
3. **E6 (Registro Final)** se ejecuta instantaneamente:
   - Registra la aprobacion
   - Marca el proceso como COMPLETED
4. `ProcessEndListener` establece el `endTime`

---

### Paso 10: Verificar estado final

**Request:** `GET /api/process/{{processInstanceId}}`

**Respuesta esperada:**

```json
{
  "processInstanceId": "abc123...",
  "status": "COMPLETED",
  "currentStage": 6,
  "endTime": "2026-02-14T10:05:00",
  "stages": [
    {
      "stageNumber": 1,
      "status": "COMPLETED",
      "comments": "Validacion exitosa"
    },
    {
      "stageNumber": 2,
      "status": "COMPLETED",
      "comments": "Revision inicial OK"
    },
    {
      "stageNumber": 3,
      "status": "COMPLETED",
      "comments": "Supervisor aprueba"
    },
    {
      "stageNumber": 4,
      "status": "COMPLETED",
      "comments": "Validacion tecnica exitosa"
    },
    { "stageNumber": 5, "status": "COMPLETED", "comments": "Gerencia aprueba" },
    {
      "stageNumber": 6,
      "status": "COMPLETED",
      "comments": "Proceso completado exitosamente. Registro generado."
    }
  ],
  "metrics": {
    "completedStages": 6,
    "pendingStages": 0,
    "completionPercentage": 100.0
  }
}
```

### Resumen del flujo en Postman

| # Postman | Request                  | Accion           | Resultado                      |
| --------- | ------------------------ | ---------------- | ------------------------------ |
| 4.1       | POST /start              | Iniciar proceso  | E1 auto-completa, E2 en espera |
| 4.2       | GET /{id}                | Ver estado       | Confirmar E2 activa            |
| 4.3       | GET /tasks               | Listar tareas    | Obtener taskId de E2           |
| 4.4       | POST /task/{id}/complete | Aprobar E2       | E3 en espera                   |
| 4.5       | GET /tasks               | Listar tareas    | Obtener taskId de E3           |
| 4.6       | POST /task/{id}/complete | Aprobar E3       | E4 auto, E5 en espera          |
| 4.7       | GET /{id}                | Ver estado       | Confirmar E5 activa            |
| 4.8       | GET /tasks               | Listar tareas    | Obtener taskId de E5           |
| 4.9       | POST /task/{id}/complete | Aprobar E5       | E6 auto, COMPLETED             |
| 4.10      | GET /{id}                | Ver estado final | 100% completado                |

---

## 5. Flujo con Rechazo

En cualquier UserTask (E2, E3 o E5), si la decision es `"rejected"`, el proceso termina inmediatamente.

### Ejemplo: Rechazar en E3

**Request:** `POST /api/process/task/{{taskId}}/complete`

```json
{
  "decision": "rejected",
  "comments": "Rechazado - documentacion incompleta"
}
```

**Que sucede:**

1. E3 se marca como REJECTED
2. `approved = false` → El gateway evalua `${approved == false}` → va a EndEvent_Rejected
3. El proceso se marca como REJECTED
4. Las etapas 4, 5, 6 quedan como PENDING (nunca se ejecutaron)

**Respuesta:**

```json
{
  "status": "REJECTED",
  "currentStage": 3,
  "endTime": "2026-02-14T10:03:00",
  "stages": [
    { "stageNumber": 1, "status": "COMPLETED" },
    { "stageNumber": 2, "status": "COMPLETED" },
    {
      "stageNumber": 3,
      "status": "REJECTED",
      "comments": "Rechazado - documentacion incompleta"
    },
    { "stageNumber": 4, "status": "PENDING" },
    { "stageNumber": 5, "status": "PENDING" },
    { "stageNumber": 6, "status": "PENDING" }
  ]
}
```

### Puntos donde se puede rechazar

| Etapa | Variable evaluada           | Condicion de rechazo                       |
| ----- | --------------------------- | ------------------------------------------ |
| E1    | `validationResult`          | `businessKey` vacio o nulo (automatico)    |
| E2    | `approved`                  | `decision = "rejected"` (manual)           |
| E3    | `approved`                  | `decision = "rejected"` (manual)           |
| E4    | `technicalValidationResult` | `approved` previo era `false` (automatico) |
| E5    | `approved`                  | `decision = "rejected"` (manual)           |

---

## 6. Variables Automaticas de Postman

La coleccion incluye scripts de test que extraen y guardan variables automaticamente.

### Al iniciar proceso (POST /start)

```javascript
// Extrae processInstanceId
pm.collectionVariables.set("processInstanceId", json.processInstanceId);

// Extrae taskId de la Etapa 2 (ya esta activa)
if (json.stages && json.stages.length > 1 && json.stages[1].taskId) {
  pm.collectionVariables.set("taskId", json.stages[1].taskId);
}
```

### Al listar tareas (GET /tasks)

```javascript
// Guarda el taskId de la primera tarea pendiente
if (json.length > 0) {
  pm.collectionVariables.set("taskId", json[0].taskId);
}
```

### Flujo recomendado

Por la gestion automatica de variables:

1. **POST /start** → guarda `processInstanceId` y `taskId` de E2
2. **POST /task/{taskId}/complete** → usa `taskId` automatico
3. **GET /tasks** → actualiza `taskId` con la siguiente tarea pendiente
4. Repetir pasos 2-3 hasta completar

---

## 7. Respuestas Esperadas por Etapa

### Despues de POST /start

| Campo                  | Valor                        |
| ---------------------- | ---------------------------- |
| `status`               | `IN_PROGRESS`                |
| `currentStage`         | `2`                          |
| E1                     | `COMPLETED`                  |
| E2                     | `IN_PROGRESS` (con `taskId`) |
| E3-E6                  | `PENDING`                    |
| `completionPercentage` | ~16.67%                      |

### Despues de aprobar E2

| Campo                  | Valor                              |
| ---------------------- | ---------------------------------- |
| `currentStage`         | `3`                                |
| E1-E2                  | `COMPLETED`                        |
| E3                     | `IN_PROGRESS` (con nuevo `taskId`) |
| E4-E6                  | `PENDING`                          |
| `completionPercentage` | ~33.33%                            |

### Despues de aprobar E3

| Campo                  | Valor                              |
| ---------------------- | ---------------------------------- |
| `currentStage`         | `5`                                |
| E1-E4                  | `COMPLETED` (E4 auto-ejecutada)    |
| E5                     | `IN_PROGRESS` (con nuevo `taskId`) |
| E6                     | `PENDING`                          |
| `completionPercentage` | ~66.67%                            |

### Despues de aprobar E5

| Campo                  | Valor                           |
| ---------------------- | ------------------------------- |
| `status`               | `COMPLETED`                     |
| `currentStage`         | `6`                             |
| E1-E6                  | `COMPLETED` (E6 auto-ejecutada) |
| `completionPercentage` | `100.0`                         |
| `endTime`              | Fecha/hora de finalizacion      |

---

## 8. Errores Comunes

### Error 404: Tarea no encontrada

```json
{
  "status": 404,
  "error": "Not Found",
  "message": "Tarea con ID 'abc123' no encontrada"
}
```

**Causa:** El `taskId` ya fue utilizado (la tarea ya se completo) o no existe.

**Solucion:** Llamar `GET /api/process/tasks` para obtener el taskId actual.

### Error 409: Conflicto de integridad

```json
{
  "status": 409,
  "error": "Conflict",
  "message": "Error de integridad de datos..."
}
```

**Causa:** Datos huerfanos en BD (proceso eliminado manualmente de Camunda pero no de la BD).

**Solucion:** Limpiar registros huerfanos de las tablas `process_state` y `stage_info`.

### Error 500: Error interno

**Causa posible:** El backend no tiene conexion a MySQL o Camunda tiene un error interno.

**Solucion:** Verificar que MySQL este corriendo y que el backend inicio correctamente.

### La lista de tareas vuelve vacia

**Causa:** El proceso ya se completo o fue rechazado (no hay UserTasks activas).

**Solucion:** Verificar el estado del proceso con `GET /api/process/{processInstanceId}`. Si `status` es `COMPLETED` o `REJECTED`, no hay tareas pendientes.

### La variable taskId no se actualiza en Postman

**Causa:** Los scripts de test solo se ejecutan cuando la respuesta es exitosa (HTTP 200).

**Solucion:** Verificar que el backend esta respondiendo correctamente. Ejecutar los requests en el orden indicado.

---

## 9. Endpoints de Consulta

### Dashboard

**Request:** `GET /api/process/dashboard`

**Respuesta:**

```json
{
  "activeProcesses": 2,
  "completedProcesses": 5,
  "rejectedProcesses": 1,
  "pendingTasks": 3,
  "stageDistribution": [
    { "stageNumber": 2, "count": 1 },
    { "stageNumber": 5, "count": 1 }
  ],
  "recentProcesses": [
    {
      "processInstanceId": "abc123...",
      "businessKey": "SOL-2026-001",
      "status": "IN_PROGRESS",
      "currentStage": 2,
      "startTime": "2026-02-14T10:00:00"
    }
  ]
}
```

### Procesos activos

**Request:** `GET /api/process/active`

Devuelve un array de todos los procesos con estado `INITIATED` o `IN_PROGRESS`, cada uno con sus 6 etapas y metricas.

### Estado de un proceso especifico

**Request:** `GET /api/process/{processInstanceId}`

Devuelve el estado completo del proceso incluyendo:

- Informacion general (status, currentStage, startTime, endTime)
- Las 6 etapas con su estado individual
- Metricas (completedStages, pendingStages, completionPercentage, bottleneckStage)

---

## 10. Resumen Rapido

### Estructura de la coleccion Postman

| Carpeta               | Requests                              | Proposito                      |
| --------------------- | ------------------------------------- | ------------------------------ |
| **1. Proceso**        | 1.1 Iniciar, 1.2 Estado, 1.3 Activos  | Gestion basica de procesos     |
| **2. Tareas**         | 2.1 Listar, 2.2 Aprobar, 2.3 Rechazar | Gestion de tareas individuales |
| **3. Dashboard**      | 3.1 Resumen                           | Consulta de KPIs               |
| **4. Flujo Completo** | 4.1 a 4.10                            | Simulacion completa en orden   |

### Comandos clave

```
# Iniciar proceso
POST /api/process/start
Body: { "businessKey": "SOL-001", "description": "Mi solicitud" }

# Ver que tareas hay pendientes
GET /api/process/tasks

# Aprobar una tarea
POST /api/process/task/{taskId}/complete
Body: { "decision": "approved", "comments": "OK" }

# Rechazar una tarea
POST /api/process/task/{taskId}/complete
Body: { "decision": "rejected", "comments": "Motivo del rechazo" }

# Ver estado del proceso
GET /api/process/{processInstanceId}
```

### Ciclo basico en Postman

```
1. POST /start          → Inicia proceso, E1 auto, E2 creada
2. GET /tasks           → Obtiene taskId de E2
3. POST /task/{id}      → Aprueba E2, E3 creada
4. GET /tasks           → Obtiene taskId de E3
5. POST /task/{id}      → Aprueba E3, E4 auto, E5 creada
6. GET /tasks           → Obtiene taskId de E5
7. POST /task/{id}      → Aprueba E5, E6 auto → COMPLETED
8. GET /{processId}     → Verifica 100% completado
```

### Documentacion adicional

| Recurso          | URL                                                      |
| ---------------- | -------------------------------------------------------- |
| Swagger UI       | http://localhost:8080/swagger-ui.html                    |
| API Docs (JSON)  | http://localhost:8080/api-docs                           |
| Camunda Cockpit  | http://localhost:8080/camunda/app/cockpit (admin/admin)  |
| Camunda Tasklist | http://localhost:8080/camunda/app/tasklist (admin/admin) |
