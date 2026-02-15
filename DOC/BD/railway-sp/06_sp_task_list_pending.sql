-- SP: sp_task_list_pending
-- Ejecutar en Railway Dashboard > MySQL > Data > Query
DROP PROCEDURE IF EXISTS sp_task_list_pending;

DELIMITER //
CREATE PROCEDURE sp_task_list_pending()
BEGIN
    SELECT
        si.task_id,
        si.process_instance_id,
        ps.business_key,
        ps.additional_data,
        si.stage_number,
        si.stage_name,
        si.assignee,
        si.start_time
    FROM stage_info si
    INNER JOIN process_state ps ON ps.process_instance_id = si.process_instance_id
    WHERE si.status = 'IN_PROGRESS'
      AND si.stage_number IN (2, 3, 5)
    ORDER BY si.start_time ASC;
END //
DELIMITER ;
