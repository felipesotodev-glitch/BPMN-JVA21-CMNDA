package com.bpmn.delegate;

import com.bpmn.model.ProcessStateDTO;
import com.bpmn.model.ProcessStatus;
import com.bpmn.repository.ProcessRepository;
import com.bpmn.repository.StageRepository;
import com.bpmn.service.WebSocketNotificationService;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests Unitarios - ValidationDelegate (Etapa 1)")
class ValidationDelegateTest {

    @Mock
    private StageRepository stageRepository;
    @Mock
    private ProcessRepository processRepository;
    @Mock
    private WebSocketNotificationService webSocketService;
    @Mock
    private DelegateExecution execution;

    @InjectMocks
    private ValidationDelegate delegate;

    @BeforeEach
    void setup() {
        when(execution.getProcessInstanceId()).thenReturn("proc-123");
    }

    @Test
    @DisplayName("Valida exitosamente cuando businessKey es valido")
    void validatesSuccessfullyWithValidBusinessKey() {
        when(execution.getVariable("businessKey")).thenReturn("SOL-2026-001");
        ProcessStateDTO state = buildState();
        when(processRepository.getProcessState("proc-123")).thenReturn(state);

        delegate.execute(execution);

        // Verifica que se setea validationResult=true
        verify(execution).setVariable("validationResult", true);
        verify(execution).setVariable(eq("validationTimestamp"), anyLong());

        // Verifica que etapa 1 se marca COMPLETED
        verify(stageRepository).updateStage(eq("proc-123"), eq(1),
                eq("Validacion Automatica"), eq("COMPLETED"), isNull(), isNull(),
                eq("Validacion exitosa"));
    }

    @Test
    @DisplayName("Rechaza cuando businessKey es null")
    void rejectsWhenBusinessKeyIsNull() {
        when(execution.getVariable("businessKey")).thenReturn(null);
        ProcessStateDTO state = buildState();
        when(processRepository.getProcessState("proc-123")).thenReturn(state);

        delegate.execute(execution);

        verify(execution).setVariable("validationResult", false);
        verify(stageRepository).updateStage(eq("proc-123"), eq(1),
                eq("Validacion Automatica"), eq("REJECTED"), isNull(), isNull(),
                eq("Validacion fallida: businessKey invalido"));
    }

    @Test
    @DisplayName("Rechaza cuando businessKey es vacio")
    void rejectsWhenBusinessKeyIsEmpty() {
        when(execution.getVariable("businessKey")).thenReturn("   ");
        ProcessStateDTO state = buildState();
        when(processRepository.getProcessState("proc-123")).thenReturn(state);

        delegate.execute(execution);

        verify(execution).setVariable("validationResult", false);
    }

    @Test
    @DisplayName("Actualiza proceso a IN_PROGRESS y etapa 1")
    void updatesProcessToInProgress() {
        when(execution.getVariable("businessKey")).thenReturn("SOL-001");
        ProcessStateDTO state = buildState();
        state.setStatus(ProcessStatus.INITIATED);
        when(processRepository.getProcessState("proc-123")).thenReturn(state);

        delegate.execute(execution);

        ArgumentCaptor<ProcessStateDTO> captor = ArgumentCaptor.forClass(ProcessStateDTO.class);
        verify(processRepository).saveProcessState(captor.capture());

        assertEquals(ProcessStatus.IN_PROGRESS, captor.getValue().getStatus());
        assertEquals(1, captor.getValue().getCurrentStage());
    }

    @Test
    @DisplayName("Envia notificacion WebSocket")
    void sendsWebSocketNotification() {
        when(execution.getVariable("businessKey")).thenReturn("SOL-001");
        ProcessStateDTO state = buildState();
        when(processRepository.getProcessState("proc-123")).thenReturn(state);

        delegate.execute(execution);

        verify(webSocketService).sendProcessUpdate(any(ProcessStateDTO.class));
    }

    @Test
    @DisplayName("Marca IN_PROGRESS antes de COMPLETED (orden correcto)")
    void marksInProgressBeforeCompleted() {
        when(execution.getVariable("businessKey")).thenReturn("SOL-001");
        ProcessStateDTO state = buildState();
        when(processRepository.getProcessState("proc-123")).thenReturn(state);

        delegate.execute(execution);

        // Primera llamada: IN_PROGRESS, segunda: COMPLETED
        var inOrder = inOrder(stageRepository);
        inOrder.verify(stageRepository).updateStage(eq("proc-123"), eq(1),
                eq("Validacion Automatica"), eq("IN_PROGRESS"), isNull(), isNull(), isNull());
        inOrder.verify(stageRepository).updateStage(eq("proc-123"), eq(1),
                eq("Validacion Automatica"), eq("COMPLETED"), isNull(), isNull(), anyString());
    }

    private ProcessStateDTO buildState() {
        ProcessStateDTO state = new ProcessStateDTO();
        state.setProcessInstanceId("proc-123");
        state.setStatus(ProcessStatus.IN_PROGRESS);
        state.setCurrentStage(1);
        state.setStartTime(LocalDateTime.now());
        return state;
    }
}
