-- ============================================================================
-- BPMN Approval System - Schema para Railway
-- Base de datos: railway (nombre por defecto de Railway MySQL)
-- Ejecutar desde: Railway Dashboard > MySQL Service > Data tab > Query
-- Ultima actualizacion: 2026-02-15
-- ============================================================================

-- Railway usa la base de datos 'railway' por defecto
USE railway;

-- ----------------------------------------------------------------------------
-- 1. TABLAS DEL PROYECTO
-- ----------------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS process_state (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    process_instance_id     VARCHAR(64)  NOT NULL UNIQUE,
    process_definition_key  VARCHAR(64)  NOT NULL,
    business_key            VARCHAR(100) NOT NULL,
    additional_data         TEXT         NULL,
    status                  ENUM('INITIATED','IN_PROGRESS','COMPLETED','REJECTED','CANCELLED') NOT NULL,
    current_stage           INT          NOT NULL DEFAULT 1,
    start_time              DATETIME     NOT NULL,
    end_time                DATETIME     NULL,
    created_at              TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_status (status),
    INDEX idx_business_key (business_key),
    INDEX idx_current_stage (current_stage)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS stage_info (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    process_instance_id     VARCHAR(64)  NOT NULL,
    stage_number            INT          NOT NULL,
    stage_name              VARCHAR(100) NOT NULL,
    status                  ENUM('PENDING','IN_PROGRESS','COMPLETED','REJECTED','SKIPPED') NOT NULL DEFAULT 'PENDING',
    assignee                VARCHAR(64)  NULL,
    start_time              DATETIME     NULL,
    completion_time         DATETIME     NULL,
    duration_in_millis      BIGINT       NULL,
    task_id                 VARCHAR(64)  NULL,
    comments                TEXT         NULL,
    created_at              TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT fk_stage_process FOREIGN KEY (process_instance_id)
        REFERENCES process_state(process_instance_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    UNIQUE KEY uk_process_stage (process_instance_id, stage_number),
    INDEX idx_stage_status (status),
    INDEX idx_stage_assignee (assignee)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ----------------------------------------------------------------------------
-- 2. STORED PROCEDURES
-- (Railway Query tab no soporta DELIMITER, ejecutar uno por uno)
-- ----------------------------------------------------------------------------
