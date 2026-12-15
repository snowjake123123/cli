-- 广告素材表补充资源明细字段（费用类型/金额/币种/计划起止日期/备注）
-- 用于支持「资源明细」子表的完整存取。幂等执行：每列先判断是否存在再添加。
-- 执行方式：在业务库（与 marketing_ad_material 同库）执行本脚本一次即可。

SET @db = DATABASE();

-- cost_type
SET @col = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'marketing_ad_material' AND COLUMN_NAME = 'cost_type');
SET @sql = IF(@col = 0, 'ALTER TABLE marketing_ad_material ADD COLUMN cost_type VARCHAR(50) DEFAULT NULL COMMENT ''cost type: cpc/cpm/cpa/fixed'' AFTER sort_order', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- cost_amount
SET @col = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'marketing_ad_material' AND COLUMN_NAME = 'cost_amount');
SET @sql = IF(@col = 0, 'ALTER TABLE marketing_ad_material ADD COLUMN cost_amount DECIMAL(14,2) DEFAULT 0.00 COMMENT ''cost amount (original currency)'' AFTER cost_type', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- currency
SET @col = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'marketing_ad_material' AND COLUMN_NAME = 'currency');
SET @sql = IF(@col = 0, 'ALTER TABLE marketing_ad_material ADD COLUMN currency VARCHAR(10) DEFAULT ''CNY'' COMMENT ''currency: CNY/USD/EUR/HKD'' AFTER cost_amount', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- plan_start_date
SET @col = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'marketing_ad_material' AND COLUMN_NAME = 'plan_start_date');
SET @sql = IF(@col = 0, 'ALTER TABLE marketing_ad_material ADD COLUMN plan_start_date DATE DEFAULT NULL COMMENT ''plan start date'' AFTER currency', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- plan_end_date
SET @col = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'marketing_ad_material' AND COLUMN_NAME = 'plan_end_date');
SET @sql = IF(@col = 0, 'ALTER TABLE marketing_ad_material ADD COLUMN plan_end_date DATE DEFAULT NULL COMMENT ''plan end date'' AFTER plan_start_date', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- remark
SET @col = (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'marketing_ad_material' AND COLUMN_NAME = 'remark');
SET @sql = IF(@col = 0, 'ALTER TABLE marketing_ad_material ADD COLUMN remark VARCHAR(500) DEFAULT NULL COMMENT ''remark'' AFTER plan_end_date', 'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
