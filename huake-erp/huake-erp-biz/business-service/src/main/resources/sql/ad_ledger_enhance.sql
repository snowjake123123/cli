-- ========================================================
-- 广告台账增强：为素材明细表补充实际执行日期与资源状态字段
-- 用于台账页可编辑（实际开始/结束日期、备注）及月均摊、状态联动计算
-- @author 苗朝府
-- @since 2026-07-30
-- ========================================================

-- 广告素材表新增字段：实际开始日期、实际结束日期、资源执行状态
ALTER TABLE `marketing_ad_material`
    ADD COLUMN `actual_start_date` DATE DEFAULT NULL COMMENT '实际开始日期（台账可编辑，填写后资源状态变为执行中）' AFTER `plan_end_date`,
    ADD COLUMN `actual_end_date`   DATE DEFAULT NULL COMMENT '实际结束日期（台账可编辑，填写后资源状态变为已完成）' AFTER `actual_start_date`,
    ADD COLUMN `resource_status`   TINYINT(1) NOT NULL DEFAULT 0 COMMENT '资源状态：0-未开始，1-执行中，2-已完成（由实际开始/结束日期联动）' AFTER `actual_end_date`;

-- 为资源状态查询添加索引
ALTER TABLE `marketing_ad_material` ADD INDEX `idx_resource_status` (`resource_status`);
