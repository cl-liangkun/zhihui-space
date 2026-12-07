-- ============================================================
-- 智汇空间 → 校园科创实训资产调度平台 · 数据库扩展（批1）
-- 增量扩展，不动既有数据
-- ============================================================

-- 1) 用户表：加 实名 / 班级 / 学号（角色 role 列是 varchar，新增 CLUB 社团值无需改列）
ALTER TABLE `user`
    ADD COLUMN real_name  VARCHAR(20) NOT NULL DEFAULT '' AFTER nickname,
    ADD COLUMN class_name VARCHAR(50) NOT NULL DEFAULT '' AFTER real_name,
    ADD COLUMN student_no VARCHAR(20) NOT NULL DEFAULT '' AFTER class_name;

-- 2) 预约表：加 用途 / 人数 / 科创项目名
ALTER TABLE reservation
    ADD COLUMN purpose      VARCHAR(200) NOT NULL DEFAULT '' AFTER slot_id,
    ADD COLUMN attendees    INT          NOT NULL DEFAULT 0  AFTER purpose,
    ADD COLUMN project_name VARCHAR(100) NOT NULL DEFAULT '' AFTER attendees;

-- 3) 实训设备表
CREATE TABLE device (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(64)  NOT NULL COMMENT '设备名称',
    code        VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '设备编号',
    type        VARCHAR(32)  NOT NULL DEFAULT '' COMMENT '电脑/开发板/传感器/实训套件',
    quantity    INT          NOT NULL DEFAULT 0 COMMENT '总数量',
    available   INT          NOT NULL DEFAULT 0 COMMENT '可借数量',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常 2维修',
    description VARCHAR(300) NOT NULL DEFAULT '',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '实训设备表';

-- 4) 设备申领 / 借还表
CREATE TABLE device_apply (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id      BIGINT      NOT NULL,
    device_id    BIGINT      NOT NULL,
    venue_id     BIGINT      DEFAULT NULL COMMENT '关联场地(可空)',
    quantity     INT         NOT NULL DEFAULT 1,
    reason       VARCHAR(200) NOT NULL DEFAULT '' COMMENT '申领用途',
    status       VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING待审/APPROVED通过/REJECTED拒绝/RETURNED已归还/CANCELED取消',
    damage_note  VARCHAR(200) NOT NULL DEFAULT '' COMMENT '归还损耗/报修说明',
    auditor_id   BIGINT      DEFAULT NULL,
    audit_time   DATETIME    DEFAULT NULL,
    return_time  DATETIME    DEFAULT NULL,
    create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_apply_user (user_id),
    KEY idx_apply_device (device_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '设备申领/借还表';

-- 5) 公告表
CREATE TABLE notice (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    title        VARCHAR(100)  NOT NULL,
    content      VARCHAR(1000) NOT NULL DEFAULT '',
    publisher_id BIGINT DEFAULT NULL,
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '公告表';

-- 6) 科创活动表
CREATE TABLE activity (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    title        VARCHAR(100)  NOT NULL,
    content      VARCHAR(1000) NOT NULL DEFAULT '',
    location     VARCHAR(128)  NOT NULL DEFAULT '',
    start_time   DATETIME DEFAULT NULL,
    publisher_id BIGINT DEFAULT NULL,
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '科创活动表';

-- 初始设备数据
INSERT INTO device (name, code, type, quantity, available, status, description) VALUES
('高性能工作站', 'PC-001', '电脑', 10, 10, 1, '用于深度学习 / 建模实训'),
('Arduino 开发板', 'DEV-101', '开发板', 30, 30, 1, '物联网 / 单片机实训套件'),
('温湿度传感器', 'SEN-201', '传感器', 50, 50, 1, '环境监测实验用'),
('树莓派 4B', 'DEV-102', '开发板', 15, 15, 1, '边缘计算 / 嵌入式实训'),
('3D 打印实训套件', 'KIT-301', '实训套件', 5, 5, 1, '增材制造实训');

-- 初始公告
INSERT INTO notice (title, content) VALUES
('科创实训平台上线', '智汇空间 · 科创实训资产调度平台正式上线，欢迎预约场馆与申领设备。'),
('设备借用须知', '借用实训设备请按时归还，损坏需登记报修。');

-- 初始科创活动
INSERT INTO activity (title, content, location, start_time) VALUES
('大学生创新创业训练计划宣讲会', '介绍大创项目申报流程与选题方向。', '学术报告厅A', '2026-12-15 14:00:00'),
('AI 实训工作坊', '基于树莓派的边缘 AI 入门实操。', '计算机实验室301', '2026-12-20 19:00:00');