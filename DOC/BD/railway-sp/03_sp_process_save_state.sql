-- SP: sp_process_save_state
-- Ejecutar en Railway Dashboard > MySQL > Data > Query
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
