# Bitacora - 2026-02-14 - Sesion 2 - GlobalExceptionHandler y Analisis de Log

## Resumen

Se analizo el log `1402260942.log` que presentaba 2 errores. Se implemento un `GlobalExceptionHandler` con manejo estandarizado de excepciones HTTP (404, 400, 409, 500) para reemplazar los `RuntimeException` que causaban respuestas 500 genericas.

## Cambios Realizados

- [x] Analisis del log: identificados 2 errores (FK constraint + tarea duplicada)
- [x] Creado `ResourceNotFoundException` para recursos no encontrados
- [x] Creado `ErrorResponse` DTO estandar para respuestas de error
- [x] Creado `GlobalExceptionHandler` con handlers para 5 tipos de excepcion
- [x] Actualizado `ProcessStateService` para usar `ResourceNotFoundException` en vez de `RuntimeException`
- [x] Actualizado `ProcessController` con `@ApiResponse(404)` en completeTask
- [x] Actualizado test de servicio para esperar `ResourceNotFoundException`
- [x] Agregado test de controlador para 404 en tarea no encontrada
- [x] 51 tests pasan (1 nuevo agregado)

## Decisiones Tecnicas

- **Analisis del log - Error 1 (FK constraint)**: El proceso `dde0f22a` fue iniciado antes de limpiar las tablas. Camunda aun lo tenia internamente pero `process_state` ya no existia en MySQL. Al completar la tarea y avanzar a E3, `TaskAssignmentListener` intento insertar en `stage_info` sin parent → FK violation. Causa: datos huerfanos, no bug de codigo. El `GlobalExceptionHandler` ahora retorna 409 Conflict en vez de 500.
- **Analisis del log - Error 2 (curl rejected)**: La tarea `e153232b` (E2) ya fue completada con "approved" a las 09:44:58. El curl del usuario intento rejectedla a las 09:45:35 → "Tarea no encontrada" porque Camunda ya la consumio. Ahora retorna 404 con mensaje descriptivo.
- **GlobalExceptionHandler**: Maneja 5 tipos: `ResourceNotFoundException` (404), `HttpMessageNotReadableException` (400), `DataIntegrityViolationException` (409), `ProcessEngineException` (500/409 segun causa raiz), `Exception` generica (500).
- **ErrorResponse estandar**: Estructura JSON con `status`, `error`, `message`, `path`, `timestamp`.

## Problemas Encontrados

- Ninguno nuevo. Ambos errores del log eran esperables dada la situacion (datos huerfanos y tarea ya completada).

## Pendientes / Siguiente Sesion

- Probar flujo de rechazo (decision=REJECTED) en cualquier etapa
- Probar dashboard endpoint `GET /api/process/dashboard`
- Iniciar frontend Angular y validar integracion WebSocket

## Archivos Afectados

| Archivo                                                                          | Accion     | Descripcion                                                                   |
| -------------------------------------------------------------------------------- | ---------- | ----------------------------------------------------------------------------- |
| BPMN-JVA21-CMNDA/src/main/java/com/bpmn/exception/ResourceNotFoundException.java | Creado     | Excepcion custom para recursos no encontrados                                 |
| BPMN-JVA21-CMNDA/src/main/java/com/bpmn/exception/ErrorResponse.java             | Creado     | DTO estandar para respuestas de error HTTP                                    |
| BPMN-JVA21-CMNDA/src/main/java/com/bpmn/exception/GlobalExceptionHandler.java    | Creado     | Manejador global con @RestControllerAdvice (5 handlers)                       |
| BPMN-JVA21-CMNDA/src/main/java/com/bpmn/service/ProcessStateService.java         | Modificado | RuntimeException → ResourceNotFoundException                                  |
| BPMN-JVA21-CMNDA/src/main/java/com/bpmn/controller/ProcessController.java        | Modificado | Agregado @ApiResponse(404) en completeTask                                    |
| BPMN-JVA21-CMNDA/src/test/java/com/bpmn/service/ProcessStateServiceTest.java     | Modificado | Test espera ResourceNotFoundException                                         |
| BPMN-JVA21-CMNDA/src/test/java/com/bpmn/controller/ProcessControllerTest.java    | Modificado | Agregado test 404 para tarea no encontrada, GlobalExceptionHandler en MockMvc |
