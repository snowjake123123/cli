-- =============================================================
-- 广告申请【接入系统审批工作流】初始化脚本
-- =============================================================
-- 适用库：
--   1) 业务库（marketing_ad_apply 所在库，huake-erp-snowjake 业务库）
--      —— 仅加两列：instance_id / flow_status
--   2) 用户中心库（sys_rule_bill 所在库，jh-userservice / dev-erp）
--      —— 注册广告申请单据（sys_rule_bill）
-- 说明：
--   本脚本只负责「数据库侧」的接入准备。真正的「审批流程模型（BPMN）」
--   须通过【系统管理 → 工作流设置】在界面上部署（见文末说明），
--   因为模型含 BPMN 定义与审批人配置，无法用纯 SQL 安全落地。
-- =============================================================

-- --------------------------------------------------------
-- 1. 业务库：marketing_ad_apply 加审批字段（幂等，可重复执行）
-- --------------------------------------------------------
-- 1.1 instance_id：前端 ProcessSelect 回传的已部署流程模型 ID
SET @db = DATABASE();
SET @has_instance = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'marketing_ad_apply' AND COLUMN_NAME = 'instance_id'
);
SET @sql_instance = IF(@has_instance = 0,
    'ALTER TABLE `marketing_ad_apply` ADD COLUMN `instance_id` BIGINT(20) DEFAULT NULL COMMENT ''审批流程模型ID（前端流程选择组件回传，部署后回填；关联 pcs_re_model.id）'' AFTER `status`',
    'SELECT 1');
PREPARE stmt FROM @sql_instance;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 1.2 flow_status：流程状态，由 ProcessOperation.setStateColumn 自动回写
SET @has_flow = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @db AND TABLE_NAME = 'marketing_ad_apply' AND COLUMN_NAME = 'flow_status'
);
SET @sql_flow = IF(@has_flow = 0,
    'ALTER TABLE `marketing_ad_apply` ADD COLUMN `flow_status` TINYINT(1) NOT NULL DEFAULT 4 COMMENT ''流程状态：4-未提交，0-审批中，1-审核通过，2-审批驳回'' AFTER `instance_id`',
    'SELECT 1');
PREPARE stmt FROM @sql_flow;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- --------------------------------------------------------
-- 2. 用户中心库：注册广告申请单据（sys_rule_bill）
-- --------------------------------------------------------
-- 关键映射（已与代码/流程解析链路核对）：
--   module_id -> 必须为【顶级模块】menu_id（sys_menu.parent_id = 0）。
--                广告管理(1881000000001) 实际是「营销管理」(parent_id=0) 的子目录，
--                moduleBillTree / systemDocuments 均按 parent_id=0 过滤，子目录不会出现在
--                编码规则/审批流/字段配置的左侧模块树；且编码规则列表(codeRuleListMain)、
--                弹窗单据下拉(listBillForCode) 均按 module_id 过滤，
--                故广告单据的 module_id 必须指向顶级「营销管理」模块，与 edm_*/bo_*/marketing_*
--                等所有营销单据保持一致（它们都直接挂在营销管理顶级模块下）。
--                => 这里用动态子查询取「营销管理」顶级模块 menu_id，避免跨环境硬编码。
--   menu_id   = 1881000000011  -> 广告申请「菜单」(ad:apply:page)，须处于该菜单的祖先链上
--   is_approve_enable = 1      -> 才可被工作流「审批流程设置」列出并配置模型
--   bill_operation_scene = 0   -> PcsBillOperationScenarioEnum.SUBMIT
--   bill_code    = 'AD_APPLY'  -> 必须大写，与 SysRuleBillCodeEnum.AD_APPLY.code 精确匹配
--                                 （SysCodeRuleBillService.getByCodeEnum 用 bill_code 精确比对枚举 code）
--   is_code_rule_enable = 1    -> 启用系统编码规则（申请编号走编码引擎，与内销订单一致）
--   以下 id(1881000000021) 为单据雪花主键，须与 pcs_re_model.bill_id 保持一致；
--   同时作为编码规则解析的 sys_bill_id（见下方 m_code_rule_bill.sys_bill_id）
INSERT IGNORE INTO `sys_rule_bill`
    (`id`, `bill_code`, `bill_name`, `bill_operation_scene`, `module_id`, `menu_id`,
     `is_approve_enable`, `is_code_rule_enable`, `is_print_enable`, `create_time`)
VALUES
    (1881000000021, 'AD_APPLY', '广告申请单', '0',
     (SELECT menu_id FROM sys_menu WHERE menu_name = '营销管理' AND parent_id = 0 LIMIT 1),
     1881000000011,
     1, 1, 0, NOW());

-- 2.0 兜底①：确保编码规则开关已开启
--     INSERT IGNORE 不会覆盖已存在的行；若该单据由其他脚本以 is_code_rule_enable=0 写入，
--     会导致「编码规则」页左侧模块树与「新增」弹窗的单据类型都看不到「广告申请单」。
--     编码规则下拉/模块树均按 is_code_rule_enable=1 过滤（见 SysRuleBillMapper
--     listBillForCode / moduleBillTree），故此处强制修正为 1，幂等可重复执行。
UPDATE `sys_rule_bill` SET `is_code_rule_enable` = 1 WHERE `bill_code` = 'AD_APPLY';

-- 2.0 兜底②：确保 module_id 指向【顶级·营销管理】模块
--     广告管理是营销管理的子目录(parent_id<>0)，子目录不会进入编码规则/审批流/字段配置
--     的左侧模块树，且列表查询均按 module_id 过滤；若不修正，广告申请单在编码规则页
--     既选不到模块、也选不到单据类型。与 edm_*/bo_*/marketing_* 等营销单据保持一致，
--     统一挂在顶级「营销管理」模块下。INSERT IGNORE 不覆盖已存在行，故用 UPDATE 兜底，幂等。
UPDATE `sys_rule_bill`
SET `module_id` = (SELECT menu_id FROM sys_menu WHERE menu_name = '营销管理' AND parent_id = 0 LIMIT 1)
WHERE `bill_code` IN ('AD_APPLY', 'AD_LEDGER', 'AD_CONSUMPTION');

-- --------------------------------------------------------
-- 2.1 编码规则【预置模板】（m_code_rule_bill / m_code_rule_segment）
-- --------------------------------------------------------
-- 说明：
--   编码规则解析走 SysCodeRuleBillService.getCodeRuleBill → getOrgCodeRuleBill
--     → selectEnableRuleBillWithOrgId(sys_bill_id, org_id)
--   该 SQL 对「组织自定义规则(sys_code_rule_bill)」与「预置模板(m_code_rule_bill)」做 UNION ALL，
--   预置模板对【所有组织】生效（无需按组织重复注册），且默认启用（sys_build_in_data_relate 无记录即为启用）。
--   因此只需在 m_code_rule_bill / m_code_rule_segment 落地一条 AD_APPLY 的预置模板即可。
--
--   规则组成（生成示例：AD-260801-001）：
--     段1 常量(CONSTANT)  'AD'      分隔符 '-'
--     段2 日期(DATE)      yyMMdd(260801) 分隔符 '-'   （CodeRuleDateLevelEnum: 2=yyMMdd）
--     段3 流水号(SERIAL)  3 位, 按年重置            （CodeRuleResetCycleEnum: 5=每年）
--
--   关键字段（必须与 Java 端算法一致，否则 setBuildUniqueSegmentKey 任务会改写导致流水号重置）：
--     m_code_rule_bill.code_unique_key = md5(moduleId + sysBillId + Σ(type+value.upper()+order+sep+level+reset))
--          = '2c2eb09c4e325682a24f98a32dc4870b'
--     m_code_rule_segment.unique_segment_key（仅流水号段需要，用于流水号历史锁）
--          = md5(code_unique_key + type + order + value.upper())
--          = 'cbe6b1954289d14d2b4f15d2c5424d18'
-- --------------------------------------------------------

-- 2.1.1 预置模板主表
INSERT IGNORE INTO `m_code_rule_bill`
    (`bill_id`, `module_id`, `sys_bill_id`, `bill_name`, `bill_key`, `code_unique_key`,
     `code_preview`, `remark`, `is_enabled`, `is_build_in`, `delete_flag`, `create_time`)
VALUES
    (1881000000022,
     (SELECT menu_id FROM sys_menu WHERE menu_name = '营销管理' AND parent_id = 0 LIMIT 1),
     1881000000021, '广告申请单', 'ADAPPLY',
     '2c2eb09c4e325682a24f98a32dc4870b',
     'AD-260801-001', '广告申请单预置编码规则', 0, 1, 0, NOW());

-- 2.1.1 兜底：预置模板 module_id 同样须指向顶级「营销管理」模块，
--        否则编码规则列表(codeRuleListMain)按 module_id 过滤时，广告申请单的预置规则
--        不会随「营销管理」模块列出。INSERT IGNORE 不覆盖已存在行，故用 UPDATE 兜底，幂等。
UPDATE `m_code_rule_bill`
SET `module_id` = (SELECT menu_id FROM sys_menu WHERE menu_name = '营销管理' AND parent_id = 0 LIMIT 1)
WHERE `sys_bill_id` = 1881000000021;

-- 2.1.2 预置模板分段
-- 段1：常量 AD
INSERT IGNORE INTO `m_code_rule_segment`
    (`segment_id`, `bill_id`, `segment_order`, `segment_type`, `segment_value`,
     `segment_level`, `reset_cycle`, `segment_separator`, `unique_segment_key`)
VALUES
    (1881000000023, 1881000000022, 1, 1, 'AD', 0, 0, '-', NULL);

-- 段2：日期 yyMMdd
INSERT IGNORE INTO `m_code_rule_segment`
    (`segment_id`, `bill_id`, `segment_order`, `segment_type`, `segment_value`,
     `segment_level`, `reset_cycle`, `segment_separator`, `unique_segment_key`)
VALUES
    (1881000000024, 1881000000022, 2, 2, 'yyMMdd', 2, 0, '-', NULL);

-- 段3：流水号 3 位（按年重置）
INSERT IGNORE INTO `m_code_rule_segment`
    (`segment_id`, `bill_id`, `segment_order`, `segment_type`, `segment_value`,
     `segment_level`, `reset_cycle`, `segment_separator`, `unique_segment_key`)
VALUES
    (1881000000025, 1881000000022, 3, 3, '3', 6, 5, '', 'cbe6b1954289d14d2b4f15d2c5424d18');

-- --------------------------------------------------------
-- 3. 校验 SQL（执行后自查）
-- --------------------------------------------------------
-- 3.1 业务表列是否就位（应为 2）
-- SELECT COLUMN_NAME FROM information_schema.COLUMNS
-- WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'marketing_ad_apply'
--   AND COLUMN_NAME IN ('instance_id', 'flow_status');

-- 3.2 单据是否注册成功（应为 1，且 is_approve_enable=1）
-- SELECT id, bill_code, bill_name, module_id, menu_id, is_approve_enable
-- FROM sys_rule_bill WHERE bill_code = 'ad_apply';

-- 3.3 流程模型是否部署成功（部署后应为 >0，org_id 换成实际组织）
-- SELECT m.id, m.name, m.bill_id, inst.org_id, inst.is_enabled
-- FROM pcs_re_model m
-- LEFT JOIN pcs_de_proc_inst inst ON inst.model_id = m.id AND inst.org_id = <当前组织ID> AND inst.is_enabled = 1
-- WHERE m.bill_id = 1881000000021;

-- =============================================================
-- 4. 在【系统管理 → 工作流设置】部署审批流程模型（必须人工操作）
-- =============================================================
-- 后端已通过 ProcessOperation 接入，但「流程模型」需按组织部署一次：
--   步骤：
--     ① 用对应组织（如总经理所在 org）登录；
--     ② 进入 系统管理 → 工作流设置 → 审批流程设置；
--     ③ 左侧模块树选「广告管理」→ 单据选「广告申请单」；
--        （能出现说明 sys_rule_bill + sys_pv_menu 已就绪；若看不到，先重跑 ad_menu_button_init.sql）
--     ④ 新增/选择一条审批流程（如「直属主管审批」或自定义多级审批），保存并「部署/启用」；
--     ⑤ 部署后 pcs_re_model.bill_id = 1881000000021，pcs_de_proc_inst.org_id = 当前组织，is_enabled = 1。
--   效果：
--     - 前端广告申请页「提交审批」会弹出 ProcessSelect，列出该组织下已部署的模型；
--     - 选择模型后提交，flow_status 由 4 变为 0（审批中），状态变为「待审批」；
--     - 审批通过后回调 approved() → flow_status=1、status=审批通过；驳回回调 rejected() → flow_status=2、status=已驳回；
--     - 审批中单据可在列表点「撤回」撤销（cancelSubmit）。
--   注意：
--     - org_id 必须与发起申请的用户所在组织一致，否则 ProcessSelect 拉不到模型；
--     - 若菜单未配置任何流程模型，框架 autoAgreeIfNoApprove=true 会自动回调 approved()（直接通过）。
-- =============================================================
