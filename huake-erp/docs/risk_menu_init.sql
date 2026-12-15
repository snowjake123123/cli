REPLACE INTO sys_menu (menu_id,parent_id,parent_ids,menu_name,menu_type,permission,order_num,is_frame,delete_flag) VALUES
  (2084839754758443019,16,'0,16','风险控制',0,NULL,60,1,0),
  (2084839754758443020,2084839754758443019,'0,16,2084839754758443019','风控-模块与梯次',1,'risk:module:page',10,1,0),
  (2084839754758443021,2084839754758443019,'0,16,2084839754758443019','风控-白名单',1,'risk:whitelist:page',20,1,0),
  (2084839754758443022,2084839754758443019,'0,16,2084839754758443019','风控-事件记录',1,'risk:event:page',30,1,0),
  (2084839754758443023,2084839754758443019,'0,16,2084839754758443019','风控-统计看板',1,'risk:analysis:page',40,1,0);


-- 给企业版、旗舰版总经理角色权限
REPLACE
    into sys_role_menu
    (SELECT role.role_id,
            menu.menu_id,
            1,
            role.tenant_id
     FROM sys_menu menu,
          sys_role role
     WHERE menu.menu_id in
           (2084839754758443019,2084839754758443020,2084839754758443021,2084839754758443022,2084839754758443023
               )
       and role.tenant_id IN (SELECT tenant_id FROM sys_tenant_expansion WHERE pv_id IN (2, 6))
       AND (role.role_code = 'GENERAL_MANAGER'));

-- 添加版本
-- 企业版 和旗舰版
REPLACE
    into sys_pv_menu (pv_id, menu_id)
select pv.pv_id, menu_id
from (
         select 2 as pv_id
         union all
         select 6 as pv_id
     ) pv,
     sys_menu
where menu_id in (2084839754758443019,2084839754758443020,2084839754758443021,2084839754758443022,2084839754758443023);