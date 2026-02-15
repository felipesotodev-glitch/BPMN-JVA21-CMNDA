package com.bpmn.repository;

import com.bpmn.model.ProcessMetricsDTO;
import com.bpmn.model.ProcessStateDTO;
import com.bpmn.model.ProcessStatus;
import com.bpmn.model.StageInfoDTO;
import com.bpmn.model.StageStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class ProcessRepository {

    private final JdbcTemplate jdbcTemplate;

    public ProcessRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Obtener estado completo de un proceso via sp_process_get_state.
     * Este SP retorna 2 result sets: proceso + etapas.
     */
    public ProcessStateDTO getProcessState(String processInstanceId) {
        SimpleJdbcCall call = new SimpleJdbcCall(jdbcTemplate)
                .withCatalogName("bpmn_approval")
                .withProcedureName("sp_process_get_state")
                .returningResultSet("process", (rs, rowNum) -> mapProcess(rs))
                .returningResultSet("stages", (rs, rowNum) -> mapStage(rs));

        Map<String, Object> result = call.execute(
                new MapSqlParameterSource("p_process_instance_id", processInstanceId));

        @SuppressWarnings("unchecked")
        List<ProcessStateDTO> processes = (List<ProcessStateDTO>) result.get("process");
        @SuppressWarnings("unchecked")
        List<StageInfoDTO> stages = (List<StageInfoDTO>) result.get("stages");

        if (processes == null || processes.isEmpty()) {
            return null;
        }

        ProcessStateDTO state = processes.get(0);
        state.setStages(stages != null ? stages : new ArrayList<>());
        state.setMetrics(calculateMetrics(state));
        return state;
    }

    /**
     * Listar procesos activos via sp_process_list_active.
     */
    public List<ProcessStateDTO> listActiveProcesses() {
        SimpleJdbcCall call = new SimpleJdbcCall(jdbcTemplate)
                .withCatalogName("bpmn_approval")
                .withProcedureName("sp_process_list_active")
                .returningResultSet("processes", (rs, rowNum) -> {
                    ProcessStateDTO dto = mapProcess(rs);
                    // El SP devuelve completed_stages y pending_stages
                    ProcessMetricsDTO metrics = new ProcessMetricsDTO();
                    metrics.setCompletedStages(rs.getInt("completed_stages"));
                    metrics.setPendingStages(rs.getInt("pending_stages"));
                    metrics.setCompletionPercentage(
                            Math.round(metrics.getCompletedStages() / 6.0 * 100.0 * 100.0) / 100.0);
                    dto.setMetrics(metrics);
                    return dto;
                });

        Map<String, Object> result = call.execute();

        @SuppressWarnings("unchecked")
        List<ProcessStateDTO> processes = (List<ProcessStateDTO>) result.get("processes");
        return processes != null ? processes : new ArrayList<>();
    }

    /**
     * Guardar/actualizar estado de un proceso via sp_process_save_state.
     */
    public void saveProcessState(ProcessStateDTO state) {
        SimpleJdbcCall call = new SimpleJdbcCall(jdbcTemplate)
                .withCatalogName("bpmn_approval")
                .withProcedureName("sp_process_save_state");

        call.execute(new MapSqlParameterSource()
                .addValue("p_process_instance_id", state.getProcessInstanceId())
                .addValue("p_process_definition_key", state.getProcessDefinitionKey())
                .addValue("p_business_key", state.getBusinessKey())
                .addValue("p_additional_data", state.getAdditionalData())
                .addValue("p_status", state.getStatus().name())
                .addValue("p_current_stage", state.getCurrentStage())
                .addValue("p_start_time", state.getStartTime())
                .addValue("p_end_time", state.getEndTime()));
    }

    // --- Mappers ---

    private ProcessStateDTO mapProcess(ResultSet rs) throws java.sql.SQLException {
        ProcessStateDTO dto = new ProcessStateDTO();
        dto.setProcessInstanceId(rs.getString("process_instance_id"));
        dto.setProcessDefinitionKey(rs.getString("process_definition_key"));
        dto.setBusinessKey(rs.getString("business_key"));
        dto.setAdditionalData(rs.getString("additional_data"));
        dto.setStatus(ProcessStatus.valueOf(rs.getString("status")));
        dto.setCurrentStage(rs.getInt("current_stage"));
        dto.setStartTime(toLocalDateTime(rs.getTimestamp("start_time")));
        dto.setEndTime(toLocalDateTime(rs.getTimestamp("end_time")));
        return dto;
    }

    private StageInfoDTO mapStage(ResultSet rs) throws java.sql.SQLException {
        StageInfoDTO dto = new StageInfoDTO();
        dto.setStageNumber(rs.getInt("stage_number"));
        dto.setStageName(rs.getString("stage_name"));
        dto.setStatus(StageStatus.valueOf(rs.getString("status")));
        dto.setAssignee(rs.getString("assignee"));
        dto.setStartTime(toLocalDateTime(rs.getTimestamp("start_time")));
        dto.setCompletionTime(toLocalDateTime(rs.getTimestamp("completion_time")));
        dto.setDurationInMillis(rs.getObject("duration_in_millis") != null
                ? rs.getLong("duration_in_millis")
                : null);
        dto.setTaskId(rs.getString("task_id"));
        dto.setComments(rs.getString("comments"));
        return dto;
    }

    private LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }

    private ProcessMetricsDTO calculateMetrics(ProcessStateDTO state) {
        ProcessMetricsDTO metrics = new ProcessMetricsDTO();
        List<StageInfoDTO> stages = state.getStages();

        int completed = 0;
        int pending = 0;
        long totalDuration = 0;
        long maxDuration = 0;
        String bottleneck = "N/A";

        for (StageInfoDTO stage : stages) {
            if (stage.getStatus() == StageStatus.COMPLETED || stage.getStatus() == StageStatus.REJECTED) {
                completed++;
                if (stage.getDurationInMillis() != null) {
                    totalDuration += stage.getDurationInMillis();
                    if (stage.getDurationInMillis() > maxDuration) {
                        maxDuration = stage.getDurationInMillis();
                        bottleneck = stage.getStageName();
                    }
                }
            } else if (stage.getStatus() == StageStatus.PENDING) {
                pending++;
            }
        }

        metrics.setCompletedStages(completed);
        metrics.setPendingStages(pending);
        metrics.setTotalDurationInMillis(totalDuration);
        metrics.setCompletionPercentage(Math.round(completed / 6.0 * 100.0 * 100.0) / 100.0);
        metrics.setBottleneckStage(bottleneck);
        return metrics;
    }
}
