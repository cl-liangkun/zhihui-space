-- ============================================================
-- 智汇空间 · 增量补齐脚本（服务器部署用）
-- 补：用户实名列 / 预约扩展列 / 通知表 / 活动报名表 / 设备报修表 / 管理员账号
-- 仅首次部署执行（deploy.sh 会控制只跑一次）
-- ============================================================
USE zhihui_space;

-- 用户实名信息
ALTER TABLE `user`
    ADD COLUMN real_name  VARCHAR(20) NOT NULL DEFAULT '' AFTER nickname,
    ADD COLUMN class_name VARCHAR(50) NOT NULL DEFAULT '' AFTER real_name,
    ADD COLUMN student_no VARCHAR(20) NOT NULL DEFAULT '' AFTER class_name;

-- 预约扩展：用途/人数/科创项目名/驳回理由
ALTER TABLE reservation
    ADD COLUMN purpose       VARCHAR(200) NOT NULL DEFAULT '' AFTER slot_id,
    ADD COLUMN attendees     INT          NOT NULL DEFAULT 0  AFTER purpose,
    ADD COLUMN project_name  VARCHAR(100) NOT NULL DEFAULT '' AFTER attendees,
    ADD COLUMN reject_reason VARCHAR(200) NOT NULL DEFAULT '' AFTER audit_time;

-- 站内通知表
CREATE TABLE IF NOT EXISTS notification (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    title       VARCHAR(100) NOT NULL,
    content     VARCHAR(500) NOT NULL DEFAULT '',
    is_read     TINYINT      NOT NULL DEFAULT 0,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_notice_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '站内通知';

-- 活动报名表
CREATE TABLE IF NOT EXISTS activity_signup (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    activity_id BIGINT   NOT NULL,
    user_id     BIGINT   NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_act_user (activity_id, user_id),
    KEY idx_act (activity_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '活动报名';

-- 设备报修表
CREATE TABLE IF NOT EXISTS device_repair (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    device_id   BIGINT       NOT NULL,
    reason      VARCHAR(200) NOT NULL DEFAULT '',
    status      VARCHAR(16)  NOT NULL DEFAULT 'PENDING',
    handler_id  BIGINT       DEFAULT NULL,
    fix_time    DATETIME     DEFAULT NULL,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_repair_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '设备报修';

-- 管理员账号：testuser / 123456（BCrypt 加密）
INSERT INTO `user` (username, password, nickname, role, status, create_time) VALUES
('testuser', '$2a$10$HgM1sb9aDlyEmGG2msVvgOTXIeByFlvYuEM1AA5a44nikT0paAFsK', '管理员', 'ADMIN', 1, NOW());