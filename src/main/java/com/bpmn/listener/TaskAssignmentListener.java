package com.bpmn.listener;

import com.bpmn.model.ProcessStateDTO;
import com.bpmn.repository.ProcessRepository;
import com.bpmn.repository.StageRepository;
import com.bpmn.service.WebSocketNotificationService;
import org.camunda.bpm.engine.delegate.DelegateTask;
import org.camunda.bpm.engine.delegate.TaskListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Listener que se ejecuta al crear/asignar una tarea de usuario (UserTask).
 * Actualiza la etapa correspondiente con el taskId y assignee.
 */
@Component("taskAssignmentListener")
public class TaskAssignmentListener implements TaskListener {

    private static final Logger log = LoggerFactory.getLogger(TaskAssignmentListener.class);

    private final StageRepository stageRepository;
    private final ProcessRepository processRepository;
    private final WebSocketNotificationService webSocketNotificationService;

    public TaskAssignmentListener(StageRepository stageRepository,
            ProcessRepository processRepository,
            WebSocketNotificationService webSocketNotificationService) {
        this.stageRepository = stageRepository;
        this.processRepository = processRepository;
        this.webSocketNotificationService = webSocketNotificationService;
    }

    @Override
    public void notify(DelegateTask delegateTask) {
        String processInstanceId = delegateTask.getProcessInstanceId();
        String taskId = delegateTask.getId();
        String taskDefinitionKey = delegateTask.getTaskDefinitionKey();
        String assignee = delegateTask.getAssignee();

        log.info("Tarea asignada - taskId: {}, taskDefinitionKey: {}, assignee: {}, processInstanceId: {}",
                taskId, taskDefinitionKey, assignee, processInstanceId);

        // Mapear taskDefinitionKey a numero de etapa
        int stageNumber = mapTaskDefinitionKeyToStage(taskDefinitionKey);

        if (stageNumber > 0) {
            // Actualizar etapa: marcar como IN_PROGRESS con taskId y assignee
            String stageName = mapStageNumberToName(stageNumber);
            stageRepository.updateStage(
                    processInstanceId,
                    stageNumber,
                    stageName,
                    "IN_PROGRESS",
                    assignee,
                    taskId,
                    null);

            // Actualizar la etapa actual del proceso
            ProcessStateDTO processState = processRepository.getProcessState(processInstanceId);
            if (processState != null) {
                processState.setCurrentStage(stageNumber);
                processRepository.saveProcessState(processState);

                // Recargar y notificar
                ProcessStateDTO fullState = processRepository.getProcessState(processInstanceId);
                if (fullState != null) {
                    webSocketNotificationService.sendProcessUpdate(fullState);
                }
            }

            log.info("Etapa {} actualizada para proceso {}", stageNumber, processInstanceId);
        } else {
            log.warn("No se pudo mapear taskDefinitionKey '{}' a una etapa valida", taskDefinitionKey);
        }
    }

    /**
     * Mapea el taskDefinitionKey del BPMN a su numero de etapa.
     * Solo aplica para UserTasks (etapas 2, 3 y 5).
     */
    private int mapTaskDefinitionKeyToStage(String taskDefinitionKey) {
        if (taskDefinitionKey == null)
            return 0;

        return switch (taskDefinitionKey) {
            case "Stage2_InitialReview" -> 2;
            case "Stage3_SupervisorApproval" -> 3;
            case "Stage5_ManagerApproval" -> 5;
            default -> 0;
        };
    }

    private String mapStageNumberToName(int stageNumber) {
        return switch (stageNumber) {
            case 2 -> "Revision Inicial";
            case 3 -> "Aprobacion Supervisor";
            case 5 -> "Aprobacion Gerencia";
            default -> "Desconocida";
        };
    }
}
