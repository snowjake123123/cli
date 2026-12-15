-- =============================================================
-- 消费台账表 marketing_ad_consumption 补字段脚本
-- 新增字段：shop_account_id / new_lead_count / new_contact_count
-- 适配需求 4.3 消费台账：同渠道多店铺独立统计 + 新增线索/联系人持久化
-- =============================================================

-- 1. 店铺账号ID（同渠道多店铺时区分数据）
ALTER TABLE `marketing_ad_consumption`
    ADD COLUMN `shop_account_id` VARCHAR(100) DEFAULT NULL COMMENT '店铺账号ID（同渠道多店铺时区分数据）'
    AFTER `channel_id`;

-- 2. 新增线索数（实时统计，支持修改）
ALTER TABLE `marketing_ad_consumption`
    ADD COLUMN `new_lead_count` INT(11) DEFAULT 0 COMMENT '新增线索数'
    AFTER `new_customer_count`;

-- 3. 新增联系人数（实时统计，支持修改）
ALTER TABLE `marketing_ad_consumption`
    ADD COLUMN `new_contact_count` INT(11) DEFAULT 0 COMMENT '新增联系人数'
    AFTER `new_lead_count`;

-- =============================================================
-- 索引调整：原唯一索引 uk_ten_channel_year_month 未包含 shop_account_id
-- 同渠道多店铺场景下会冲突，需替换为包含 shop_account_id 的唯一索引
-- =============================================================

-- 4.1 删除旧唯一索引
ALTER TABLE `marketing_ad_consumption` DROP INDEX `uk_ten_channel_year_month`;

-- 4.2 新建包含 shop_account_id 的唯一索引
--     注：shop_account_id 可能为 NULL（旧数据或未选店铺），MySQL 中 NULL 在唯一索引中不参与唯一性判定
ALTER TABLE `marketing_ad_consumption`
    ADD UNIQUE INDEX `uk_ten_channel_shop_year_month`
        (`tenant_id`, `channel_id`, `shop_account_id`, `stat_year`, `stat_month`)
        USING BTREE COMMENT '租户渠道店铺年月唯一索引';

-- =============================================================
-- 校验
-- =============================================================
-- DESC marketing_ad_consumption;
-- 应看到 shop_account_id / new_lead_count / new_contact_count 三个新字段
