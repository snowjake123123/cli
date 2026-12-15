-- =====================================================================================
-- 【风控管理-脚本合集】06_受控模块与梯次：风险模块初始化 + 全局梯次基线说明
-- =====================================================================================
-- 目标库：dev-risk（risk_module / risk_global_tier 为风控独立库表）
-- 来源文件：
--   1. verify/risk_module_build.py     # 客户档案 / 内销订单 受控模块（含 redis 缓存清理，未收入 SQL）
--   2. verify/risk_add_mail_module.py  # 邮件收信 受控模块（网关转发后 requestUri 格式，见下）
--   3. verify/risk_add_chat_module.py  # 企业聊天 受控模块
-- 说明：
--   - detail_paths 以「网关剥离 /api 前缀后转发给 jh-risk 的 requestUri」格式书写（与 RiskCheckService 匹配一致）。
--   - 下面 org_id/tenant_id 为 dev 主测试环境（1762389874142502912 / 1762389873983119360），
--     其他环境请替换为对应组织/租户，或通过管理端“风控配置”页面新增模块（脚本仅作初始化示例）。
--   - 幂等：INSERT ... ON DUPLICATE KEY UPDATE（按 module_id 主键与 uk_tenant_org_menu 唯一键）。
-- =====================================================================================
SET NAMES utf8mb4;

-- -------------------------------------------------------------------------------------
-- 1) 受控模块示例（菜单ID对应 sys_menu.menu_id，见 dev1-erp）
-- -------------------------------------------------------------------------------------
INSERT INTO risk_module
    (module_id, menu_id, module_name, default_limit, enabled, force_monitor, detail_paths,
     remarks, org_id, tenant_id, delete_flag)
VALUES
    -- 客户档案（菜单 1803357982669602816）；detail_paths 含 APP 端路径（/app/crm/detail/**，
    -- APP 端模块前缀与 Web 不同：Web=/crm/custom/base，APP=/app/crm）
    (2085181240908559001, 1803357982669602816, '客户档案', 5, 1, 0,
     '/crm/custom/base/detail/**,/crm/custom/base/auth/check/detail/**,/app/crm/detail/**',
     '客户档案详情类接口，经网关风控统一监控', 1762389874142502912, 1762389873983119360, 0),
    -- 内销订单（菜单 1640280677807882242）
    (2085181240908559002, 1640280677807882242, '内销订单', 5, 1, 0,
     '/biz/domestic_order/detail/**,/biz/export/order/base/detail/**,/biz/ecommerce/order/detail/**',
     '内销订单详情类接口', 1762389874142502912, 1762389873983119360, 0),
    -- 邮件收信（jh-mail 服务，菜单 1631122626647961601；网关 /api/mail/** -> /mail/**）
    (2085181240908559003, 1631122626647961601, '邮件收信', 5, 1, 0,
     '/mail/box/detail/**,/mail/box/detail/*/*/info,/app/mail/receive/detail/**,/mail/eml/export/**,/mail/box/history,/mail/receive/*/uid/**,/mail/receive/*/messageId/**',
     '邮件服务(jh-mail)详情类接口', 1762389874142502912, 1762389873983119360, 0),
    -- 企业聊天（jh-chat 服务，菜单 1989223187986972672；网关 /api/chat/** -> /chat/**）
    (2085181240908559004, 1989223187986972672, '企业聊天', 5, 1, 0,
     '/chat/contact/detail/**,/chat/messages/search/**,/chat/messages/union/search/**,/chat/files/**,/chat/account/detail/**',
     '聊天服务(jh-chat)HTTP 查看/搜索/文件类接口', 1762389874142502912, 1762389873983119360, 0)
ON DUPLICATE KEY UPDATE
    module_name   = VALUES(module_name),
    detail_paths  = VALUES(detail_paths),
    default_limit = VALUES(default_limit),
    enabled       = VALUES(enabled),
    delete_flag   = 0;

-- -------------------------------------------------------------------------------------
-- 2) 全局梯次基线（租户+组织内单例）
--    说明：一般由管理端「风控配置-梯次」页面维护；此处给出默认占位行，
--          base_limit 为兜底基础限额，梯次明细(risk_global_tier_item)按业务配置，
--          不建议脚本硬编码测试值（如 trigger_value=1 之类仅为验证用）。
-- -------------------------------------------------------------------------------------
-- 若当前租户+组织尚无基线则插入默认行（id 请按环境替换为雪花唯一值）
-- INSERT IGNORE INTO risk_global_tier
--     (tier_id, base_limit, notify_channels, unlock_policy, force_unlock_hours, enabled,
--      org_id, tenant_id, delete_flag)
-- VALUES (2085181240908558010, 100, 'STATION,EMAIL', 'DAWN', 2, 1,
--         1762389874142502912, 1762389873983119360, 0);

-- -------------------------------------------------------------------------------------
-- 3) 校验
-- -------------------------------------------------------------------------------------
SELECT module_id, menu_id, module_name, default_limit, enabled, detail_paths
  FROM risk_module WHERE delete_flag=0 ORDER BY module_id;
SELECT tier_id, base_limit, notify_channels, unlock_policy, enabled
  FROM risk_global_tier WHERE delete_flag=0;