-- ========================================================
-- 广告申请：移除冗余存储列 申请付款总额(paid_amount) / 付款申请单号(payment_no)
-- 对应 PRD 4.1.1（列表 申请付款总额 / 付款申请单号）
-- 说明：以上两列改为从 fms_apply_bill_relation_order + fms_payment_apply_bill_base 实时查询，
--       不再依赖主表存储，单据删除/撤回后自动不展示，避免点击跳转报"单据不存在"。
-- @author 苗朝府
-- @since 2026-08-12
-- 说明：使用存储过程 + information_schema 守卫，脚本可重复执行，避免 Unknown column 报错
-- ========================================================

DROP PROCEDURE IF EXISTS `ad_apply_payment_remove_columns`;
DELIMITER $$
CREATE PROCEDURE `ad_apply_payment_remove_columns`()
BEGIN
    -- 移除 marketing_ad_apply.paid_amount
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = DATABASE()
                 AND table_name = 'marketing_ad_apply'
                 AND column_name = 'paid_amount') THEN
        ALTER TABLE `marketing_ad_apply` DROP COLUMN `paid_amount`;
    END IF;

    -- 移除 marketing_ad_apply.payment_no
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = DATABASE()
                 AND table_name = 'marketing_ad_apply'
                 AND column_name = 'payment_no') THEN
        ALTER TABLE `marketing_ad_apply` DROP COLUMN `payment_no`;
    END IF;

    -- 重新注册列表字段配置（申请付款总额 / 付款申请单号）。
    -- 注意：数据来源已改为 fms_apply_bill_relation_order + fms_payment_apply_bill_base 实时查询，
    -- 但列表列配置必须保留，否则 ColumnConfig 会因字段配置缺失而不渲染这两列。
    -- 字段 1881000002010 / 1881000002011 与 sys_rule_field 方案字段一一对应（要求存在）。
    INSERT IGNORE INTO `sys_rule_bill_field`
        (`id`, `mdl_id`, `s_table`, `s_field_code`, `s_field_name`, `field_code`, `field_name`,
         `is_enable_config`, `sort`, `create_by`, `create_name`, `create_time`)
    VALUES
        (1881000002010, 1881000001031, NULL, NULL, '', 'paidAmount', '申请付款总额', b'0', 10,
         '1681833346817495040', 'admin', NOW()),
        (1881000002011, 1881000001031, NULL, NULL, '', 'paymentNo', '付款申请单号', b'0', 11,
         '1681833346817495040', 'admin', NOW());
END$$
DELIMITER ;

CALL `ad_apply_payment_remove_columns`();
DROP PROCEDURE IF EXISTS `ad_apply_payment_remove_columns`;