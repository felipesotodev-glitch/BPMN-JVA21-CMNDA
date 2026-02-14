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
import org.camunda.bpm.engine.runtime.ProcessInstantiationBuilder;
import org.camunda.bpm.engine.task.Task;
import org.camunda.bpm.engine.task.TaskQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests Unitarios - ProcessStateService")
class ProcessStateServiceTest {

    @Mock
    private RuntimeService runtimeService;
    @Mock
    private TaskService taskService;
    @Mock
    private ProcessRepository processRepository;
    @Mock
    private StageRepository stageRepository;
    @Mock
    private DashboardRepository dashboardRepository;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private WebSocketNotificationService webSocketService;

    @InjectMocks
    private ProcessStateService service;

    // ========================================================================
    // startProcess
    // ========================================================================
    @Nested
    @DisplayName("startProcess()")
    class StartProcess {

        private StartProcessRequestDTO request;
        private ProcessInstance mockInstance;

        @BeforeEach
        void setup() {
            request = new StartProcessRequestDTO();
            request.setBusinessKey("SOL-2026-001");
            request.setDescription("Solicitud de prueba");
            request.setAdditionalData("departamento=TI");

            mockInstance = mock(ProcessInstance.class);
            when(mockInstance.getProcessInstanceId()).thenReturn("proc-123");
        }

        @Test
        @DisplayName("Inicia proceso en Camunda con variables correctas")
        void startsProcessWithCorrectVariables() {
            when(runtimeService.startProcessInstanceByKey(anyString(), anyString(), anyMap()))
                    .thenReturn(mockInstance);
            when(processRepository.getProcessState("proc-123")).thenReturn(buildMockState());

            service.startProcess(request);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<Map<String, Object>> varsCaptor = ArgumentCaptor.forClass(Map.class);
            verify(runtimeService).startProcessInstanceByKey(
                    eq("approval-process"), eq("SOL-2026-001"), varsCaptor.capture());

            Map<String, Object> vars = varsCaptor.getValue();
            assertEquals("SOL-2026-001", vars.get("businessKey"));
            assertEquals("Solicitud de prueba", vars.get("description"));
            assertEquals("departamento=TI", vars.get("additionalData"));
            assertEquals("admin", vars.get("initiator"));
        }

        @Test
        @DisplayName("Delega inicializacion de BD a ProcessStartListener (no llama saveProcessState)")
        void delegatesDbInitToListener() {
            when(runtimeService.startProcessInstanceByKey(anyString(), anyString(), anyMap()))
                    .thenReturn(mockInstance);
            when(processRepository.getProcessState("proc-123")).thenReturn(buildMockState());

            service.startProcess(request);

            // saveProcessState y initializeStages los ejecuta ProcessStartListener dentro
            // de Camunda
            verify(processRepository, never()).saveProcessState(any());
            verify(stageRepository, never()).initializeStages(anyString());
        }

        @Test
        @DisplayName("Recupera estado completo desde BD despues de iniciar Camunda")
        void retrievesStateFromDbAfterStart() {
            when(runtimeService.startProcessInstanceByKey(anyString(), anyString(), anyMap()))
                    .thenReturn(mockInstance);
            when(processRepository.getProcessState("proc-123")).thenReturn(buildMockState());

            service.startProcess(request);

            verify(processRepository).getProcessState("proc-123");
        }

        @Test
        @DisplayName("Envia notificacion WebSocket")
        void sendsWebSocketNotification() {
            ProcessStateDTO fullState = buildMockState();
            when(runtimeService.startProcessInstanceByKey(anyString(), anyString(), anyMap()))
                    .thenReturn(mockInstance);
            when(processRepository.getProcessState("proc-123")).thenReturn(fullState);

            service.startProcess(request);

            verify(webSocketService).sendProcessUpdate(fullState);
        }

        @Test
        @DisplayName("Retorna estado completo del proceso")
        void returnsFullState() {
            ProcessStateDTO fullState = buildMockState();
            when(runtimeService.startProcessInstanceByKey(anyString(), anyString(), anyMap()))
                    .thenReturn(mockInstance);
            when(processRepository.getProcessState("proc-123")).thenReturn(fullState);

            ProcessStateDTO result = service.startProcess(request);

            assertNotNull(result);
            assertEquals("proc-123", result.getProcessInstanceId());
        }
    }

    // ========================================================================
    // getProcessState
    // ========================================================================
    @Nested
    @DisplayName("getProcessState()")
    class GetProcessState {

        @Test
        @DisplayName("Retorna estado cuando existe")
        void returnsStateWhenExists() {
            ProcessStateDTO state = buildMockState();
            when(processRepository.getProcessState("proc-123")).thenReturn(state);

            ProcessStateDTO result = service.getProcessState("proc-123");

            assertNotNull(result);
            assertEquals("proc-123", result.getProcessInstanceId());
        }

        @Test
        @DisplayName("Retorna null cuando no existe")
        void returnsNullWhenNotFound() {
            when(processRepository.getProcessState("proc-invalid")).thenReturn(null);

            ProcessStateDTO result = service.getProcessState("proc-invalid");

            assertNull(result);
        }
    }

    // ========================================================================
    // getActiveProcesses
    // ========================================================================
    @Nested
    @DisplayName("getActiveProcesses()")
    class GetActiveProcesses {

        @Test
        @DisplayName("Retorna lista de procesos activos")
        void returnsActiveProcesses() {
            List<ProcessStateDTO> active = List.of(buildMockState());
            when(processRepository.listActiveProcesses()).thenReturn(active);

            List<ProcessStateDTO> result = service.getActiveProcesses();

            assertEquals(1, result.size());
        }

        @Test
        @DisplayName("Retorna lista vacia si no hay activos")
        void returnsEmptyWhenNoActive() {
            when(processRepository.listActiveProcesses()).thenReturn(new ArrayList<>());

            List<ProcessStateDTO> result = service.getActiveProcesses();

            assertTrue(result.isEmpty());
        }
    }

    // ========================================================================
    // completeTask
    // ========================================================================
    @Nested
    @DisplayName("completeTask()")
    class CompleteTask {

        @Test
        @DisplayName("Aprueba tarea y avanza proceso")
        void approvesTaskAndAdvances() {
            Task mockTask = mock(Task.class);
            when(mockTask.getProcessInstanceId()).thenReturn("proc-123");
            when(mockTask.getTaskDefinitionKey()).thenReturn("Stage2_InitialReview");
            when(mockTask.getName()).thenReturn("Etapa 2: Revision Inicial");
            when(mockTask.getAssignee()).thenReturn("admin");

            TaskQuery mockQuery = mock(TaskQuery.class);
            when(taskService.createTaskQuery()).thenReturn(mockQuery);
            when(mockQuery.taskId("task-001")).thenReturn(mockQuery);
            when(mockQuery.singleResult()).thenReturn(mockTask);

            ProcessStateDTO updatedState = buildMockState();
            updatedState.setCurrentStage(3);
            when(processRepository.getProcessState("proc-123")).thenReturn(updatedState);

            TaskCompleteRequestDTO request = new TaskCompleteRequestDTO();
            request.setDecision("APPROVED");
            request.setComments("Aprobado");

            ProcessStateDTO result = service.completeTask("task-001", request);

            // Verifica que se completa en Camunda con variables correctas
            @SuppressWarnings("unchecked")
            ArgumentCaptor<Map<String, Object>> varsCaptor = ArgumentCaptor.forClass(Map.class);
            verify(taskService).complete(eq("task-001"), varsCaptor.capture());

            Map<String, Object> vars = varsCaptor.getValue();
            assertTrue((Boolean) vars.get("approved"));
            assertEquals("APPROVED", vars.get("decision"));

            // Verifica actualizacion de etapa en BD
            verify(stageRepository).updateStage("proc-123", 2,
                    "Etapa 2: Revision Inicial", "COMPLETED", "admin", "task-001", "Aprobado");

            // Verifica WebSocket
            verify(webSocketService).sendProcessUpdate(updatedState);
        }

        @Test
        @DisplayName("Rechaza tarea y marca proceso como REJECTED")
        void rejectsTaskAndMarksProcessRejected() {
            Task mockTask = mock(Task.class);
            when(mockTask.getProcessInstanceId()).thenReturn("proc-123");
            when(mockTask.getTaskDefinitionKey()).thenReturn("Stage3_SupervisorApproval");
            when(mockTask.getName()).thenReturn("Etapa 3: Aprobacion Supervisor");
            when(mockTask.getAssignee()).thenReturn("supervisor1");

            TaskQuery mockQuery = mock(TaskQuery.class);
            when(taskService.createTaskQuery()).thenReturn(mockQuery);
            when(mockQuery.taskId("task-002")).thenReturn(mockQuery);
            when(mockQuery.singleResult()).thenReturn(mockTask);

            ProcessStateDTO state = buildMockState();
            state.setStatus(ProcessStatus.IN_PROGRESS);
            when(processRepository.getProcessState("proc-123")).thenReturn(state);

            TaskCompleteRequestDTO request = new TaskCompleteRequestDTO();
            request.setDecision("REJECTED");
            request.setComments("Documentacion incompleta");

            service.completeTask("task-002", request);

            // Verifica que se rechaza
            verify(stageRepository).updateStage("proc-123", 3,
                    "Etapa 3: Aprobacion Supervisor", "REJECTED", "supervisor1", "task-002",
                    "Documentacion incompleta");

            // Verifica que proceso se marca como REJECTED
            ArgumentCaptor<ProcessStateDTO> stateCaptor = ArgumentCaptor.forClass(ProcessStateDTO.class);
            verify(processRepository, atLeastOnce()).saveProcessState(stateCaptor.capture());
            assertEquals(ProcessStatus.REJECTED, stateCaptor.getValue().getStatus());
            assertNotNull(stateCaptor.getValue().getEndTime());
        }

        @Test
        @DisplayName("Lanza excepcion si tarea no existe")
        void throwsWhenTaskNotFound() {
            TaskQuery mockQuery = mock(TaskQuery.class);
            when(taskService.createTaskQuery()).thenReturn(mockQuery);
            when(mockQuery.taskId("task-invalid")).thenReturn(mockQuery);
            when(mockQuery.singleResult()).thenReturn(null);

            TaskCompleteRequestDTO request = new TaskCompleteRequestDTO();
            request.setDecision("APPROVED");

            assertThrows(ResourceNotFoundException.class,
                    () -> service.completeTask("task-invalid", request));
        }

        @Test
        @DisplayName("Mapea Stage5_ManagerApproval a etapa 5")
        void mapsManagerApprovalToStage5() {
            Task mockTask = mock(Task.class);
            when(mockTask.getProcessInstanceId()).thenReturn("proc-123");
            when(mockTask.getTaskDefinitionKey()).thenReturn("Stage5_ManagerApproval");
            when(mockTask.getName()).thenReturn("Etapa 5: Aprobacion Gerencia");
            when(mockTask.getAssignee()).thenReturn("manager1");

            TaskQuery mockQuery = mock(TaskQuery.class);
            when(taskService.createTaskQuery()).thenReturn(mockQuery);
            when(mockQuery.taskId("task-005")).thenReturn(mockQuery);
            when(mockQuery.singleResult()).thenReturn(mockTask);

            when(processRepository.getProcessState("proc-123")).thenReturn(buildMockState());

            TaskCompleteRequestDTO request = new TaskCompleteRequestDTO();
            request.setDecision("APPROVED");
            request.setComments("OK gerencia");

            service.completeTask("task-005", request);

            verify(stageRepository).updateStage(eq("proc-123"), eq(5),
                    anyString(), eq("COMPLETED"), anyString(), anyString(), anyString());
        }
    }

    // ========================================================================
    // getPendingTasks
    // ========================================================================
    @Nested
    @DisplayName("getPendingTasks()")
    class GetPendingTasks {

        @Test
        @DisplayName("Retorna tareas pendientes")
        void returnsPendingTasks() {
            TaskInfoDTO task = new TaskInfoDTO();
            task.setTaskId("task-001");
            task.setStageNumber(2);
            when(taskRepository.listPendingTasks()).thenReturn(List.of(task));

            List<TaskInfoDTO> result = service.getPendingTasks();

            assertEquals(1, result.size());
            assertEquals("task-001", result.get(0).getTaskId());
        }
    }

    // ========================================================================
    // getDashboardSummary
    // ========================================================================
    @Nested
    @DisplayName("getDashboardSummary()")
    class GetDashboardSummary {

        @Test
        @DisplayName("Retorna resumen del dashboard")
        void returnsDashboardSummary() {
            DashboardSummaryDTO summary = new DashboardSummaryDTO();
            summary.setActiveCount(5);
            summary.setCompletedCount(10);
            when(dashboardRepository.getDashboardSummary()).thenReturn(summary);

            DashboardSummaryDTO result = service.getDashboardSummary();

            assertNotNull(result);
            assertEquals(5, result.getActiveCount());
            assertEquals(10, result.getCompletedCount());
        }
    }

    // ========================================================================
    // Helper
    // ========================================================================
    private ProcessStateDTO buildMockState() {
        ProcessStateDTO state = new ProcessStateDTO();
        state.setProcessInstanceId("proc-123");
        state.setProcessDefinitionKey("approval-process");
        state.setBusinessKey("SOL-2026-001");
        state.setStatus(ProcessStatus.IN_PROGRESS);
        state.setCurrentStage(2);
        state.setStartTime(LocalDateTime.now());
        return state;
    }
}
