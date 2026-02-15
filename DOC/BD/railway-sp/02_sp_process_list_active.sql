-- SP: sp_process_list_active
-- Ejecutar en Railway Dashboard > MySQL > Data > Query
DROP PROCEDURE IF EXISTS sp_process_list_active;

DELIMITER //
CREATE PROCEDURE sp_process_list_active()
BEGIN
    SELECT
        ps.process_instance_id,
        ps.process_definition_key,
        ps.business_key,
        ps.additional_data,
        ps.status,
        ps.current_stage,
        ps.start_time,
        ps.end_time,
        (SELECT COUNT(*) FROM stage_info si
         WHERE si.process_instance_id = ps.process_instance_id
           AND si.status = 'COMPLETED') AS completed_stages,
        (SELECT COUNT(*) FROM stage_info si
         WHERE si.process_instance_id = ps.process_instance_id
           AND si.status = 'PENDING') AS pending_stages
    FROM process_state ps
    WHERE ps.status IN ('INITIATED', 'IN_PROGRESS')
    ORDER BY ps.start_time DESC;
END //
DELIMITER ;
