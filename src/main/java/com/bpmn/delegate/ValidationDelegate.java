package com.bpmn.delegate;

import com.bpmn.model.ProcessStatus;
import com.bpmn.repository.ProcessRepository;
import com.bpmn.repository.StageRepository;
import com.bpmn.model.ProcessStateDTO;
import com.bpmn.service.WebSocketNotificationService;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Etapa 1 - Validacion Automatica (ServiceTask).
 * Valida datos iniciales del formulario.
 */
@Component("validationDelegate")
public class ValidationDelegate implements JavaDelegate {

    private static final Logger log = LoggerFactory.getLogger(ValidationDelegate.class);

    private final StageRepository stageRepository;
    private final ProcessRepository processRepository;
    private final WebSocketNotificationService webSocketService;

    public ValidationDelegate(StageRepository stageRepository,
            ProcessRepository processRepository,
            WebSocketNotificationService webSocketService) {
        this.stageRepository = stageRepository;
        this.processRepository = processRepository;
        this.webSocketService = webSocketService;
    }

    @Override
    public void execute(DelegateExecution execution) {
        String processInstanceId = execution.getProcessInstanceId();
        log.info("Etapa 1 - Validacion Automatica: proceso {}", processInstanceId);

        // Marcar etapa 1 como en progreso
        stageRepository.updateStage(processInstanceId, 1,
                "Validacion Automatica", "IN_PROGRESS", null, null, null);

        // Actualizar estado del proceso a IN_PROGRESS
        ProcessStateDTO state = processRepository.getProcessState(processInstanceId);
        if (state != null) {
            state.setStatus(ProcessStatus.IN_PROGRESS);
            state.setCurrentStage(1);
            processRepository.saveProcessState(state);
        }

        // Logica de validacion
        String businessKey = (String) execution.getVariable("businessKey");
        boolean validationResult = businessKey != null && !businessKey.trim().isEmpty();

        log.info("Resultado validacion: {} para businessKey: {}", validationResult, businessKey);

        // Establecer variables del proceso
        execution.setVariable("validationResult", validationResult);
        execution.setVariable("validationTimestamp", System.currentTimeMillis());

        // Marcar etapa 1 como completada o rechazada
        String stageStatus = validationResult ? "COMPLETED" : "REJECTED";
        stageRepository.updateStage(processInstanceId, 1,
                "Validacion Automatica", stageStatus, null, null,
                validationResult ? "Validacion exitosa" : "Validacion fallida: businessKey invalido");

        // Notificar via WebSocket
        ProcessStateDTO updatedState = processRepository.getProcessState(processInstanceId);
        if (updatedState != null) {
            webSocketService.sendProcessUpdate(updatedState);
        }
    }
}
