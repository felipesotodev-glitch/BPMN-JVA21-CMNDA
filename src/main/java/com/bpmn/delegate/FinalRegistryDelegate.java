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

import java.time.LocalDateTime;

/**
 * Etapa 6 - Registro Final (ServiceTask).
 * Registra la aprobacion final y cierra el proceso.
 */
@Component("finalRegistryDelegate")
public class FinalRegistryDelegate implements JavaDelegate {

    private static final Logger log = LoggerFactory.getLogger(FinalRegistryDelegate.class);

    private final StageRepository stageRepository;
    private final ProcessRepository processRepository;
    private final WebSocketNotificationService webSocketService;

    public FinalRegistryDelegate(StageRepository stageRepository,
            ProcessRepository processRepository,
            WebSocketNotificationService webSocketService) {
        this.stageRepository = stageRepository;
        this.processRepository = processRepository;
        this.webSocketService = webSocketService;
    }

    @Override
    public void execute(DelegateExecution execution) {
        String processInstanceId = execution.getProcessInstanceId();
        log.info("Etapa 6 - Registro Final: proceso {}", processInstanceId);

        // Marcar etapa 6 como en progreso
        stageRepository.updateStage(processInstanceId, 6,
                "Registro Final", "IN_PROGRESS", null, null, null);

        // Registro final - generar confirmacion
        String businessKey = (String) execution.getVariable("businessKey");
        log.info("Registrando aprobacion final para businessKey: {}", businessKey);

        // Marcar etapa 6 como completada
        stageRepository.updateStage(processInstanceId, 6,
                "Registro Final", "COMPLETED", null, null,
                "Proceso completado exitosamente. Registro generado.");

        // Marcar proceso como completado
        ProcessStateDTO state = processRepository.getProcessState(processInstanceId);
        if (state != null) {
            state.setStatus(ProcessStatus.COMPLETED);
            state.setCurrentStage(6);
            state.setEndTime(LocalDateTime.now());
            processRepository.saveProcessState(state);
        }

        // Notificar via WebSocket
        ProcessStateDTO updatedState = processRepository.getProcessState(processInstanceId);
        if (updatedState != null) {
            webSocketService.sendProcessUpdate(updatedState);
        }

        log.info("Proceso {} completado exitosamente", processInstanceId);
    }
}
