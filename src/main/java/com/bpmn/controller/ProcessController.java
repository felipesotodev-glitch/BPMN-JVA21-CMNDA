package com.bpmn.controller;

import com.bpmn.model.*;
import com.bpmn.service.ProcessStateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/process")
@CrossOrigin(origins = "http://localhost:4200")
@Tag(name = "Procesos BPMN", description = "API para gestion del proceso de aprobacion de 6 etapas")
public class ProcessController {

    private static final Logger log = LoggerFactory.getLogger(ProcessController.class);

    private final ProcessStateService processStateService;

    public ProcessController(ProcessStateService processStateService) {
        this.processStateService = processStateService;
    }

    @Operation(summary = "Iniciar proceso", description = "Inicia un nuevo proceso de aprobacion BPMN de 6 etapas")
    @ApiResponse(responseCode = "201", description = "Proceso iniciado exitosamente")
    @PostMapping("/start")
    public ResponseEntity<ProcessStateDTO> startProcess(@RequestBody StartProcessRequestDTO request) {
        log.info("POST /api/process/start - businessKey: {}", request.getBusinessKey());
        ProcessStateDTO state = processStateService.startProcess(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(state);
    }

    @Operation(summary = "Obtener estado", description = "Obtiene el estado completo de un proceso incluyendo etapas y metricas")
    @ApiResponse(responseCode = "200", description = "Estado del proceso")
    @ApiResponse(responseCode = "404", description = "Proceso no encontrado")
    @GetMapping("/{processInstanceId}")
    public ResponseEntity<ProcessStateDTO> getProcessState(
            @Parameter(description = "ID de la instancia del proceso") @PathVariable String processInstanceId) {
        log.info("GET /api/process/{}", processInstanceId);
        ProcessStateDTO state = processStateService.getProcessState(processInstanceId);
        if (state == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(state);
    }

    @Operation(summary = "Listar activos", description = "Lista todos los procesos activos (INITIATED o IN_PROGRESS)")
    @GetMapping("/active")
    public ResponseEntity<List<ProcessStateDTO>> getActiveProcesses() {
        log.info("GET /api/process/active");
        List<ProcessStateDTO> processes = processStateService.getActiveProcesses();
        return ResponseEntity.ok(processes);
    }

    @Operation(summary = "Completar tarea", description = "Completa una tarea manual (UserTask) con decision aprobar/rechazar")
    @ApiResponse(responseCode = "200", description = "Tarea completada, proceso actualizado")
    @ApiResponse(responseCode = "404", description = "Tarea no encontrada (ya fue completada o no existe)")
    @PostMapping("/task/{taskId}/complete")
    public ResponseEntity<ProcessStateDTO> completeTask(
            @Parameter(description = "ID de la tarea a completar") @PathVariable String taskId,
            @RequestBody TaskCompleteRequestDTO request) {
        log.info("POST /api/process/task/{}/complete - decision: {}", taskId, request.getDecision());
        ProcessStateDTO state = processStateService.completeTask(taskId, request);
        return ResponseEntity.ok(state);
    }

    @Operation(summary = "Listar tareas pendientes", description = "Lista todas las tareas pendientes (UserTasks) de todos los procesos")
    @GetMapping("/tasks")
    public ResponseEntity<List<TaskInfoDTO>> getPendingTasks() {
        log.info("GET /api/process/tasks");
        List<TaskInfoDTO> tasks = processStateService.getPendingTasks();
        return ResponseEntity.ok(tasks);
    }

    @Operation(summary = "Dashboard", description = "Obtiene resumen del dashboard con KPIs, distribucion por etapa y procesos recientes")
    @GetMapping("/dashboard")
    public ResponseEntity<DashboardSummaryDTO> getDashboardSummary() {
        log.info("GET /api/process/dashboard");
        DashboardSummaryDTO summary = processStateService.getDashboardSummary();
        return ResponseEntity.ok(summary);
    }
}
