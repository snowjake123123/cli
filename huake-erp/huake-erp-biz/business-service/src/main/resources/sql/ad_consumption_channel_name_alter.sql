-- =============================================================
-- 消费台账表 marketing_ad_consumption 渠道关联方式调整脚本
-- 背景：渠道现取自客户来源辅助资料（仅有名称字符串），marketing_ad_channel 预置表无法覆盖所有渠道，
--       导致 marketing_ad_apply.channel_id 可能为空，进而消费台账按 channel_id 关联失败。
-- 方案：新增 channel_name 列作为主关联字段，channel_id 改为可空（历史兼容）。
-- =============================================================

-- 1. 新增 channel_name 列
ALTER TABLE `marketing_ad_consumption`
    ADD COLUMN `channel_name` VARCHAR(100) DEFAULT NULL COMMENT '渠道名称（现以渠道名称作为主关联字段，取自客户来源辅助资料）'
    AFTER `channel_id`;

-- 2. 回填已有数据的 channel_name（从 marketing_ad_apply.channel_name 按 channel_id 补全）
UPDATE `marketing_ad_consumption` c
    INNER JOIN `marketing_ad_apply` a ON c.channel_id = a.channel_id
SET c.channel_name = a.channel_name
WHERE c.channel_name IS NULL AND a.channel_name IS NOT NULL;

-- 3. channel_id 改为可空（历史兼容，渠道现以 channel_name 为主）
ALTER TABLE `marketing_ad_consumption`
    MODIFY COLUMN `channel_id` BIGINT(20) DEFAULT NULL COMMENT '渠道ID（历史兼容，可能为空）';

-- 4. 删除旧唯一索引（名称可能为 uk_ten_channel_year_month 或 uk_ten_channel_shop_year_month）
--    4.1 尝试删除 uk_ten_channel_shop_year_month（若存在）
ALTER TABLE `marketing_ad_consumption` DROP INDEX `uk_ten_channel_shop_year_month`;
--    4.2 尝试删除 uk_ten_channel_year_month（若存在，早期版本）
ALTER TABLE `marketing_ad_consumption` DROP INDEX `uk_ten_channel_year_month`;

-- 5. 新建以 channel_name 为主关联的唯一索引
--    注：shop_account_id 可能为 NULL，MySQL 中 NULL 在唯一索引中不参与唯一性判定
ALTER TABLE `marketing_ad_consumption`
    ADD UNIQUE INDEX `uk_ten_channel_shop_year_month`
        (`tenant_id`, `channel_name`, `shop_account_id`, `stat_year`, `stat_month`)
        USING BTREE COMMENT '租户渠道(名称)+店铺+年月唯一索引';

-- 6. 新增 channel_name 普通索引（列表查询/均摊汇总按渠道名称过滤）
ALTER TABLE `marketing_ad_consumption`
    ADD INDEX `idx_channel_name` (`channel_name`);

-- =============================================================
-- 校验
-- =============================================================
-- DESC marketing_ad_consumption;
-- 应看到 channel_name 字段，且 channel_id 允许 NULL
