-- =============================================
-- 广告消费台账：新增询盘量字段
-- 执行时机：部署时执行一次
-- =============================================

-- 新增询盘量字段（在 clicks 之后）
ALTER TABLE `marketing_ad_consumption`
  ADD COLUMN `inquiry_count` INT(11) DEFAULT 0 COMMENT '询盘量' AFTER `clicks`;
