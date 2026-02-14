package com.bpmn.controller;

import com.bpmn.exception.GlobalExceptionHandler;
import com.bpmn.exception.ResourceNotFoundException;
import com.bpmn.model.*;
import com.bpmn.service.ProcessStateService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests Unitarios - ProcessController")
class ProcessControllerTest {

    @Mock
    private ProcessStateService processStateService;
    @InjectMocks
    private ProcessController controller;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
    }

    // ========================================================================
    // POST /api/process/start
    // ========================================================================
    @Nested
    @DisplayName("POST /api/process/start")
    class StartProcess {

        @Test
        @DisplayName("201 CREATED con body valido")
        void returnsCreatedWithValidBody() throws Exception {
            ProcessStateDTO state = buildState("proc-123", "SOL-001");
            when(processStateService.startProcess(any())).thenReturn(state);

            String requestBody = objectMapper.writeValueAsString(
                    buildRequest("SOL-001", "Descripcion", null));

            mockMvc.perform(post("/api/process/start")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.processInstanceId").value("proc-123"))
                    .andExpect(jsonPath("$.businessKey").value("SOL-001"))
                    .andExpect(jsonPath("$.status").value("IN_PROGRESS"));
        }

        @Test
        @DisplayName("Llama al service con el request correcto")
        void callsServiceWithCorrectRequest() throws Exception {
            ProcessStateDTO state = buildState("proc-123", "SOL-001");
            when(processStateService.startProcess(any())).thenReturn(state);

            String requestBody = "{\"businessKey\":\"SOL-001\",\"description\":\"Test\"}";

            mockMvc.perform(post("/api/process/start")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(requestBody))
                    .andExpect(status().isCreated());

            verify(processStateService).startProcess(any(StartProcessRequestDTO.class));
        }
    }

    // ========================================================================
    // GET /api/process/{processInstanceId}
    // ========================================================================
    @Nested
    @DisplayName("GET /api/process/{id}")
    class GetProcessState {

        @Test
        @DisplayName("200 OK cuando proceso existe")
        void returnsOkWhenExists() throws Exception {
            ProcessStateDTO state = buildState("proc-123", "SOL-001");
            when(processStateService.getProcessState("proc-123")).thenReturn(state);

            mockMvc.perform(get("/api/process/proc-123"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.processInstanceId").value("proc-123"))
                    .andExpect(jsonPath("$.businessKey").value("SOL-001"));
        }

        @Test
        @DisplayName("404 Not Found cuando proceso no existe")
        void returnsNotFoundWhenMissing() throws Exception {
            when(processStateService.getProcessState("proc-invalid")).thenReturn(null);

            mockMvc.perform(get("/api/process/proc-invalid"))
                    .andExpect(status().isNotFound());
        }
    }

    // ========================================================================
    // GET /api/process/active
    // ========================================================================
    @Nested
    @DisplayName("GET /api/process/active")
    class GetActiveProcesses {

        @Test
        @DisplayName("200 OK con lista de procesos")
        void returnsOkWithProcesses() throws Exception {
            List<ProcessStateDTO> processes = List.of(
                    buildState("proc-1", "SOL-001"),
                    buildState("proc-2", "SOL-002"));
            when(processStateService.getActiveProcesses()).thenReturn(processes);

            mockMvc.perform(get("/api/process/active"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[0].processInstanceId").value("proc-1"))
                    .andExpect(jsonPath("$[1].processInstanceId").value("proc-2"));
        }

        @Test
        @DisplayName("200 OK con lista vacia")
        void returnsOkWithEmptyList() throws Exception {
            when(processStateService.getActiveProcesses()).thenReturn(new ArrayList<>());

            mockMvc.perform(get("/api/process/active"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }
    }

    // ========================================================================
    // POST /api/process/task/{taskId}/complete
    // ========================================================================
    @Nested
    @DisplayName("POST /api/process/task/{taskId}/complete")
    class CompleteTask {

        @Test
        @DisplayName("200 OK al aprobar tarea")
        void returnsOkOnApprove() throws Exception {
            ProcessStateDTO state = buildState("proc-123", "SOL-001");
            state.setCurrentStage(3);
            when(processStateService.completeTask(eq("task-001"), any())).thenReturn(state);

            String body = "{\"decision\":\"APPROVED\",\"comments\":\"Todo correcto\"}";

            mockMvc.perform(post("/api/process/task/task-001/complete")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.processInstanceId").value("proc-123"))
                    .andExpect(jsonPath("$.currentStage").value(3));
        }

        @Test
        @DisplayName("404 Not Found cuando tarea no existe")
        void returnsNotFoundWhenTaskMissing() throws Exception {
            when(processStateService.completeTask(eq("task-invalid"), any()))
                    .thenThrow(new ResourceNotFoundException("Tarea", "task-invalid"));

            String body = "{\"decision\":\"APPROVED\",\"comments\":\"Test\"}";

            mockMvc.perform(post("/api/process/task/task-invalid/complete")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.message").value("Tarea no encontrado: task-invalid"));
        }

        @Test
        @DisplayName("200 OK al rechazar tarea")
        void returnsOkOnReject() throws Exception {
            ProcessStateDTO state = buildState("proc-123", "SOL-001");
            state.setStatus(ProcessStatus.REJECTED);
            when(processStateService.completeTask(eq("task-002"), any())).thenReturn(state);

            String body = "{\"decision\":\"REJECTED\",\"comments\":\"Rechazado\"}";

            mockMvc.perform(post("/api/process/task/task-002/complete")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("REJECTED"));
        }
    }

    // ========================================================================
    // GET /api/process/tasks
    // ========================================================================
    @Nested
    @DisplayName("GET /api/process/tasks")
    class GetPendingTasks {

        @Test
        @DisplayName("200 OK con tareas pendientes")
        void returnsOkWithTasks() throws Exception {
            TaskInfoDTO task = new TaskInfoDTO();
            task.setTaskId("task-001");
            task.setStageNumber(2);
            task.setStageName("Revision Inicial");
            when(processStateService.getPendingTasks()).thenReturn(List.of(task));

            mockMvc.perform(get("/api/process/tasks"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].taskId").value("task-001"))
                    .andExpect(jsonPath("$[0].stageNumber").value(2));
        }
    }

    // ========================================================================
    // GET /api/process/dashboard
    // ========================================================================
    @Nested
    @DisplayName("GET /api/process/dashboard")
    class GetDashboard {

        @Test
        @DisplayName("200 OK con resumen del dashboard")
        void returnsOkWithDashboard() throws Exception {
            DashboardSummaryDTO summary = new DashboardSummaryDTO();
            summary.setActiveCount(5);
            summary.setCompletedCount(10);
            summary.setRejectedCount(2);
            summary.setPendingTasks(3);
            when(processStateService.getDashboardSummary()).thenReturn(summary);

            mockMvc.perform(get("/api/process/dashboard"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.activeCount").value(5))
                    .andExpect(jsonPath("$.completedCount").value(10))
                    .andExpect(jsonPath("$.rejectedCount").value(2))
                    .andExpect(jsonPath("$.pendingTasks").value(3));
        }
    }

    // ========================================================================
    // Helpers
    // ========================================================================
    private ProcessStateDTO buildState(String processId, String businessKey) {
        ProcessStateDTO state = new ProcessStateDTO();
        state.setProcessInstanceId(processId);
        state.setProcessDefinitionKey("approval-process");
        state.setBusinessKey(businessKey);
        state.setStatus(ProcessStatus.IN_PROGRESS);
        state.setCurrentStage(2);
        state.setStartTime(LocalDateTime.of(2026, 2, 14, 9, 0));
        return state;
    }

    private StartProcessRequestDTO buildRequest(String businessKey, String description, String additionalData) {
        StartProcessRequestDTO req = new StartProcessRequestDTO();
        req.setBusinessKey(businessKey);
        req.setDescription(description);
        req.setAdditionalData(additionalData);
        return req;
    }
}
