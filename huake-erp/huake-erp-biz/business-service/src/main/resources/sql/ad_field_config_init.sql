-- =============================================================
-- 广告管理【列表列设置（字段个性化配置）】初始化脚本
-- =============================================================
-- 适用库：用户中心库（sys_rule_* 所在库，dev 环境为 dev1-erp）
--
-- 背景：
--   前端通用列表组件 ColumnConfig（src/components/common/ColumnConfig）
--   通过 POST /field/user/config（MenuKey 头=当前菜单ID）查询列配置，
--   SQL 过滤条件：sys_rule_field_scheme.menu_id = 当前菜单 AND scheme_type = 1
--                AND sys_rule_field.is_enable_config = 1。
--   广告申请(1881000000011)/广告台账(1881000000012)/消费台账(1881000000013)
--   三个菜单此前未注册字段方案，列配置查询结果为空导致表格无列。
--
-- 注册链（与营销活动菜单 2035164840158945280 的既有数据结构完全一致）：
--   sys_rule_bill            单据主表（广告申请复用 AD_APPLY=1881000000021）
--   sys_rule_bill_module     单据模块（base 基本信息）
--   sys_rule_bill_field      模块字段定义（列设置可选字段全集）
--   sys_rule_field_scheme    菜单列表方案（scheme_type=1）
--   sys_rule_field           方案字段开关（is_enable_config=1 参与用户个性化）
--
-- 说明：
--   1. 全部 INSERT IGNORE，幂等可重复执行；
--   2. ID 统一使用 18810000xxxx 号段（与广告模块既有数据同段，执行前已查重）；
--   3. 用户首次进入页面时无 sys_user_config_column 记录，
--      列默认全部显示（is_hidden_config=0），之后可在列设置中自行调整。
-- =============================================================

-- --------------------------------------------------------
-- 1. 单据主表（sys_rule_bill）
--    广告申请 bill(AD_APPLY=1881000000021) 已由 ad_apply_approval_init.sql 注册，跳过。
--    module_id -> 顶级「营销管理」模块（动态取），原因同 ad_apply_approval_init.sql：
--                广告管理是营销管理的子目录(parent_id<>0)，子目录不进入编码规则/审批流/字段配置
--                的左侧模块树，且各列表查询均按 module_id 过滤，故广告单据统一挂营销管理顶级模块。
--                ad_apply_approval_init.sql 已对三个广告单据的 module_id 做 UPDATE 兜底，此处
--                INSERT 直接取顶级营销管理模块，保持一致。
-- --------------------------------------------------------
INSERT IGNORE INTO `sys_rule_bill`
    (`id`, `bill_code`, `bill_name`, `bill_operation_scene`, `module_id`, `menu_id`,
     `is_approve_enable`, `is_code_rule_enable`, `is_print_enable`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000000031, 'AD_LEDGER', '广告台账', NULL,
     (SELECT menu_id FROM sys_menu WHERE menu_name = '营销管理' AND parent_id = 0 LIMIT 1), 1881000000012,
     0, 0, 0, '1681833346817495040', 'admin', NOW());

INSERT IGNORE INTO `sys_rule_bill`
    (`id`, `bill_code`, `bill_name`, `bill_operation_scene`, `module_id`, `menu_id`,
     `is_approve_enable`, `is_code_rule_enable`, `is_print_enable`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000000041, 'AD_CONSUMPTION', '消费台账', NULL,
     (SELECT menu_id FROM sys_menu WHERE menu_name = '营销管理' AND parent_id = 0 LIMIT 1), 1881000000013,
     0, 0, 0, '1681833346817495040', 'admin', NOW());

-- --------------------------------------------------------
-- 2. 单据模块（sys_rule_bill_module）：每单据一个 base 模块
-- --------------------------------------------------------
INSERT IGNORE INTO `sys_rule_bill_module`
    (`id`, `bill_id`, `mdl_code`, `mdl_name`, `is_base`, `is_package`, `sort`, `db_tables`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000001031, 1881000000021, 'base', '基本信息', b'1', b'1', 1, 'marketing_ad_apply',
     '1681833346817495040', 'admin', NOW());

INSERT IGNORE INTO `sys_rule_bill_module`
    (`id`, `bill_id`, `mdl_code`, `mdl_name`, `is_base`, `is_package`, `sort`, `db_tables`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000001032, 1881000000031, 'base', '基本信息', b'1', b'1', 1, 'marketing_ad_material',
     '1681833346817495040', 'admin', NOW());

INSERT IGNORE INTO `sys_rule_bill_module`
    (`id`, `bill_id`, `mdl_code`, `mdl_name`, `is_base`, `is_package`, `sort`, `db_tables`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000001033, 1881000000041, 'base', '基本信息', b'1', b'1', 1, 'marketing_ad_consumption',
     '1681833346817495040', 'admin', NOW());

-- --------------------------------------------------------
-- 3. 模块字段定义（sys_rule_bill_field）
--    field_code 与前端 ColumnConfig configs.prop 一一对应
-- --------------------------------------------------------
-- 3.1 广告申请（12 列，对应列表 VO AdApplyPageVo 返回字段）
INSERT IGNORE INTO `sys_rule_bill_field`
    (`id`, `mdl_id`, `s_table`, `s_field_code`, `s_field_name`, `field_code`, `field_name`, `is_enable_config`, `sort`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000002001, 1881000001031, 'marketing_ad_apply', 'apply_no', '申请编号', 'applyNo', '申请编号', b'0', 1, '1681833346817495040', 'admin', NOW()),
    (1881000002002, 1881000001031, 'marketing_ad_apply', 'plan_name', '计划名称', 'planName', '计划名称', b'0', 2, '1681833346817495040', 'admin', NOW()),
    (1881000002003, 1881000001031, 'marketing_ad_apply', 'brand_product', '品牌名称', 'brandProduct', '品牌名称', b'0', 3, '1681833346817495040', 'admin', NOW()),
    (1881000002004, 1881000001031, 'marketing_ad_apply', 'channel_name', '投放渠道', 'channelName', '投放渠道', b'0', 4, '1681833346817495040', 'admin', NOW()),
    (1881000002005, 1881000001031, NULL, NULL, '', 'shopName', '店铺名称', b'0', 5, '1681833346817495040', 'admin', NOW()),
    (1881000002006, 1881000001031, 'marketing_ad_apply', 'applicant_name', '申请人', 'applicantName', '申请人', b'0', 6, '1681833346817495040', 'admin', NOW()),
    (1881000002007, 1881000001031, 'marketing_ad_apply', 'dept_name', '申请部门', 'deptName', '申请部门', b'0', 7, '1681833346817495040', 'admin', NOW()),
    (1881000002008, 1881000001031, 'marketing_ad_apply', 'total_budget', '申请预算总额', 'totalBudget', '申请预算总额', b'0', 8, '1681833346817495040', 'admin', NOW()),
    (1881000002009, 1881000001031, 'marketing_ad_apply', 'service_provider', '服务商', 'serviceProvider', '服务商', b'0', 9, '1681833346817495040', 'admin', NOW()),
    -- 申请付款总额 / 付款申请单号：数据实时查询（fms 关联表），无实际存储列，此处仅注册列表列配置
    (1881000002010, 1881000001031, NULL, NULL, '', 'paidAmount', '申请付款总额', b'0', 10, '1681833346817495040', 'admin', NOW()),
    (1881000002011, 1881000001031, NULL, NULL, '', 'paymentNo', '付款申请单号', b'0', 11, '1681833346817495040', 'admin', NOW()),
    (1881000002012, 1881000001031, 'marketing_ad_apply', 'status', '审核状态', 'status', '审核状态', b'0', 12, '1681833346817495040', 'admin', NOW());

-- 3.2 广告台账（18 列，对应列表 VO AdLedgerPageVo 返回字段）
INSERT IGNORE INTO `sys_rule_bill_field`
    (`id`, `mdl_id`, `s_table`, `s_field_code`, `s_field_name`, `field_code`, `field_name`, `is_enable_config`, `sort`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000002021, 1881000001032, 'marketing_ad_apply', 'brand_product', '品牌名称', 'brandProduct', '品牌名称', b'0', 1, '1681833346817495040', 'admin', NOW()),
    (1881000002022, 1881000001032, 'marketing_ad_apply', 'channel_name', '渠道名称', 'channelCategory', '渠道名称', b'0', 2, '1681833346817495040', 'admin', NOW()),
    (1881000002023, 1881000001032, 'marketing_ad_material', 'material_type', '资源类型', 'resourceType', '资源类型', b'0', 3, '1681833346817495040', 'admin', NOW()),
    (1881000002024, 1881000001032, 'marketing_ad_material', 'material_name', '产品关键词', 'productKeyword', '产品关键词', b'0', 4, '1681833346817495040', 'admin', NOW()),
    (1881000002025, 1881000001032, 'marketing_ad_apply', 'applicant_name', '申请人', 'applicantName', '申请人', b'0', 5, '1681833346817495040', 'admin', NOW()),
    (1881000002026, 1881000001032, 'marketing_ad_apply', 'apply_date', '申请日期', 'applyDate', '申请日期', b'0', 6, '1681833346817495040', 'admin', NOW()),
    (1881000002027, 1881000001032, 'marketing_ad_material', 'cost_type', '费用类型', 'costType', '费用类型', b'0', 7, '1681833346817495040', 'admin', NOW()),
    (1881000002028, 1881000001032, 'marketing_ad_material', 'cost_amount', '费用金额', 'costAmount', '费用金额', b'0', 8, '1681833346817495040', 'admin', NOW()),
    (1881000002029, 1881000001032, 'marketing_ad_material', 'plan_start_date', '计划开始日期', 'planStartDate', '计划开始日期', b'0', 9, '1681833346817495040', 'admin', NOW()),
    (1881000002030, 1881000001032, 'marketing_ad_material', 'plan_end_date', '计划结束日期', 'planEndDate', '计划结束日期', b'0', 10, '1681833346817495040', 'admin', NOW()),
    (1881000002031, 1881000001032, NULL, NULL, '', 'planExecMonths', '计划执行月数', b'0', 11, '1681833346817495040', 'admin', NOW()),
    (1881000002032, 1881000001032, 'marketing_ad_material', 'actual_start_date', '实际开始日期', 'actualStartDate', '实际开始日期', b'0', 12, '1681833346817495040', 'admin', NOW()),
    (1881000002033, 1881000001032, 'marketing_ad_material', 'actual_end_date', '实际结束日期', 'actualEndDate', '实际结束日期', b'0', 13, '1681833346817495040', 'admin', NOW()),
    (1881000002034, 1881000001032, NULL, NULL, '', 'actualExecMonths', '实际执行月数', b'0', 14, '1681833346817495040', 'admin', NOW()),
    (1881000002035, 1881000001032, NULL, NULL, '', 'planMonthlyAmort', '计划月均摊', b'0', 15, '1681833346817495040', 'admin', NOW()),
    (1881000002036, 1881000001032, NULL, NULL, '', 'actualMonthlyAmort', '实际月均摊', b'0', 16, '1681833346817495040', 'admin', NOW()),
    (1881000002037, 1881000001032, 'marketing_ad_material', 'resource_status', '状态', 'resourceStatus', '状态', b'0', 17, '1681833346817495040', 'admin', NOW()),
    (1881000002038, 1881000001032, 'marketing_ad_material', 'remark', '备注', 'remark', '备注', b'0', 18, '1681833346817495040', 'admin', NOW());

-- 3.3 消费台账（15 列，对应列表 VO AdConsumptionPageVo + 前端计算列）
INSERT IGNORE INTO `sys_rule_bill_field`
    (`id`, `mdl_id`, `s_table`, `s_field_code`, `s_field_name`, `field_code`, `field_name`, `is_enable_config`, `sort`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000002041, 1881000001033, 'marketing_ad_consumption', 'stat_month', '月份', 'statMonth', '月份', b'0', 1, '1681833346817495040', 'admin', NOW()),
    (1881000002042, 1881000001033, 'marketing_ad_consumption', 'impressions', '曝光量', 'impressions', '曝光量', b'0', 2, '1681833346817495040', 'admin', NOW()),
    (1881000002043, 1881000001033, 'marketing_ad_consumption', 'clicks', '点击量', 'clicks', '点击量', b'0', 3, '1681833346817495040', 'admin', NOW()),
    (1881000002044, 1881000001033, 'marketing_ad_consumption', 'ctr', '曝光点击率', 'ctr', '曝光点击率', b'0', 4, '1681833346817495040', 'admin', NOW()),
    (1881000002045, 1881000001033, 'marketing_ad_consumption', 'inquiry_count', '询盘量', 'inquiryCount', '询盘量', b'0', 5, '1681833346817495040', 'admin', NOW()),
    (1881000002046, 1881000001033, NULL, NULL, '', 'inquiryRate', '点击询盘率', b'0', 6, '1681833346817495040', 'admin', NOW()),
    (1881000002047, 1881000001033, 'marketing_ad_consumption', 'new_lead_count', '新增线索数', 'newLeadCount', '新增线索数', b'0', 7, '1681833346817495040', 'admin', NOW()),
    (1881000002048, 1881000001033, 'marketing_ad_consumption', 'new_customer_count', '新增客户数', 'newCustomerCount', '新增客户数', b'0', 8, '1681833346817495040', 'admin', NOW()),
    (1881000002049, 1881000001033, 'marketing_ad_consumption', 'new_contact_count', '新增联系人', 'newContactCount', '新增联系人', b'0', 9, '1681833346817495040', 'admin', NOW()),
    (1881000002050, 1881000001033, NULL, NULL, '', 'amortizedConsumption', '均摊消耗', b'0', 10, '1681833346817495040', 'admin', NOW()),
    (1881000002051, 1881000001033, 'marketing_ad_consumption', 'actual_consumption', '实际消耗', 'actualConsumption', '实际消耗', b'0', 11, '1681833346817495040', 'admin', NOW()),
    (1881000002052, 1881000001033, NULL, NULL, '', 'totalConsumption', '消耗合计', b'0', 12, '1681833346817495040', 'admin', NOW()),
    (1881000002053, 1881000001033, 'marketing_ad_consumption', 'cpc', 'CPC', 'cpc', 'CPC', b'0', 13, '1681833346817495040', 'admin', NOW()),
    (1881000002054, 1881000001033, 'marketing_ad_consumption', 'consultation_cost', '询盘成本', 'inquiryCost', '询盘成本', b'0', 14, '1681833346817495040', 'admin', NOW()),
    (1881000002055, 1881000001033, 'marketing_ad_consumption', 'cac', 'CAC', 'cac', 'CAC', b'0', 15, '1681833346817495040', 'admin', NOW());

-- --------------------------------------------------------
-- 4. 菜单列表方案（sys_rule_field_scheme，scheme_type=1）
-- --------------------------------------------------------
INSERT IGNORE INTO `sys_rule_field_scheme`
    (`id`, `scheme_type`, `bill_id`, `mdl_id`, `scheme_code`, `scheme_name`, `menu_id`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000003011, 1, 1881000000021, 1881000001031, 'ad:apply:page:list', '列表', 1881000000011,
     '1681833346817495040', 'admin', NOW());

INSERT IGNORE INTO `sys_rule_field_scheme`
    (`id`, `scheme_type`, `bill_id`, `mdl_id`, `scheme_code`, `scheme_name`, `menu_id`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000003012, 1, 1881000000031, 1881000001032, 'ad:ledger:page:list', '列表', 1881000000012,
     '1681833346817495040', 'admin', NOW());

INSERT IGNORE INTO `sys_rule_field_scheme`
    (`id`, `scheme_type`, `bill_id`, `mdl_id`, `scheme_code`, `scheme_name`, `menu_id`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000003013, 1, 1881000000041, 1881000001033, 'ad:consumption:page:list', '列表', 1881000000013,
     '1681833346817495040', 'admin', NOW());

-- --------------------------------------------------------
-- 5. 方案字段开关（sys_rule_field）
--    is_enable_config=1：参与用户个性化列配置（前端 ColumnConfig 过滤条件）
--    is_hidden_config=0：默认显示；tenant_enable=1
-- --------------------------------------------------------
-- 5.1 广告申请
INSERT IGNORE INTO `sys_rule_field`
    (`field_id`, `scheme_id`, `is_enable_config`, `is_hidden_config`, `tenant_enable`, `sort`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000002001, 1881000003011, b'1', b'0', b'1', 1, '1681833346817495040', 'admin', NOW()),
    (1881000002002, 1881000003011, b'1', b'0', b'1', 2, '1681833346817495040', 'admin', NOW()),
    (1881000002003, 1881000003011, b'1', b'0', b'1', 3, '1681833346817495040', 'admin', NOW()),
    (1881000002004, 1881000003011, b'1', b'0', b'1', 4, '1681833346817495040', 'admin', NOW()),
    (1881000002005, 1881000003011, b'1', b'0', b'1', 5, '1681833346817495040', 'admin', NOW()),
    (1881000002006, 1881000003011, b'1', b'0', b'1', 6, '1681833346817495040', 'admin', NOW()),
    (1881000002007, 1881000003011, b'1', b'0', b'1', 7, '1681833346817495040', 'admin', NOW()),
    (1881000002008, 1881000003011, b'1', b'0', b'1', 8, '1681833346817495040', 'admin', NOW()),
    (1881000002009, 1881000003011, b'1', b'0', b'1', 9, '1681833346817495040', 'admin', NOW()),
    (1881000002010, 1881000003011, b'1', b'0', b'1', 10, '1681833346817495040', 'admin', NOW()),
    (1881000002011, 1881000003011, b'1', b'0', b'1', 11, '1681833346817495040', 'admin', NOW()),
    (1881000002012, 1881000003011, b'1', b'0', b'1', 12, '1681833346817495040', 'admin', NOW());

-- 5.2 广告台账
INSERT IGNORE INTO `sys_rule_field`
    (`field_id`, `scheme_id`, `is_enable_config`, `is_hidden_config`, `tenant_enable`, `sort`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000002021, 1881000003012, b'1', b'0', b'1', 1, '1681833346817495040', 'admin', NOW()),
    (1881000002022, 1881000003012, b'1', b'0', b'1', 2, '1681833346817495040', 'admin', NOW()),
    (1881000002023, 1881000003012, b'1', b'0', b'1', 3, '1681833346817495040', 'admin', NOW()),
    (1881000002024, 1881000003012, b'1', b'0', b'1', 4, '1681833346817495040', 'admin', NOW()),
    (1881000002025, 1881000003012, b'1', b'0', b'1', 5, '1681833346817495040', 'admin', NOW()),
    (1881000002026, 1881000003012, b'1', b'0', b'1', 6, '1681833346817495040', 'admin', NOW()),
    (1881000002027, 1881000003012, b'1', b'0', b'1', 7, '1681833346817495040', 'admin', NOW()),
    (1881000002028, 1881000003012, b'1', b'0', b'1', 8, '1681833346817495040', 'admin', NOW()),
    (1881000002029, 1881000003012, b'1', b'0', b'1', 9, '1681833346817495040', 'admin', NOW()),
    (1881000002030, 1881000003012, b'1', b'0', b'1', 10, '1681833346817495040', 'admin', NOW()),
    (1881000002031, 1881000003012, b'1', b'0', b'1', 11, '1681833346817495040', 'admin', NOW()),
    (1881000002032, 1881000003012, b'1', b'0', b'1', 12, '1681833346817495040', 'admin', NOW()),
    (1881000002033, 1881000003012, b'1', b'0', b'1', 13, '1681833346817495040', 'admin', NOW()),
    (1881000002034, 1881000003012, b'1', b'0', b'1', 14, '1681833346817495040', 'admin', NOW()),
    (1881000002035, 1881000003012, b'1', b'0', b'1', 15, '1681833346817495040', 'admin', NOW()),
    (1881000002036, 1881000003012, b'1', b'0', b'1', 16, '1681833346817495040', 'admin', NOW()),
    (1881000002037, 1881000003012, b'1', b'0', b'1', 17, '1681833346817495040', 'admin', NOW()),
    (1881000002038, 1881000003012, b'1', b'0', b'1', 18, '1681833346817495040', 'admin', NOW());

-- 5.3 消费台账
INSERT IGNORE INTO `sys_rule_field`
    (`field_id`, `scheme_id`, `is_enable_config`, `is_hidden_config`, `tenant_enable`, `sort`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000002041, 1881000003013, b'1', b'0', b'1', 1, '1681833346817495040', 'admin', NOW()),
    (1881000002042, 1881000003013, b'1', b'0', b'1', 2, '1681833346817495040', 'admin', NOW()),
    (1881000002043, 1881000003013, b'1', b'0', b'1', 3, '1681833346817495040', 'admin', NOW()),
    (1881000002044, 1881000003013, b'1', b'0', b'1', 4, '1681833346817495040', 'admin', NOW()),
    (1881000002045, 1881000003013, b'1', b'0', b'1', 5, '1681833346817495040', 'admin', NOW()),
    (1881000002046, 1881000003013, b'1', b'0', b'1', 6, '1681833346817495040', 'admin', NOW()),
    (1881000002047, 1881000003013, b'1', b'0', b'1', 7, '1681833346817495040', 'admin', NOW()),
    (1881000002048, 1881000003013, b'1', b'0', b'1', 8, '1681833346817495040', 'admin', NOW()),
    (1881000002049, 1881000003013, b'1', b'0', b'1', 9, '1681833346817495040', 'admin', NOW()),
    (1881000002050, 1881000003013, b'1', b'0', b'1', 10, '1681833346817495040', 'admin', NOW()),
    (1881000002051, 1881000003013, b'1', b'0', b'1', 11, '1681833346817495040', 'admin', NOW()),
    (1881000002052, 1881000003013, b'1', b'0', b'1', 12, '1681833346817495040', 'admin', NOW()),
    (1881000002053, 1881000003013, b'1', b'0', b'1', 13, '1681833346817495040', 'admin', NOW()),
    (1881000002054, 1881000003013, b'1', b'0', b'1', 14, '1681833346817495040', 'admin', NOW()),
    (1881000002055, 1881000003013, b'1', b'0', b'1', 15, '1681833346817495040', 'admin', NOW());

-- --------------------------------------------------------
-- 6. 校验 SQL（执行后自查）
-- --------------------------------------------------------
-- 6.1 三个菜单的方案字段数应分别为 12 / 18 / 15
-- SELECT s.menu_id, COUNT(*) AS field_cnt
-- FROM sys_rule_field_scheme s
-- JOIN sys_rule_field f ON f.scheme_id = s.id AND f.is_enable_config = 1
-- WHERE s.menu_id IN (1881000000011, 1881000000012, 1881000000013)
-- GROUP BY s.menu_id;
--
-- 6.2 模拟前端 ColumnConfig 查询（menu_id 换成对应菜单）
-- SELECT bf.field_code, bf.field_name
-- FROM sys_rule_field_scheme s
-- JOIN sys_rule_bill_module bm ON bm.bill_id = s.bill_id
-- JOIN sys_rule_bill_field bf ON bf.mdl_id = bm.id
-- JOIN sys_rule_field f ON f.scheme_id = s.id AND f.field_id = bf.id
-- WHERE s.menu_id = 1881000000011 AND s.scheme_type = 1 AND f.is_enable_config = 1
-- ORDER BY f.sort;
-- =============================================================
