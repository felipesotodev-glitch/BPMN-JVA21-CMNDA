package com.bpmn.listener;

import com.bpmn.model.ProcessStateDTO;
import com.bpmn.model.ProcessStatus;
import com.bpmn.repository.ProcessRepository;
import com.bpmn.repository.StageRepository;
import com.bpmn.service.WebSocketNotificationService;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.ExecutionListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Listener que se ejecuta al iniciar un proceso BPMN.
 * Crea el registro inicial en BD e inicializa las 6 etapas.
 */
@Component("processStartListener")
public class ProcessStartListener implements ExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(ProcessStartListener.class);

    private final ProcessRepository processRepository;
    private final StageRepository stageRepository;
    private final WebSocketNotificationService webSocketNotificationService;

    public ProcessStartListener(ProcessRepository processRepository,
            StageRepository stageRepository,
            WebSocketNotificationService webSocketNotificationService) {
        this.processRepository = processRepository;
        this.stageRepository = stageRepository;
        this.webSocketNotificationService = webSocketNotificationService;
    }

    @Override
    public void notify(DelegateExecution execution) throws Exception {
        String processInstanceId = execution.getProcessInstanceId();
        String businessKey = execution.getBusinessKey();
        String processDefinitionKey = execution.getProcessDefinitionId().split(":")[0];

        log.info("Proceso iniciado - processInstanceId: {}, businessKey: {}", processInstanceId, businessKey);

        // Obtener additionalData de las variables del proceso
        String additionalData = (String) execution.getVariable("additionalData");

        // Guardar estado inicial del proceso
        ProcessStateDTO processState = new ProcessStateDTO();
        processState.setProcessInstanceId(processInstanceId);
        processState.setProcessDefinitionKey(processDefinitionKey);
        processState.setBusinessKey(businessKey != null ? businessKey : "N/A");
        processState.setAdditionalData(additionalData);
        processState.setStatus(ProcessStatus.INITIATED);
        processState.setCurrentStage(1);
        processState.setStartTime(LocalDateTime.now());

        processRepository.saveProcessState(processState);

        // Inicializar las 6 etapas como PENDING
        stageRepository.initializeStages(processInstanceId);

        // Recargar estado completo desde BD
        ProcessStateDTO fullState = processRepository.getProcessState(processInstanceId);

        // Notificar por WebSocket
        if (fullState != null) {
            webSocketNotificationService.sendProcessUpdate(fullState);
        }

        log.info("Proceso {} inicializado correctamente con 6 etapas", processInstanceId);
    }
}
