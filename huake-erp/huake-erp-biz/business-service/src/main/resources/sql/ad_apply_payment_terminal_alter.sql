-- ========================================================
-- 广告申请付款关联字段 + 素材投放终端字段
-- 对应 PRD 4.1.1（列表 申请付款总额 / 付款申请单号）与 4.1.2（资源明细 投放终端）
-- @author 苗朝府
-- @since 2026-07-30
-- 说明：使用存储过程 + information_schema 守卫，脚本可重复执行，避免 Duplicate column 报错
-- ========================================================

DROP PROCEDURE IF EXISTS `ad_apply_columns_migration`;
DELIMITER $$
CREATE PROCEDURE `ad_apply_columns_migration`()
BEGIN
    -- marketing_ad_apply.paid_amount：申请付款总额（关联付款申请单金额，本位币）
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'marketing_ad_apply'
                     AND column_name = 'paid_amount') THEN
        ALTER TABLE `marketing_ad_apply`
            ADD COLUMN `paid_amount` DECIMAL(14,2) NOT NULL DEFAULT 0.00
            COMMENT '申请付款总额（关联付款申请单金额，本位币）';
    END IF;

    -- marketing_ad_apply.payment_no：付款申请单号（关联 FMS 付款申请单，未生成时为空）
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'marketing_ad_apply'
                     AND column_name = 'payment_no') THEN
        ALTER TABLE `marketing_ad_apply`
            ADD COLUMN `payment_no` VARCHAR(64) DEFAULT NULL
            COMMENT '付款申请单号（关联 FMS 付款申请单，未生成时为空）';
    END IF;

    -- marketing_ad_material.terminal：投放终端 pc-电脑端 / mobile-移动端 / pc_mobile-电脑+移动
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE()
                     AND table_name = 'marketing_ad_material'
                     AND column_name = 'terminal') THEN
        ALTER TABLE `marketing_ad_material`
            ADD COLUMN `terminal` VARCHAR(20) DEFAULT NULL
            COMMENT '投放终端：pc-电脑端，mobile-移动端，pc_mobile-电脑+移动';
    END IF;

    -- marketing_ad_apply.channel_id：投放渠道改为客户来源辅助资料后，channel_id 允许为空
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = DATABASE()
                 AND table_name = 'marketing_ad_apply'
                 AND column_name = 'channel_id'
                 AND is_nullable = 'NO') THEN
        ALTER TABLE `marketing_ad_apply`
            MODIFY COLUMN `channel_id` BIGINT(20) DEFAULT NULL
            COMMENT '投放渠道ID（关联marketing_ad_channel，渠道改为客户来源辅助资料后可为空）';
    END IF;
END$$
DELIMITER ;

CALL `ad_apply_columns_migration`();
DROP PROCEDURE IF EXISTS `ad_apply_columns_migration`;
