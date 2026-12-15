-- =====================================================================
-- 风控-事件记录「解锁」受控按钮  生成时间 2026-08-06 09:43:22
-- 说明：sys_menu 为全局表(无 tenant_id)；menu_type 2=按钮
--       前端在「解锁」按钮上加 v-if="checkPermi(['risk:event:unlock'])" 控制显隐
-- =====================================================================
SET NAMES utf8mb4;

-- 1) 建按钮型菜单（幂等）
INSERT IGNORE INTO sys_menu (menu_id,parent_id,parent_ids,menu_name,menu_type,permission,order_num,is_frame,delete_flag) VALUES
  (2084839754758443034,2084839754758443022,'0,16,2084839754758443019,2084839754758443022','事件记录-解锁',2,'risk:event:unlock',1,1,0);

-- 2) 授权 dev 测试租户(1762389873983119360)全部「总经理」角色
INSERT IGNORE INTO sys_role_menu (role_id,menu_id,is_system_created_show,tenant_id)
SELECT role_id, 2084839754758443034, 1, tenant_id FROM sys_role
  WHERE tenant_id = 1762389873983119360 AND role_name = '总经理' AND delete_flag = 0;

-- 3) 授权 企业版(2)+旗舰版(6) 全部 GENERAL_MANAGER
REPLACE INTO sys_role_menu
SELECT role.role_id, 2084839754758443034, 1, role.tenant_id
FROM sys_menu menu, sys_role role
WHERE menu.menu_id = 2084839754758443034
  AND role.tenant_id IN (SELECT tenant_id FROM sys_tenant_expansion WHERE pv_id IN (2,6))
  AND (role.role_code = 'GENERAL_MANAGER');

-- 4) 版本可见性：企业版(2) + 旗舰版(6)
REPLACE INTO sys_pv_menu (pv_id, menu_id)
SELECT pv.pv_id, 2084839754758443034
FROM (SELECT 2 AS pv_id UNION ALL SELECT 6 AS pv_id) pv;

-- 5) 校验
SELECT menu_id,menu_name,parent_id,menu_type,permission,order_num FROM sys_menu WHERE menu_id=2084839754758443034;
SELECT COUNT(DISTINCT tenant_id) tenants, COUNT(*) roles FROM sys_role_menu WHERE menu_id=2084839754758443034;
SELECT pv_id,menu_id FROM sys_pv_menu WHERE menu_id=2084839754758443034;