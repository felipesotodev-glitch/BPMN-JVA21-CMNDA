package com.bpmn.service;

import com.bpmn.exception.ResourceNotFoundException;
import com.bpmn.model.*;
import com.bpmn.repository.DashboardRepository;
import com.bpmn.repository.ProcessRepository;
import com.bpmn.repository.StageRepository;
import com.bpmn.repository.TaskRepository;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.TaskService;
import org.camunda.bpm.engine.runtime.ProcessInstance;
import org.camunda.bpm.engine.task.Task;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProcessStateService {

    private static final Logger log = LoggerFactory.getLogger(ProcessStateService.class);
    private static final String PROCESS_DEFINITION_KEY = "approval-process";

    private final RuntimeService runtimeService;
    private final TaskService taskService;
    private final ProcessRepository processRepository;
    private final StageRepository stageRepository;
    private final DashboardRepository dashboardRepository;
    private final TaskRepository taskRepository;
    private final WebSocketNotificationService webSocketService;

    public ProcessStateService(RuntimeService runtimeService,
            TaskService taskService,
            ProcessRepository processRepository,
            StageRepository stageRepository,
            DashboardRepository dashboardRepository,
            TaskRepository taskRepository,
            WebSocketNotificationService webSocketService) {
        this.runtimeService = runtimeService;
        this.taskService = taskService;
        this.processRepository = processRepository;
        this.stageRepository = stageRepository;
        this.dashboardRepository = dashboardRepository;
        this.taskRepository = taskRepository;
        this.webSocketService = webSocketService;
    }

    /**
     * Iniciar un nuevo proceso de aprobacion en Camunda.
     * La inicializacion de BD (process_state + 6 etapas) la realiza
     * ProcessStartListener.
     * Los delegates y listeners actualizan las etapas durante la ejecucion
     * sincrona.
     */
    public ProcessStateDTO startProcess(StartProcessRequestDTO request) {
        log.info("Iniciando proceso de aprobacion con businessKey: {}", request.getBusinessKey());

        // Variables iniciales del proceso
        Map<String, Object> variables = new HashMap<>();
        variables.put("businessKey", request.getBusinessKey());
        variables.put("description", request.getDescription());
        variables.put("additionalData", request.getAdditionalDataAsString());
        variables.put("initiator", "admin");

        // Iniciar instancia en Camunda.
        // Ejecucion sincrona: ProcessStartListener crea process_state e inicializa 6
        // etapas,
        // ValidationDelegate ejecuta E1 (COMPLETED), TaskAssignmentListener asigna E2
        // (IN_PROGRESS con taskId).
        ProcessInstance instance = runtimeService.startProcessInstanceByKey(
                PROCESS_DEFINITION_KEY,
                request.getBusinessKey(),
                variables);

        // Recuperar estado completo con etapas (ya actualizado por listeners/delegates)
        ProcessStateDTO fullState = processRepository.getProcessState(instance.getProcessInstanceId());

        // Notificar via WebSocket
        if (fullState != null) {
            webSocketService.sendProcessUpdate(fullState);
        }

        log.info("Proceso iniciado exitosamente: {}", instance.getProcessInstanceId());
        return fullState;
    }

    /**
     * Obtener estado completo de un proceso.
     */
    public ProcessStateDTO getProcessState(String processInstanceId) {
        return processRepository.getProcessState(processInstanceId);
    }

    /**
     * Listar todos los procesos activos.
     */
    public List<ProcessStateDTO> getActiveProcesses() {
        return processRepository.listActiveProcesses();
    }

    /**
     * Completar una tarea manual (UserTask) en Camunda.
     */
    public ProcessStateDTO completeTask(String taskId, TaskCompleteRequestDTO request) {
        log.info("Completando tarea: {} con decision: {}", taskId, request.getDecision());

        // Obtener tarea de Camunda
        Task task = taskService.createTaskQuery()
                .taskId(taskId)
                .singleResult();

        if (task == null) {
            throw new ResourceNotFoundException("Tarea", taskId);
        }

        String processInstanceId = task.getProcessInstanceId();
        boolean approved = "APPROVED".equalsIgnoreCase(request.getDecision());

        // Variables para el gateway
        Map<String, Object> variables = new HashMap<>();
        variables.put("approved", approved);
        variables.put("decision", request.getDecision());
        variables.put("comments", request.getComments());

        // Completar tarea en Camunda
        taskService.complete(taskId, variables);

        // Actualizar etapa en BD
        int stageNumber = getStageNumberForTask(task.getTaskDefinitionKey());
        String stageStatus = approved ? "COMPLETED" : "REJECTED";
        stageRepository.updateStage(processInstanceId, stageNumber,
                task.getName(), stageStatus, task.getAssignee(), taskId, request.getComments());

        // Si fue rechazado, actualizar proceso
        if (!approved) {
            ProcessStateDTO state = processRepository.getProcessState(processInstanceId);
            if (state != null) {
                state.setStatus(ProcessStatus.REJECTED);
                state.setEndTime(LocalDateTime.now());
                processRepository.saveProcessState(state);
            }
        }

        // Recuperar estado actualizado
        ProcessStateDTO updatedState = processRepository.getProcessState(processInstanceId);

        // Notificar via WebSocket
        if (updatedState != null) {
            webSocketService.sendProcessUpdate(updatedState);
        }

        log.info("Tarea {} completada. Proceso: {}", taskId, processInstanceId);
        return updatedState;
    }

    /**
     * Listar tareas pendientes desde BD.
     */
    public List<TaskInfoDTO> getPendingTasks() {
        return taskRepository.listPendingTasks();
    }

    /**
     * Obtener resumen del dashboard.
     */
    public DashboardSummaryDTO getDashboardSummary() {
        return dashboardRepository.getDashboardSummary();
    }

    /**
     * Mapear taskDefinitionKey de Camunda al numero de etapa.
     */
    private int getStageNumberForTask(String taskDefinitionKey) {
        return switch (taskDefinitionKey) {
            case "Stage2_InitialReview" -> 2;
            case "Stage3_SupervisorApproval" -> 3;
            case "Stage5_ManagerApproval" -> 5;
            default -> 0;
        };
    }
}
