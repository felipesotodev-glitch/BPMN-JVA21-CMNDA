-- SP: sp_dashboard_summary
-- Ejecutar en Railway Dashboard > MySQL > Data > Query
DROP PROCEDURE IF EXISTS sp_dashboard_summary;

DELIMITER //
CREATE PROCEDURE sp_dashboard_summary()
BEGIN
    SELECT
        COUNT(*) AS total_processes,
        SUM(CASE WHEN status IN ('INITIATED','IN_PROGRESS') THEN 1 ELSE 0 END) AS active_count,
        SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed_count,
        SUM(CASE WHEN status = 'REJECTED' THEN 1 ELSE 0 END) AS rejected_count,
        SUM(CASE WHEN status = 'CANCELLED' THEN 1 ELSE 0 END) AS cancelled_count
    FROM process_state;

    SELECT COUNT(*) AS pending_tasks
    FROM stage_info
    WHERE status = 'IN_PROGRESS'
      AND stage_number IN (2, 3, 5);

    SELECT
        current_stage,
        COUNT(*) AS process_count
    FROM process_state
    WHERE status IN ('INITIATED', 'IN_PROGRESS')
    GROUP BY current_stage
    ORDER BY current_stage;

    SELECT
        ps.process_instance_id,
        ps.business_key,
        ps.status,
        ps.current_stage,
        ps.start_time,
        ps.end_time
    FROM process_state ps
    ORDER BY ps.created_at DESC
    LIMIT 10;
END //
DELIMITER ;
