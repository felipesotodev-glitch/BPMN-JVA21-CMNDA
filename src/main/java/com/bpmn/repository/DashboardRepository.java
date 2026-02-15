package com.bpmn.repository;

import com.bpmn.model.DashboardSummaryDTO;
import com.bpmn.model.ProcessStateDTO;
import com.bpmn.model.ProcessStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.SimpleJdbcCall;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class DashboardRepository {

    private final JdbcTemplate jdbcTemplate;

    public DashboardRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Obtener resumen del dashboard via sp_dashboard_summary.
     * El SP retorna 4 result sets: KPIs, pending_tasks, stage_distribution,
     * recent_processes.
     */
    public DashboardSummaryDTO getDashboardSummary() {
        SimpleJdbcCall call = new SimpleJdbcCall(jdbcTemplate)
                .withCatalogName("bpmn_approval")
                .withProcedureName("sp_dashboard_summary")
                .returningResultSet("kpis", (rs, rowNum) -> {
                    Map<String, Object> kpi = new HashMap<>();
                    kpi.put("totalProcesses", rs.getLong("total_processes"));
                    kpi.put("activeCount", rs.getLong("active_count"));
                    kpi.put("completedCount", rs.getLong("completed_count"));
                    kpi.put("rejectedCount", rs.getLong("rejected_count"));
                    kpi.put("cancelledCount", rs.getLong("cancelled_count"));
                    return kpi;
                })
                .returningResultSet("pendingTasks", (rs, rowNum) -> {
                    Map<String, Object> pt = new HashMap<>();
                    pt.put("pendingTasks", rs.getLong("pending_tasks"));
                    return pt;
                })
                .returningResultSet("stageDistribution", (rs, rowNum) -> {
                    Map<String, Object> sd = new HashMap<>();
                    sd.put("currentStage", rs.getInt("current_stage"));
                    sd.put("processCount", rs.getLong("process_count"));
                    return sd;
                })
                .returningResultSet("recentProcesses", (rs, rowNum) -> {
                    ProcessStateDTO dto = new ProcessStateDTO();
                    dto.setProcessInstanceId(rs.getString("process_instance_id"));
                    dto.setBusinessKey(rs.getString("business_key"));
                    dto.setStatus(ProcessStatus.valueOf(rs.getString("status")));
                    dto.setCurrentStage(rs.getInt("current_stage"));
                    dto.setStartTime(toLocalDateTime(rs.getTimestamp("start_time")));
                    dto.setEndTime(toLocalDateTime(rs.getTimestamp("end_time")));
                    return dto;
                });

        Map<String, Object> result = call.execute();

        DashboardSummaryDTO summary = new DashboardSummaryDTO();

        // KPIs
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> kpis = (List<Map<String, Object>>) result.get("kpis");
        if (kpis != null && !kpis.isEmpty()) {
            Map<String, Object> kpi = kpis.get(0);
            summary.setTotalProcesses((Long) kpi.get("totalProcesses"));
            summary.setActiveCount((Long) kpi.get("activeCount"));
            summary.setCompletedCount((Long) kpi.get("completedCount"));
            summary.setRejectedCount((Long) kpi.get("rejectedCount"));
            summary.setCancelledCount((Long) kpi.get("cancelledCount"));
        }

        // Pending tasks
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> pendingTasks = (List<Map<String, Object>>) result.get("pendingTasks");
        if (pendingTasks != null && !pendingTasks.isEmpty()) {
            summary.setPendingTasks((Long) pendingTasks.get(0).get("pendingTasks"));
        }

        // Stage distribution
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> stageDistribution = (List<Map<String, Object>>) result.get("stageDistribution");
        summary.setStageDistribution(stageDistribution != null ? stageDistribution : new ArrayList<>());

        // Recent processes
        @SuppressWarnings("unchecked")
        List<ProcessStateDTO> recentProcesses = (List<ProcessStateDTO>) result.get("recentProcesses");
        summary.setRecentProcesses(recentProcesses != null ? recentProcesses : new ArrayList<>());

        return summary;
    }

    private LocalDateTime toLocalDateTime(Timestamp ts) {
        return ts != null ? ts.toLocalDateTime() : null;
    }
}
