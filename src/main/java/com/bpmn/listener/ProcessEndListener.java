package com.bpmn.listener;

import com.bpmn.model.ProcessStateDTO;
import com.bpmn.model.ProcessStatus;
import com.bpmn.repository.ProcessRepository;
import com.bpmn.service.WebSocketNotificationService;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.ExecutionListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Listener que se ejecuta al finalizar un proceso BPMN.
 * Establece el endTime y estado final del proceso.
 */
@Component("processEndListener")
public class ProcessEndListener implements ExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(ProcessEndListener.class);

    private final ProcessRepository processRepository;
    private final WebSocketNotificationService webSocketNotificationService;

    public ProcessEndListener(ProcessRepository processRepository,
            WebSocketNotificationService webSocketNotificationService) {
        this.processRepository = processRepository;
        this.webSocketNotificationService = webSocketNotificationService;
    }

    @Override
    public void notify(DelegateExecution execution) throws Exception {
        String processInstanceId = execution.getProcessInstanceId();

        log.info("Proceso finalizando - processInstanceId: {}", processInstanceId);

        ProcessStateDTO processState = processRepository.getProcessState(processInstanceId);

        if (processState != null) {
            // Solo actualizar endTime si no fue establecido previamente (ej: por
            // FinalRegistryDelegate)
            if (processState.getEndTime() == null) {
                processState.setEndTime(LocalDateTime.now());
            }

            // Determinar estado final basado en variables del proceso
            Object rejected = execution.getVariable("rejected");
            if (Boolean.TRUE.equals(rejected)) {
                processState.setStatus(ProcessStatus.REJECTED);
            } else if (processState.getStatus() != ProcessStatus.COMPLETED) {
                processState.setStatus(ProcessStatus.COMPLETED);
            }

            processRepository.saveProcessState(processState);

            // Recargar estado completo y notificar
            ProcessStateDTO fullState = processRepository.getProcessState(processInstanceId);
            if (fullState != null) {
                webSocketNotificationService.sendProcessUpdate(fullState);
            }

            log.info("Proceso {} finalizado con estado: {}", processInstanceId, processState.getStatus());
        } else {
            log.warn("No se encontro estado para proceso {} al finalizar", processInstanceId);
        }
    }
}
