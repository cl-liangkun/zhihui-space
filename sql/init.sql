-- ============================================================
-- 智汇空间 V1 数据库初始化脚本
-- MySQL 8.0，库名 zhihui_space
-- ============================================================
DROP DATABASE IF EXISTS zhihui_space;
CREATE DATABASE zhihui_space DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE zhihui_space;

-- 用户表
CREATE TABLE `user` (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(32)  NOT NULL,
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密密码',
    nickname    VARCHAR(32)  NOT NULL DEFAULT '',
    role        VARCHAR(16)  NOT NULL DEFAULT 'USER' COMMENT 'USER / ADMIN',
    phone       VARCHAR(20)  DEFAULT '',
    email       VARCHAR(64)  DEFAULT '',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 正常 0 禁用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

-- 场馆表
CREATE TABLE venue (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(64)  NOT NULL COMMENT '场馆名称',
    type        VARCHAR(32)  NOT NULL COMMENT '教室 / 报告厅 / 体育馆 / 实验室',
    location    VARCHAR(128) NOT NULL COMMENT '所在位置',
    capacity    INT          NOT NULL DEFAULT 0 COMMENT '容纳人数',
    open_time   TIME         NOT NULL DEFAULT '08:00:00',
    close_time  TIME         NOT NULL DEFAULT '22:00:00',
    description VARCHAR(500) NOT NULL DEFAULT '',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 开放 0 关闭',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '场馆表';

-- 时段模板表
CREATE TABLE time_slot (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    name       VARCHAR(32) NOT NULL COMMENT '如 08:00-10:00',
    start_time TIME        NOT NULL,
    end_time   TIME        NOT NULL,
    sort       INT         NOT NULL DEFAULT 0
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '时段模板表';

-- 预约表
CREATE TABLE reservation (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id      BIGINT      NOT NULL,
    venue_id     BIGINT      NOT NULL,
    reserve_date DATE        NOT NULL,
    slot_id      BIGINT      NOT NULL,
    status       VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING 待审 / APPROVED 通过 / REJECTED 拒绝 / CANCELED 取消 / CHECKED 已签到',
    qr_token     VARCHAR(64) DEFAULT '',
    auditor_id   BIGINT      DEFAULT NULL,
    audit_time   DATETIME    DEFAULT NULL,
    create_time  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_res_user (user_id),
    KEY idx_res_venue_date (venue_id, reserve_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '预约表';

-- 初始场馆数据
INSERT INTO venue (name, type, location, capacity, description) VALUES
('学术报告厅A', '报告厅', '图书馆1楼', 200, '配备大屏投影与音响，适合讲座、报告'),
('体育馆主馆', '体育馆', '体育中心', 500, '标准篮球场地，可承办比赛与大型活动'),
('计算机实验室301', '实验室', '实验楼3楼', 60, '高配电脑 60 台，适合上机实验'),
('多媒体教室201', '教室', '教学楼2楼', 80, '多媒体教学设备齐全'),
('学生活动中心多功能厅', '报告厅', '活动中心2楼', 150, '可灵活布置，适合社团活动');

-- 初始时段模板
INSERT INTO time_slot (name, start_time, end_time, sort) VALUES
('08:00-10:00', '08:00:00', '10:00:00', 1),
('10:00-12:00', '10:00:00', '12:00:00', 2),
('14:00-16:00', '14:00:00', '16:00:00', 3),
('16:00-18:00', '16:00:00', '18:00:00', 4),
('19:00-21:00', '19:00:00', '21:00:00', 5);