-- ============================================================
-- 消费台账 apply_id 可空化 + 唯一索引维度调整
-- 原因：消费台账是「渠道 x 月份」的月度聚合记录，不绑定单笔广告申请。
--       原 DDL 中 apply_id NOT NULL 且无 apply_id 入参，新增记录时 INSERT 缺失该列报错；
--       原唯一索引 uk_ten_apply_year_month(tenant,apply_id,year,month) 也会因多渠道同月 apply_id 相同而误撞。
-- 执行前提：marketing_ad_consumption 表已存在（见 ad_management_ddl.sql）
-- 幂等：各项先判断再执行
-- ============================================================

-- 1. apply_id 改为可空
ALTER TABLE `marketing_ad_consumption`
    MODIFY COLUMN `apply_id` BIGINT(20) DEFAULT NULL COMMENT '关联广告申请ID（消费台账为渠道月度聚合，可为空）';

-- 2. 删除原唯一索引，重建为渠道维度（tenant, channel_id, year, month）
SET @idx_exists = (SELECT COUNT(1) FROM information_schema.STATISTICS
                   WHERE table_schema = DATABASE() AND table_name = 'marketing_ad_consumption'
                     AND index_name = 'uk_ten_apply_year_month');
SET @sql_drop = IF(@idx_exists > 0, 'ALTER TABLE `marketing_ad_consumption` DROP INDEX `uk_ten_apply_year_month`', 'SELECT 1');
PREPARE stmt_drop FROM @sql_drop;
EXECUTE stmt_drop;
DEALLOCATE PREPARE stmt_drop;

SET @idx_new = (SELECT COUNT(1) FROM information_schema.STATISTICS
                WHERE table_schema = DATABASE() AND table_name = 'marketing_ad_consumption'
                  AND index_name = 'uk_ten_channel_year_month');
SET @sql_add = IF(@idx_new = 0,
                  'ALTER TABLE `marketing_ad_consumption` ADD UNIQUE INDEX `uk_ten_channel_year_month` (`tenant_id` ASC, `channel_id` ASC, `stat_year` ASC, `stat_month` ASC) USING BTREE COMMENT ''租户渠道年月唯一索引（消费台账按渠道月度聚合）''',
                  'SELECT 1');
PREPARE stmt_add FROM @sql_add;
EXECUTE stmt_add;
DEALLOCATE PREPARE stmt_add;
