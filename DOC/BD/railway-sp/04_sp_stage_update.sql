-- SP: sp_stage_update
-- Ejecutar en Railway Dashboard > MySQL > Data > Query
DROP PROCEDURE IF EXISTS sp_stage_update;

DELIMITER //
CREATE PROCEDURE sp_stage_update(
    IN p_process_instance_id VARCHAR(64),
    IN p_stage_number INT,
    IN p_stage_name VARCHAR(100),
    IN p_status VARCHAR(20),
    IN p_assignee VARCHAR(64),
    IN p_task_id VARCHAR(64),
    IN p_comments VARCHAR(500)
)
BEGIN
    INSERT INTO stage_info (
        process_instance_id, stage_number, stage_name,
        status, assignee, task_id, comments,
        start_time
    ) VALUES (
        p_process_instance_id, p_stage_number, p_stage_name,
        p_status, p_assignee, p_task_id, p_comments,
        CASE WHEN p_status = 'IN_PROGRESS' THEN NOW() ELSE NULL END
    )
    ON DUPLICATE KEY UPDATE
        status = p_status,
        assignee = COALESCE(p_assignee, assignee),
        task_id = COALESCE(p_task_id, task_id),
        comments = COALESCE(p_comments, comments),
        start_time = CASE
            WHEN p_status = 'IN_PROGRESS' AND start_time IS NULL THEN NOW()
            ELSE start_time
        END,
        completion_time = CASE
            WHEN p_status IN ('COMPLETED', 'REJECTED', 'SKIPPED') THEN NOW()
            ELSE completion_time
        END,
        duration_in_millis = CASE
            WHEN p_status IN ('COMPLETED', 'REJECTED', 'SKIPPED') AND start_time IS NOT NULL
                THEN TIMESTAMPDIFF(SECOND, start_time, NOW()) * 1000
            ELSE duration_in_millis
        END;
END //
DELIMITER ;
