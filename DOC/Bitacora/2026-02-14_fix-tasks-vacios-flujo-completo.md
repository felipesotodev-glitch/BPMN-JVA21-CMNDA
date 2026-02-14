# Bitacora - 2026-02-14 - Fix Tasks Vacios y Validacion Flujo Completo

## Resumen

Se identifico y corrigio el bug critico que causaba que `GET /api/process/tasks` retornara un array vacio (`[]`). Se valido el flujo completo de 6 etapas end-to-end exitosamente.

## Cambios Realizados

- [x] Diagnosticado root cause: duplicacion de inicializacion en `startProcess()`
- [x] Corregido `ProcessStateService.startProcess()` para delegar inicializacion a `ProcessStartListener`
- [x] Actualizados 2 unit tests afectados por el cambio
- [x] Validacion end-to-end: flujo completo Start -> E1 -> E2 -> E3 -> E4 -> E5 -> E6 -> COMPLETED

## Decisiones Tecnicas

- **Root cause**: Al invocar `runtimeService.startProcessInstanceByKey()`, Camunda ejecuta sincronamente: `ProcessStartListener` (crea `process_state` + inicializa 6 etapas PENDING) -> `ValidationDelegate` (E1 COMPLETED) -> `TaskAssignmentListener` (E2 IN_PROGRESS con taskId). Todo esto ocurre ANTES de que `startProcessInstanceByKey()` retorne. Sin embargo, despues del retorno, `startProcess()` duplicaba la creacion de `process_state` con status INITIATED y reinicializaba las 6 etapas como PENDING, sobreescribiendo el estado correcto que los listeners/delegates ya habian establecido.
- **Solucion**: Se elimino la duplicacion en `startProcess()`. Ahora solo inicia Camunda, lee el estado resultante de BD y envia notificacion WebSocket. La inicializacion de BD queda enteramente a cargo de `ProcessStartListener`.
- **Tests actualizados**: `savesStateInDatabase` y `initializesStages` se reemplazaron por `delegatesDbInitToListener` (verifica que NO se llama `saveProcessState` ni `initializeStages` desde el servicio) y `retrievesStateFromDbAfterStart` (verifica que se recupera estado con `getProcessState`).

## Problemas Encontrados

- **Bug critico (RESUELTO)**: `GET /api/process/tasks` retornaba `[]` porque `sp_task_list_pending` busca etapas con `status = 'IN_PROGRESS' AND stage_number IN (2, 3, 5)`, pero `initializeStages()` sobreescribia el status a PENDING despues de que `TaskAssignmentListener` lo habia puesto correctamente en IN_PROGRESS.
- **500 en test de E3 (falso positivo)**: Durante las pruebas manuales, se envio dos veces el mismo taskId de E3 por un problema de terminal. El primer envio fue exitoso pero su output se perdio. El segundo intento causo "Tarea no encontrada" (esperado).

## Pendientes / Siguiente Sesion

- Probar flujo de rechazo (decision=REJECTED) en cualquier etapa
- Probar dashboard endpoint `GET /api/process/dashboard`
- Iniciar frontend Angular y validar integracion WebSocket
- Considerar agregar manejo global de excepciones (GlobalExceptionHandler) para retornar 404 en vez de 500 cuando una tarea no existe

## Archivos Afectados

| Archivo                                                                      | Accion     | Descripcion                                                                                                                |
| ---------------------------------------------------------------------------- | ---------- | -------------------------------------------------------------------------------------------------------------------------- |
| BPMN-JVA21-CMNDA/src/main/java/com/bpmn/service/ProcessStateService.java     | Modificado | Eliminada duplicacion de saveProcessState + initializeStages en startProcess(). Ahora delega a ProcessStartListener        |
| BPMN-JVA21-CMNDA/src/test/java/com/bpmn/service/ProcessStateServiceTest.java | Modificado | Reemplazados tests savesStateInDatabase e initializesStages por delegatesDbInitToListener y retrievesStateFromDbAfterStart |
