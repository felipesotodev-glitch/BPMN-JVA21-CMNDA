package com.bpmn.service;

import com.bpmn.model.ProcessStateDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class WebSocketNotificationService {

    private static final Logger log = LoggerFactory.getLogger(WebSocketNotificationService.class);
    private static final String TOPIC_PROCESS_UPDATES = "/topic/process-updates";

    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketNotificationService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Enviar actualizacion de estado de proceso a todos los suscriptores.
     */
    public void sendProcessUpdate(ProcessStateDTO processState) {
        log.debug("Enviando actualizacion WebSocket para proceso: {}", processState.getProcessInstanceId());
        messagingTemplate.convertAndSend(TOPIC_PROCESS_UPDATES, processState);
    }
}
