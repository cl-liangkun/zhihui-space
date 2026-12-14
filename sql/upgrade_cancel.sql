-- ============================================================
-- 增量脚本：取消预约 / 取消申领的原因留痕
-- 说明：MySQL 8.0 不支持 ADD COLUMN IF NOT EXISTS，重复执行会报
--      Duplicate column name，部署脚本用 --force 忽略该错误。
-- ============================================================
ALTER TABLE reservation
  ADD COLUMN cancel_reason VARCHAR(200) NOT NULL DEFAULT '' COMMENT '取消原因' AFTER reject_reason;

ALTER TABLE device_apply
  ADD COLUMN cancel_reason VARCHAR(200) NOT NULL DEFAULT '' COMMENT '取消原因' AFTER damage_note;