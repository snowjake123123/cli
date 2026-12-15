-- =============================================================
-- 广告管理菜单「暂无权限」诊断脚本
-- 适用库：用户中心数据库（sys_menu / sys_role_menu / sys_pv_menu / sys_tenant_menu / sys_role / sys_tenant_expansion / sys_user_role 所在库）
-- 用途：定位为什么总经理已授权、前端仍拦截 /ad/apply /ad/ledger /ad/consumption
-- 说明：前端拦截只是表象；根因是后端 getInfo 返回的 menuList 没有 ad:apply:page 等权限码，
--       导致路由未注册（router.hasRoute 为 false）。
--       后端 queryUserMenuByUserId 要求：菜单既在 sys_role_menu 授权，又在
--       sys_pv_menu(按租户pv) 或 sys_tenant_menu(按租户) 登记，才会进入 menuList。
-- =============================================================

-- A. 菜单定义本身对不对（重点看 permission 是否真的是 ad:apply:page，而不只是 menu_id 在）
--    若 permission 不对或为 NULL：说明 INSERT IGNORE 撞了已存在的 menu_id 被静默跳过，需换 menu_id 重插
SELECT menu_id, menu_name, menu_type, permission, delete_flag
FROM sys_menu
WHERE menu_id IN (1881000000011,1881000000012,1881000000013);

-- B. 总经理角色是否真的挂上这三个菜单
--    若没数据：角色授权未写入（确认 GM 实际 role_code，确认 sys_user_role 把该用户绑到了 GENERAL_MANAGER 角色）
SELECT r.role_code, r.tenant_id, sm.menu_id, sm.permission
FROM sys_role_menu srm
JOIN sys_role r ON r.role_id = srm.role_id
JOIN sys_menu sm ON sm.menu_id = srm.menu_id
WHERE sm.permission IN ('ad:apply:page','ad:ledger:page','ad:consumption:page');

-- C. 版本门禁：这三个菜单的 pv 覆盖情况
--    看 pv_id 列（你授权脚本只插了 2 和 6）
SELECT spm.pv_id, sm.permission
FROM sys_pv_menu spm
JOIN sys_menu sm ON sm.menu_id = spm.menu_id
WHERE sm.permission IN ('ad:apply:page','ad:ledger:page','ad:consumption:page');

-- D. 总经理角色所在租户的实际 pv
--    若 D 的 pv_id 与 C 的 pv_id 对不上（例如 D 是 3/4，C 只有 2/6），就是元凶
SELECT DISTINCT ste.tenant_id, ste.pv_id
FROM sys_tenant_expansion ste
WHERE ste.tenant_id IN (SELECT r.tenant_id FROM sys_role r WHERE r.role_code='GENERAL_MANAGER');

-- =============================================================
-- 判读与修复
--   A.permission 不对        → 换一批不冲突的 menu_id 重跑 ad_menu_button_init.sql（INSERT IGNORE 撞 id 被跳过）
--   B 没数据                → 补 sys_role_menu 授权（确认 role_code / sys_user_role 绑定）
--   C、D 的 pv_id 对不上     → 二选一：
--       ① 给正确 pv 补 sys_pv_menu：
--          INSERT INTO sys_pv_menu (pv_id, menu_id)
--          SELECT {正确pv_id}, menu_id FROM sys_menu
--          WHERE menu_id IN (1881000000011,1881000000012,1881000000013);
--       ② 直接绑定 GM 实际租户，绕过 pv 校验：
--          INSERT INTO sys_tenant_menu (tenant_id, menu_id)
--          SELECT ste.tenant_id, sm.menu_id
--          FROM sys_tenant_expansion ste, sys_menu sm
--          WHERE ste.tenant_id IN (SELECT r.tenant_id FROM sys_role r WHERE r.role_code='GENERAL_MANAGER')
--            AND sm.menu_id IN (1881000000011,1881000000012,1881000000013);
--   注意：menuList 在登录时拉取，任何授权/菜单改动后需【彻底退出重新登录】才生效。
-- =============================================================
