-- =====================================================================================
-- GGXM-7458 RISK-01：补齐 CLI 归一逻辑路径到受控模块 detail_paths
--
-- 背景：CLI 请求 /agent/crm/customer/detail 在 AgentRiskMeterAspect 中归一为 /crm/customer/detail
--       （去掉 contextPath 与 /agent 前缀），jh-risk 按 risk_module.detail_paths 匹配受控模块。
--       若模块只配置了网页路径（如 /crm/custom/base/），CLI 详情会匹配不到模块而被当作“不受控”放行。
--
-- 适用范围：客户、供货商、产品、邮件四类现有受控模块，只追加 CLI 逻辑路径，不覆盖已有配置。
-- 幂等：重复执行不会重复追加。
--
-- 执行前请人工核对：
--   1. 各组织模块名称（module_name）可能不同，本脚本按常见名称匹配，未命中的组织需在风控管理端手工补充；
--   2. detail_paths 采用“前缀/startsWith”匹配，追加 /crm/customer/detail 不会影响网页既有路径；
--   3. 阈值、冷却时长、列表日上限为待确认参数，不在本脚本写死。
-- =====================================================================================

-- 客户：CLI 逻辑路径 /crm/customer/detail
UPDATE risk_module
SET detail_paths = CASE
                       WHEN detail_paths IS NULL OR detail_paths = '' THEN '/crm/customer/detail'
                       WHEN detail_paths LIKE '%/crm/customer/detail%' THEN detail_paths
                       ELSE CONCAT(detail_paths, ',/crm/customer/detail')
    END
WHERE delete_flag = 0
  AND module_name IN ('客户管理', '客户档案', '客户');

-- 供货商：CLI 逻辑路径 /bp/supplier/detail
UPDATE risk_module
SET detail_paths = CASE
                       WHEN detail_paths IS NULL OR detail_paths = '' THEN '/bp/supplier/detail'
                       WHEN detail_paths LIKE '%/bp/supplier/detail%' THEN detail_paths
                       ELSE CONCAT(detail_paths, ',/bp/supplier/detail')
    END
WHERE delete_flag = 0
  AND module_name IN ('供货商管理', '供应商管理', '供货商档案', '供货商', '供应商');

-- 产品：CLI 逻辑路径 /product/detail
UPDATE risk_module
SET detail_paths = CASE
                       WHEN detail_paths IS NULL OR detail_paths = '' THEN '/product/detail'
                       WHEN detail_paths LIKE '%/product/detail%' THEN detail_paths
                       ELSE CONCAT(detail_paths, ',/product/detail')
    END
WHERE delete_flag = 0
  AND module_name IN ('产品管理', '产品档案', '产品');

-- 邮件：CLI 逻辑路径 /mail/detail（邮件详情按 mail:{mailId} 走详情计数，阈值与模块归属待业务确认）
UPDATE risk_module
SET detail_paths = CASE
                       WHEN detail_paths IS NULL OR detail_paths = '' THEN '/mail/detail'
                       WHEN detail_paths LIKE '%/mail/detail%' THEN detail_paths
                       ELSE CONCAT(detail_paths, ',/mail/detail')
    END
WHERE delete_flag = 0
  AND module_name IN ('邮件管理', '邮件', '邮箱管理');
