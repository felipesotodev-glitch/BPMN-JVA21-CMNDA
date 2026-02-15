-- ============================================================================
-- FIX: Collation mismatch on Railway MySQL
-- Problem: DB default is utf8mb4_0900_ai_ci but tables use utf8mb4_unicode_ci
-- SP parameters inherit DB default collation, causing:
--   "Illegal mix of collations (utf8mb4_unicode_ci,IMPLICIT) and 
--    (utf8mb4_0900_ai_ci,IMPLICIT) for operation '='"
-- Fix: Alter DB default collation + recreate all SPs
-- ============================================================================

-- Step 1: Fix database default collation
ALTER DATABASE bpmn_approval CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Step 2: Recreate all stored procedures (so params inherit utf8mb4_unicode_ci)
-- IMPORTANT: Use DELIMITER so ; inside BEGIN...END is not treated as statement end

-- ---- SP 1: sp_process_get_state ----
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

-- ---- SP 2: sp_process_list_active ----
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

-- ---- SP 3: sp_process_save_state ----
DROP PROCEDURE IF EXISTS sp_process_save_state;

DELIMITER //
CREATE PROCEDURE sp_process_save_state(
    IN p_process_instance_id VARCHAR(64),
    IN p_process_definition_key VARCHAR(64),
    IN p_business_key VARCHAR(100),
    IN p_additional_data TEXT,
    IN p_status VARCHAR(20),
    IN p_current_stage INT,
    IN p_start_time DATETIME,
    IN p_end_time DATETIME
)
BEGIN
    INSERT INTO process_state (
        process_instance_id, process_definition_key, business_key,
        additional_data, status, current_stage, start_time, end_time
    ) VALUES (
        p_process_instance_id, p_process_definition_key, p_business_key,
        p_additional_data, p_status, p_current_stage, p_start_time, p_end_time
    )
    ON DUPLICATE KEY UPDATE
        status = p_status,
        current_stage = p_current_stage,
        additional_data = COALESCE(p_additional_data, additional_data),
        end_time = p_end_time;
END //
DELIMITER ;

-- ---- SP 4: sp_stage_update ----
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

-- ---- SP 5: sp_dashboard_summary ----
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

-- ---- SP 6: sp_task_list_pending ----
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

-- Step 3: Verify
SELECT DEFAULT_CHARACTER_SET_NAME, DEFAULT_COLLATION_NAME 
FROM INFORMATION_SCHEMA.SCHEMATA 
WHERE SCHEMA_NAME = 'bpmn_approval';
