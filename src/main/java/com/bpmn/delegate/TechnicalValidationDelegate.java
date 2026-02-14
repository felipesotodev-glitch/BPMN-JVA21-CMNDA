package com.bpmn.delegate;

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
 * Etapa 4 - Validacion Tecnica (ServiceTask).
 * Valida criterios tecnicos y reglas de negocio.
 */
@Component("technicalValidationDelegate")
public class TechnicalValidationDelegate implements JavaDelegate {

    private static final Logger log = LoggerFactory.getLogger(TechnicalValidationDelegate.class);

    private final StageRepository stageRepository;
    private final ProcessRepository processRepository;
    private final WebSocketNotificationService webSocketService;

    public TechnicalValidationDelegate(StageRepository stageRepository,
            ProcessRepository processRepository,
            WebSocketNotificationService webSocketService) {
        this.stageRepository = stageRepository;
        this.processRepository = processRepository;
        this.webSocketService = webSocketService;
    }

    @Override
    public void execute(DelegateExecution execution) {
        String processInstanceId = execution.getProcessInstanceId();
        log.info("Etapa 4 - Validacion Tecnica: proceso {}", processInstanceId);

        // Marcar etapa 4 como en progreso
        stageRepository.updateStage(processInstanceId, 4,
                "Validacion Tecnica", "IN_PROGRESS", null, null, null);

        // Actualizar etapa actual del proceso
        ProcessStateDTO state = processRepository.getProcessState(processInstanceId);
        if (state != null) {
            state.setCurrentStage(4);
            processRepository.saveProcessState(state);
        }

        // Logica de validacion tecnica
        Boolean prevApproved = (Boolean) execution.getVariable("approved");
        boolean technicalResult = prevApproved != null && prevApproved;

        log.info("Resultado validacion tecnica: {}", technicalResult);

        // Establecer variables del proceso
        execution.setVariable("technicalValidationResult", technicalResult);
        execution.setVariable("technicalValidationTimestamp", System.currentTimeMillis());

        // Marcar etapa 4
        String stageStatus = technicalResult ? "COMPLETED" : "REJECTED";
        stageRepository.updateStage(processInstanceId, 4,
                "Validacion Tecnica", stageStatus, null, null,
                technicalResult ? "Validacion tecnica exitosa" : "Validacion tecnica fallida");

        // Notificar via WebSocket
        ProcessStateDTO updatedState = processRepository.getProcessState(processInstanceId);
        if (updatedState != null) {
            webSocketService.sendProcessUpdate(updatedState);
        }
    }
}
