package com.bpmn.repository;

import com.bpmn.model.TaskInfoDTO;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class TaskRepository {

    private final JdbcTemplate jdbcTemplate;

    public TaskRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Listar tareas pendientes de completar via sp_task_list_pending.
     */
    public List<TaskInfoDTO> listPendingTasks() {
        SimpleJdbcCall call = new SimpleJdbcCall(jdbcTemplate)
                .withCatalogName("bpmn_approval")
                .withProcedureName("sp_task_list_pending")
                .returningResultSet("tasks", (rs, rowNum) -> {
                    TaskInfoDTO dto = new TaskInfoDTO();
                    dto.setTaskId(rs.getString("task_id"));
                    dto.setProcessInstanceId(rs.getString("process_instance_id"));
                    dto.setBusinessKey(rs.getString("business_key"));
                    dto.setAdditionalData(rs.getString("additional_data"));
                    dto.setStageNumber(rs.getInt("stage_number"));
                    dto.setStageName(rs.getString("stage_name"));
                    dto.setAssignee(rs.getString("assignee"));
                    dto.setStartTime(toLocalDateTime(rs.getTimestamp("start_time")));
                    return dto;
                });

        Map<String, Object> result = call.execute();

        @SuppressWarnings("unchecked")
        List<TaskInfoDTO> tasks = (List<TaskInfoDTO>) result.get("tasks");
        return tasks != null ? tasks : new ArrayList<>();
    }

    private LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }
}
