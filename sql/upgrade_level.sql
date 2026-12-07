-- ============================================================
-- 场馆资源分级升级脚本（V1 增补）
-- venue 增加 level 重要程度：1 普通 / 2 重要 / 3 核心
-- ============================================================
ALTER TABLE venue ADD COLUMN level TINYINT NOT NULL DEFAULT 1 COMMENT '1普通 2重要 3核心' AFTER type;

UPDATE venue SET level = 3 WHERE name IN ('学术报告厅A', '体育馆主馆');
UPDATE venue SET level = 2 WHERE name IN ('计算机实验室301', '多媒体教室201', '学生活动中心多功能厅');

INSERT INTO venue (name, type, location, capacity, description, level) VALUES
('普通教室101', '教室', '教学楼1楼', 50, '标准教室，适合自习与小组讨论', 1),
('室外篮球场', '体育场', '东区运动场', 30, '露天篮球场，免费开放', 1);