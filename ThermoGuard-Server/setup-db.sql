-- =============================================
-- ThermoGuard 数据库初始化脚本 v2.0
-- 支持用户账号隔离同步
-- =============================================

CREATE DATABASE IF NOT EXISTS thermoguard
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE thermoguard;

-- -------------------------------------
-- 1. 用户表（先建，被其它表引用）
-- -------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  DEFAULT 'user',
    created_at    BIGINT NOT NULL
) ENGINE=InnoDB;

-- 默认管理员 (密码 admin123，服务端 bcrypt 加密)
-- 由服务端启动时自动创建，这里注释仅作参考
-- INSERT INTO users (username, password_hash, role, created_at) VALUES
--   ('admin', '$2a$10$...', 'admin', UNIX_TIMESTAMP() * 1000);

-- -------------------------------------
-- 2. 传感器配置表
-- -------------------------------------
CREATE TABLE IF NOT EXISTS sensor_config (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    user_id     INT NOT NULL DEFAULT 0,
    sensor_name VARCHAR(50)  NOT NULL,
    location    VARCHAR(50),
    device_mac  VARCHAR(30),
    high_threshold DOUBLE DEFAULT 35.0  COMMENT '高温告警阈值',
    low_threshold  DOUBLE DEFAULT 5.0   COMMENT '低温告警阈值',
    is_active   TINYINT      DEFAULT 1  COMMENT '1=启用 0=停用',
    created_at  BIGINT       NOT NULL,
    INDEX idx_user (user_id)
) ENGINE=InnoDB;

-- -------------------------------------
-- 3. 温度记录表（核心数据表）
-- -------------------------------------
CREATE TABLE IF NOT EXISTS temperature_log (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    sensor_id      INT    NOT NULL,
    user_id        INT    NOT NULL DEFAULT 0,
    temperature    DOUBLE NOT NULL,
    humidity       DOUBLE         COMMENT '湿度百分比',
    battery_level  DOUBLE         COMMENT '电量百分比',
    signal_strength INT           COMMENT '信号强度 dBm',
    recorded_at    BIGINT NOT NULL,
    INDEX idx_sensor_time (sensor_id, recorded_at),
    INDEX idx_user_time (user_id, recorded_at),
    FOREIGN KEY (sensor_id) REFERENCES sensor_config(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- -------------------------------------
-- 4. 告警记录表
-- -------------------------------------
CREATE TABLE IF NOT EXISTS alert_log (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    sensor_id      INT    NOT NULL,
    user_id        INT    NOT NULL DEFAULT 0,
    alert_level    VARCHAR(20) NOT NULL COMMENT 'WARNING / CRITICAL / EMERGENCY',
    alert_type     VARCHAR(50) NOT NULL COMMENT '告警类型描述',
    current_temp   DOUBLE NOT NULL,
    threshold_temp DOUBLE NOT NULL,
    is_handled     TINYINT DEFAULT 0 COMMENT '0=未处理 1=已处理',
    handled_at     BIGINT,
    handled_by     VARCHAR(50),
    created_at     BIGINT NOT NULL,
    INDEX idx_alert_sensor (sensor_id, created_at),
    INDEX idx_alert_handled (is_handled, created_at),
    INDEX idx_user_alert (user_id, created_at),
    FOREIGN KEY (sensor_id) REFERENCES sensor_config(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- -------------------------------------
-- 5. 场景配置表（全局共享，不区分用户）
-- -------------------------------------
CREATE TABLE IF NOT EXISTS scenario_config (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    scenario_name VARCHAR(50)  NOT NULL COMMENT 'home/away/sleep/eco',
    display_name  VARCHAR(50)  NOT NULL COMMENT '回家/离家/睡眠/节能',
    high_threshold DOUBLE DEFAULT 35.0,
    low_threshold  DOUBLE DEFAULT 5.0,
    is_active     TINYINT DEFAULT 1,
    created_at    BIGINT NOT NULL
) ENGINE=InnoDB;

-- -------------------------------------
-- 6. 共享用户组表
-- -------------------------------------
CREATE TABLE IF NOT EXISTS shared_group (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    group_name    VARCHAR(50)  NOT NULL COMMENT '组名',
    invite_code   VARCHAR(20)  NOT NULL UNIQUE COMMENT '6位邀请码',
    created_by    INT          NOT NULL COMMENT '创建者 user_id',
    created_at    BIGINT       NOT NULL,
    INDEX idx_invite (invite_code)
) ENGINE=InnoDB;

-- -------------------------------------
-- 7. 用户组成员表
-- -------------------------------------
CREATE TABLE IF NOT EXISTS group_member (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    group_id      INT          NOT NULL,
    user_id       INT          NOT NULL,
    role          VARCHAR(20)  DEFAULT 'member' COMMENT 'owner/member',
    joined_at     BIGINT       NOT NULL,
    UNIQUE KEY uk_group_user (group_id, user_id),
    INDEX idx_user_group (user_id)
) ENGINE=InnoDB;

-- -------------------------------------
-- 8. 同步记录表（追踪每个客户端最后同步时间）
-- -------------------------------------
CREATE TABLE IF NOT EXISTS sync_record (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    user_id       INT          NOT NULL,
    device_id     VARCHAR(100) NOT NULL DEFAULT 'default',
    last_sync_at  BIGINT       NOT NULL DEFAULT 0 COMMENT '最后拉取时间',
    last_push_at  BIGINT       NOT NULL DEFAULT 0 COMMENT '最后推送时间',
    UNIQUE KEY uk_user_device (user_id, device_id)
) ENGINE=InnoDB;

-- -------------------------------------
-- 默认数据
-- -------------------------------------

-- 4 个场景模式（全局共享）
INSERT INTO scenario_config (scenario_name, display_name, high_threshold, low_threshold, created_at) VALUES
  ('home',  '回家', 35.0,  5.0,  UNIX_TIMESTAMP() * 1000),
  ('away',  '离家', 40.0, -10.0, UNIX_TIMESTAMP() * 1000),
  ('sleep', '睡眠', 28.0, 10.0,  UNIX_TIMESTAMP() * 1000),
  ('eco',   '节能', 38.0,  2.0,  UNIX_TIMESTAMP() * 1000);

-- 传感器和用户数据由服务端或 App 通过 API 创建
-- 不同用户的传感器通过 user_id 区分
-- App 调用 POST /api/sensors 时需要携带 JWT Token

SELECT '=== 数据库 thermoguard 初始化完成 ===' AS status;
SHOW TABLES;
