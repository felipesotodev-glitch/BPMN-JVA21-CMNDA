-- SP: sp_process_get_state
-- Ejecutar en Railway Dashboard > MySQL > Data > Query
DROP PROCEDURE IF EXISTS sp_process_get_state;

DELIMITER //
CREATE PROCEDURE sp_process_get_state(
    IN p_process_instance_id VARCHAR(64)
)
BEGIN
    SELECT
        ps.process_instance_id,
        ps.process_definition_key,
        ps.business_key,
        ps.additional_data,
        ps.status,
        ps.current_stage,
        ps.start_time,
        ps.end_time
    FROM process_state ps
    WHERE ps.process_instance_id = p_process_instance_id;

    SELECT
        si.stage_number,
        si.stage_name,
        si.status,
        si.assignee,
        si.start_time,
        si.completion_time,
        si.duration_in_millis,
        si.task_id,
        si.comments
    FROM stage_info si
    WHERE si.process_instance_id = p_process_instance_id
    ORDER BY si.stage_number;
END //
DELIMITER ;
