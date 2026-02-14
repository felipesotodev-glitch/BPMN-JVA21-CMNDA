package com.bpmn.service;

import com.bpmn.model.ProcessStateDTO;
import com.bpmn.model.ProcessStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests Unitarios - WebSocketNotificationService")
class WebSocketNotificationServiceTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private WebSocketNotificationService service;

    @Test
    @DisplayName("Envia actualizacion al topico correcto")
    void sendsUpdateToCorrectTopic() {
        ProcessStateDTO state = new ProcessStateDTO();
        state.setProcessInstanceId("proc-123");
        state.setStatus(ProcessStatus.IN_PROGRESS);

        service.sendProcessUpdate(state);

        verify(messagingTemplate).convertAndSend(
                eq("/topic/process-updates"), eq(state));
    }

    @Test
    @DisplayName("Envia el estado completo del proceso")
    void sendsFullProcessState() {
        ProcessStateDTO state = new ProcessStateDTO();
        state.setProcessInstanceId("proc-456");
        state.setBusinessKey("SOL-001");
        state.setCurrentStage(3);

        service.sendProcessUpdate(state);

        ArgumentCaptor<ProcessStateDTO> captor = ArgumentCaptor.forClass(ProcessStateDTO.class);
        verify(messagingTemplate).convertAndSend(anyString(), captor.capture());

        assertEquals("proc-456", captor.getValue().getProcessInstanceId());
        assertEquals("SOL-001", captor.getValue().getBusinessKey());
        assertEquals(3, captor.getValue().getCurrentStage());
    }

    @Test
    @DisplayName("No lanza excepcion si messagingTemplate esta disponible")
    void doesNotThrowWithValidTemplate() {
        ProcessStateDTO state = new ProcessStateDTO();
        state.setProcessInstanceId("proc-789");

        assertDoesNotThrow(() -> service.sendProcessUpdate(state));
    }
}
