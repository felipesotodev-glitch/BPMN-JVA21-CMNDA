package com.bpmn.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Tests Unitarios - DTOs y Modelos")
class ModelDTOTest {

    // ========================================================================
    // ProcessStateDTO
    // ========================================================================
    @Nested
    @DisplayName("ProcessStateDTO")
    class ProcessStateDTOTest {

        @Test
        @DisplayName("Constructor inicializa stages y metrics vacios")
        void constructorInitializesDefaults() {
            ProcessStateDTO dto = new ProcessStateDTO();

            assertNotNull(dto.getStages(), "stages no debe ser null");
            assertTrue(dto.getStages().isEmpty(), "stages debe estar vacio");
            assertNotNull(dto.getMetrics(), "metrics no debe ser null");
            assertNull(dto.getProcessInstanceId());
            assertNull(dto.getStatus());
            assertEquals(0, dto.getCurrentStage());
        }

        @Test
        @DisplayName("Getters y setters funcionan correctamente")
        void gettersAndSetters() {
            ProcessStateDTO dto = new ProcessStateDTO();
            LocalDateTime now = LocalDateTime.now();

            dto.setProcessInstanceId("proc-123");
            dto.setProcessDefinitionKey("approval-process");
            dto.setBusinessKey("SOL-001");
            dto.setStatus(ProcessStatus.IN_PROGRESS);
            dto.setCurrentStage(3);
            dto.setStartTime(now);
            dto.setEndTime(now.plusHours(1));

            assertEquals("proc-123", dto.getProcessInstanceId());
            assertEquals("approval-process", dto.getProcessDefinitionKey());
            assertEquals("SOL-001", dto.getBusinessKey());
            assertEquals(ProcessStatus.IN_PROGRESS, dto.getStatus());
            assertEquals(3, dto.getCurrentStage());
            assertEquals(now, dto.getStartTime());
            assertEquals(now.plusHours(1), dto.getEndTime());
        }

        @Test
        @DisplayName("Se pueden agregar stages a la lista")
        void canAddStages() {
            ProcessStateDTO dto = new ProcessStateDTO();
            StageInfoDTO stage = new StageInfoDTO();
            stage.setStageNumber(1);
            stage.setStageName("Validacion Automatica");

            dto.getStages().add(stage);

            assertEquals(1, dto.getStages().size());
            assertEquals("Validacion Automatica", dto.getStages().get(0).getStageName());
        }

        @Test
        @DisplayName("Se puede reemplazar lista de stages")
        void canReplaceStages() {
            ProcessStateDTO dto = new ProcessStateDTO();
            List<StageInfoDTO> stages = new ArrayList<>();
            for (int i = 1; i <= 6; i++) {
                StageInfoDTO s = new StageInfoDTO();
                s.setStageNumber(i);
                stages.add(s);
            }

            dto.setStages(stages);

            assertEquals(6, dto.getStages().size());
            assertEquals(4, dto.getStages().get(3).getStageNumber());
        }
    }

    // ========================================================================
    // ProcessStatus
    // ========================================================================
    @Nested
    @DisplayName("ProcessStatus Enum")
    class ProcessStatusTest {

        @Test
        @DisplayName("Contiene los 5 estados requeridos")
        void containsAllStatuses() {
            ProcessStatus[] values = ProcessStatus.values();
            assertEquals(5, values.length);

            assertNotNull(ProcessStatus.valueOf("INITIATED"));
            assertNotNull(ProcessStatus.valueOf("IN_PROGRESS"));
            assertNotNull(ProcessStatus.valueOf("COMPLETED"));
            assertNotNull(ProcessStatus.valueOf("REJECTED"));
            assertNotNull(ProcessStatus.valueOf("CANCELLED"));
        }

        @Test
        @DisplayName("valueOf lanza excepcion para valor invalido")
        void invalidValueThrows() {
            assertThrows(IllegalArgumentException.class,
                    () -> ProcessStatus.valueOf("INVALID"));
        }
    }

    // ========================================================================
    // ProcessMetricsDTO
    // ========================================================================
    @Nested
    @DisplayName("ProcessMetricsDTO")
    class ProcessMetricsDTOTest {

        @Test
        @DisplayName("Constructor inicializa valores por defecto")
        void constructorDefaults() {
            ProcessMetricsDTO dto = new ProcessMetricsDTO();

            assertEquals(0, dto.getTotalDurationInMillis());
            assertEquals(0, dto.getCompletedStages());
            assertEquals(6, dto.getPendingStages());
            assertEquals(0.0, dto.getCompletionPercentage());
            assertEquals("N/A", dto.getBottleneckStage());
        }

        @Test
        @DisplayName("Getters y setters funcionan correctamente")
        void gettersAndSetters() {
            ProcessMetricsDTO dto = new ProcessMetricsDTO();

            dto.setTotalDurationInMillis(5000L);
            dto.setCompletedStages(3);
            dto.setPendingStages(3);
            dto.setCompletionPercentage(50.0);
            dto.setBottleneckStage("Etapa 3");

            assertEquals(5000L, dto.getTotalDurationInMillis());
            assertEquals(3, dto.getCompletedStages());
            assertEquals(3, dto.getPendingStages());
            assertEquals(50.0, dto.getCompletionPercentage());
            assertEquals("Etapa 3", dto.getBottleneckStage());
        }
    }

    // ========================================================================
    // StartProcessRequestDTO
    // ========================================================================
    @Nested
    @DisplayName("StartProcessRequestDTO")
    class StartProcessRequestDTOTest {

        @Test
        @DisplayName("Constructor vacio inicializa campos en null")
        void constructorDefaults() {
            StartProcessRequestDTO dto = new StartProcessRequestDTO();

            assertNull(dto.getBusinessKey());
            assertNull(dto.getDescription());
            assertNull(dto.getAdditionalData());
        }

        @Test
        @DisplayName("Getters y setters funcionan correctamente")
        void gettersAndSetters() {
            StartProcessRequestDTO dto = new StartProcessRequestDTO();

            dto.setBusinessKey("SOL-2026-001");
            dto.setDescription("Solicitud de prueba");
            dto.setAdditionalData("departamento=TI");

            assertEquals("SOL-2026-001", dto.getBusinessKey());
            assertEquals("Solicitud de prueba", dto.getDescription());
            assertEquals("departamento=TI", dto.getAdditionalData());
        }
    }

    // ========================================================================
    // TaskCompleteRequestDTO
    // ========================================================================
    @Nested
    @DisplayName("TaskCompleteRequestDTO")
    class TaskCompleteRequestDTOTest {

        @Test
        @DisplayName("Constructor vacio inicializa campos en null")
        void constructorDefaults() {
            TaskCompleteRequestDTO dto = new TaskCompleteRequestDTO();

            assertNull(dto.getDecision());
            assertNull(dto.getComments());
        }

        @Test
        @DisplayName("Decision APPROVED se setea correctamente")
        void approvedDecision() {
            TaskCompleteRequestDTO dto = new TaskCompleteRequestDTO();
            dto.setDecision("APPROVED");
            dto.setComments("Todo correcto");

            assertEquals("APPROVED", dto.getDecision());
            assertEquals("Todo correcto", dto.getComments());
        }

        @Test
        @DisplayName("Decision REJECTED se setea correctamente")
        void rejectedDecision() {
            TaskCompleteRequestDTO dto = new TaskCompleteRequestDTO();
            dto.setDecision("REJECTED");
            dto.setComments("Documentacion incompleta");

            assertEquals("REJECTED", dto.getDecision());
            assertEquals("Documentacion incompleta", dto.getComments());
        }
    }

    // ========================================================================
    // TaskInfoDTO
    // ========================================================================
    @Nested
    @DisplayName("TaskInfoDTO")
    class TaskInfoDTOTest {

        @Test
        @DisplayName("Getters y setters funcionan correctamente")
        void gettersAndSetters() {
            TaskInfoDTO dto = new TaskInfoDTO();
            LocalDateTime now = LocalDateTime.now();

            dto.setTaskId("task-001");
            dto.setProcessInstanceId("proc-123");
            dto.setBusinessKey("SOL-001");
            dto.setStageNumber(2);
            dto.setStageName("Revision Inicial");
            dto.setAssignee("admin");
            dto.setStartTime(now);

            assertEquals("task-001", dto.getTaskId());
            assertEquals("proc-123", dto.getProcessInstanceId());
            assertEquals("SOL-001", dto.getBusinessKey());
            assertEquals(2, dto.getStageNumber());
            assertEquals("Revision Inicial", dto.getStageName());
            assertEquals("admin", dto.getAssignee());
            assertEquals(now, dto.getStartTime());
        }
    }

    // ========================================================================
    // DashboardSummaryDTO
    // ========================================================================
    @Nested
    @DisplayName("DashboardSummaryDTO")
    class DashboardSummaryDTOTest {

        @Test
        @DisplayName("Constructor inicializa contadores en 0")
        void constructorDefaults() {
            DashboardSummaryDTO dto = new DashboardSummaryDTO();

            assertEquals(0, dto.getTotalProcesses());
            assertEquals(0, dto.getActiveCount());
            assertEquals(0, dto.getCompletedCount());
            assertEquals(0, dto.getRejectedCount());
            assertEquals(0, dto.getCancelledCount());
            assertEquals(0, dto.getPendingTasks());
        }

        @Test
        @DisplayName("Getters y setters funcionan correctamente")
        void gettersAndSetters() {
            DashboardSummaryDTO dto = new DashboardSummaryDTO();

            dto.setTotalProcesses(100);
            dto.setActiveCount(25);
            dto.setCompletedCount(60);
            dto.setRejectedCount(10);
            dto.setCancelledCount(5);
            dto.setPendingTasks(15);

            assertEquals(100, dto.getTotalProcesses());
            assertEquals(25, dto.getActiveCount());
            assertEquals(60, dto.getCompletedCount());
            assertEquals(10, dto.getRejectedCount());
            assertEquals(5, dto.getCancelledCount());
            assertEquals(15, dto.getPendingTasks());
        }
    }
}
