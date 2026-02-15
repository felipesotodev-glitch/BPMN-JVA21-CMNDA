package com.bpmn.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.stereotype.Repository;

import java.util.Map;

@Repository
public class StageRepository {

    private final JdbcTemplate jdbcTemplate;

    public StageRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Actualizar estado de una etapa especifica via sp_stage_update.
     */
    public void updateStage(String processInstanceId, int stageNumber, String stageName,
            String status, String assignee, String taskId, String comments) {
        SimpleJdbcCall call = new SimpleJdbcCall(jdbcTemplate)
                .withCatalogName("bpmn_approval")
                .withProcedureName("sp_stage_update");

        call.execute(new MapSqlParameterSource()
                .addValue("p_process_instance_id", processInstanceId)
                .addValue("p_stage_number", stageNumber)
                .addValue("p_stage_name", stageName)
                .addValue("p_status", status)
                .addValue("p_assignee", assignee)
                .addValue("p_task_id", taskId)
                .addValue("p_comments", comments));
    }

    /**
     * Inicializar las 6 etapas de un nuevo proceso.
     */
    public void initializeStages(String processInstanceId) {
        String[][] stages = {
                { "1", "Validacion Automatica" },
                { "2", "Revision Inicial" },
                { "3", "Aprobacion Supervisor" },
                { "4", "Validacion Tecnica" },
                { "5", "Aprobacion Gerencia" },
                { "6", "Registro Final" }
        };

        for (String[] stage : stages) {
            updateStage(processInstanceId,
                    Integer.parseInt(stage[0]),
                    stage[1],
                    "PENDING",
                    null, null, null);
        }
    }
}
