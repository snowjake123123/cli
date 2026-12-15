-- 新版打印：入职、转正、调动、离职接入（2026-11-18）。
-- 在原有「打印」按钮组下加打印预览、批量打印、查看模板、设计模板；开放给按钮组所在的版本，已有该按钮组的总经理角色补授权。
-- 只补缺失的，可重复执行。其他角色由租户在「角色权限」里勾选。

-- ---------- 入职管理 ----------
SET @grp = (SELECT menu_id FROM sys_menu WHERE permission = 'hr:employee:relation:onboard:print:group' AND delete_flag = 0 LIMIT 1);
SET @grp_ids = (SELECT CONCAT(parent_ids, ',', menu_id) FROM sys_menu WHERE menu_id = @grp);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003101, '打印预览', @grp, @grp_ids, NULL, 1, 2, 30, NULL, 1, 0, 'hr:employee:relation:onboard:print:single', '入职管理-新版打印-打印预览', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:onboard:print:single' AND delete_flag = 0);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003102, '批量打印', @grp, @grp_ids, NULL, 2, 2, 40, NULL, 1, 0, 'hr:employee:relation:onboard:print:batch', '入职管理-新版打印-批量打印', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:onboard:print:batch' AND delete_flag = 0);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003103, '查看模板', @grp, @grp_ids, NULL, 1, 2, 50, NULL, 1, 0, 'hr:employee:relation:onboard:print:template:view', '入职管理-新版打印-查看模板', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:onboard:print:template:view' AND delete_flag = 0);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003104, '设计模板', @grp, @grp_ids, NULL, 2, 2, 60, NULL, 1, 0, 'hr:employee:relation:onboard:print:template:design', '入职管理-新版打印-设计模板', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:onboard:print:template:design' AND delete_flag = 0);

INSERT IGNORE INTO sys_pv_menu (pv_id, menu_id)
SELECT pm.pv_id, m.menu_id FROM sys_pv_menu pm
JOIN sys_menu m ON m.parent_id = pm.menu_id AND m.delete_flag = 0 AND m.permission IN ('hr:employee:relation:onboard:print:single', 'hr:employee:relation:onboard:print:batch', 'hr:employee:relation:onboard:print:template:view', 'hr:employee:relation:onboard:print:template:design')
WHERE pm.menu_id = @grp;

INSERT INTO sys_role_menu (role_id, menu_id, is_system_created_show, tenant_id)
SELECT sr.role_id, m.menu_id, 1, sr.tenant_id FROM sys_role sr
JOIN sys_role_menu g ON g.role_id = sr.role_id AND g.menu_id = @grp
JOIN sys_menu m ON m.parent_id = @grp AND m.delete_flag = 0 AND m.permission IN ('hr:employee:relation:onboard:print:single', 'hr:employee:relation:onboard:print:batch', 'hr:employee:relation:onboard:print:template:view', 'hr:employee:relation:onboard:print:template:design')
WHERE sr.role_type = 2 AND sr.delete_flag = 0
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu t WHERE t.role_id = sr.role_id AND t.menu_id = m.menu_id AND t.tenant_id = sr.tenant_id);

-- ---------- 转正管理 ----------
SET @grp = (SELECT menu_id FROM sys_menu WHERE permission = 'hr:employee:relation:regular:print:group' AND delete_flag = 0 LIMIT 1);
SET @grp_ids = (SELECT CONCAT(parent_ids, ',', menu_id) FROM sys_menu WHERE menu_id = @grp);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003201, '打印预览', @grp, @grp_ids, NULL, 1, 2, 30, NULL, 1, 0, 'hr:employee:relation:regular:print:single', '转正管理-新版打印-打印预览', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:regular:print:single' AND delete_flag = 0);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003202, '批量打印', @grp, @grp_ids, NULL, 2, 2, 40, NULL, 1, 0, 'hr:employee:relation:regular:print:batch', '转正管理-新版打印-批量打印', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:regular:print:batch' AND delete_flag = 0);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003203, '查看模板', @grp, @grp_ids, NULL, 1, 2, 50, NULL, 1, 0, 'hr:employee:relation:regular:print:template:view', '转正管理-新版打印-查看模板', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:regular:print:template:view' AND delete_flag = 0);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003204, '设计模板', @grp, @grp_ids, NULL, 2, 2, 60, NULL, 1, 0, 'hr:employee:relation:regular:print:template:design', '转正管理-新版打印-设计模板', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:regular:print:template:design' AND delete_flag = 0);

INSERT IGNORE INTO sys_pv_menu (pv_id, menu_id)
SELECT pm.pv_id, m.menu_id FROM sys_pv_menu pm
JOIN sys_menu m ON m.parent_id = pm.menu_id AND m.delete_flag = 0 AND m.permission IN ('hr:employee:relation:regular:print:single', 'hr:employee:relation:regular:print:batch', 'hr:employee:relation:regular:print:template:view', 'hr:employee:relation:regular:print:template:design')
WHERE pm.menu_id = @grp;

INSERT INTO sys_role_menu (role_id, menu_id, is_system_created_show, tenant_id)
SELECT sr.role_id, m.menu_id, 1, sr.tenant_id FROM sys_role sr
JOIN sys_role_menu g ON g.role_id = sr.role_id AND g.menu_id = @grp
JOIN sys_menu m ON m.parent_id = @grp AND m.delete_flag = 0 AND m.permission IN ('hr:employee:relation:regular:print:single', 'hr:employee:relation:regular:print:batch', 'hr:employee:relation:regular:print:template:view', 'hr:employee:relation:regular:print:template:design')
WHERE sr.role_type = 2 AND sr.delete_flag = 0
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu t WHERE t.role_id = sr.role_id AND t.menu_id = m.menu_id AND t.tenant_id = sr.tenant_id);

-- ---------- 调动管理 ----------
SET @grp = (SELECT menu_id FROM sys_menu WHERE permission = 'hr:employee:relation:transfer:print:group' AND delete_flag = 0 LIMIT 1);
SET @grp_ids = (SELECT CONCAT(parent_ids, ',', menu_id) FROM sys_menu WHERE menu_id = @grp);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003301, '打印预览', @grp, @grp_ids, NULL, 1, 2, 30, NULL, 1, 0, 'hr:employee:relation:transfer:print:single', '调动管理-新版打印-打印预览', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:transfer:print:single' AND delete_flag = 0);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003302, '批量打印', @grp, @grp_ids, NULL, 2, 2, 40, NULL, 1, 0, 'hr:employee:relation:transfer:print:batch', '调动管理-新版打印-批量打印', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:transfer:print:batch' AND delete_flag = 0);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003303, '查看模板', @grp, @grp_ids, NULL, 1, 2, 50, NULL, 1, 0, 'hr:employee:relation:transfer:print:template:view', '调动管理-新版打印-查看模板', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:transfer:print:template:view' AND delete_flag = 0);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003304, '设计模板', @grp, @grp_ids, NULL, 2, 2, 60, NULL, 1, 0, 'hr:employee:relation:transfer:print:template:design', '调动管理-新版打印-设计模板', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:transfer:print:template:design' AND delete_flag = 0);

INSERT IGNORE INTO sys_pv_menu (pv_id, menu_id)
SELECT pm.pv_id, m.menu_id FROM sys_pv_menu pm
JOIN sys_menu m ON m.parent_id = pm.menu_id AND m.delete_flag = 0 AND m.permission IN ('hr:employee:relation:transfer:print:single', 'hr:employee:relation:transfer:print:batch', 'hr:employee:relation:transfer:print:template:view', 'hr:employee:relation:transfer:print:template:design')
WHERE pm.menu_id = @grp;

INSERT INTO sys_role_menu (role_id, menu_id, is_system_created_show, tenant_id)
SELECT sr.role_id, m.menu_id, 1, sr.tenant_id FROM sys_role sr
JOIN sys_role_menu g ON g.role_id = sr.role_id AND g.menu_id = @grp
JOIN sys_menu m ON m.parent_id = @grp AND m.delete_flag = 0 AND m.permission IN ('hr:employee:relation:transfer:print:single', 'hr:employee:relation:transfer:print:batch', 'hr:employee:relation:transfer:print:template:view', 'hr:employee:relation:transfer:print:template:design')
WHERE sr.role_type = 2 AND sr.delete_flag = 0
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu t WHERE t.role_id = sr.role_id AND t.menu_id = m.menu_id AND t.tenant_id = sr.tenant_id);

-- ---------- 离职管理 ----------
SET @grp = (SELECT menu_id FROM sys_menu WHERE permission = 'hr:employee:relation:leave:print:group' AND delete_flag = 0 LIMIT 1);
SET @grp_ids = (SELECT CONCAT(parent_ids, ',', menu_id) FROM sys_menu WHERE menu_id = @grp);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003401, '打印预览', @grp, @grp_ids, NULL, 1, 2, 30, NULL, 1, 0, 'hr:employee:relation:leave:print:single', '离职管理-新版打印-打印预览', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:leave:print:single' AND delete_flag = 0);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003402, '批量打印', @grp, @grp_ids, NULL, 2, 2, 40, NULL, 1, 0, 'hr:employee:relation:leave:print:batch', '离职管理-新版打印-批量打印', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:leave:print:batch' AND delete_flag = 0);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003403, '查看模板', @grp, @grp_ids, NULL, 1, 2, 50, NULL, 1, 0, 'hr:employee:relation:leave:print:template:view', '离职管理-新版打印-查看模板', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:leave:print:template:view' AND delete_flag = 0);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, parent_ids, btn_flag, btn_type, menu_type, order_num, request_path, is_frame, delete_flag, permission, remarks, create_time)
SELECT 2109810000000003404, '设计模板', @grp, @grp_ids, NULL, 2, 2, 60, NULL, 1, 0, 'hr:employee:relation:leave:print:template:design', '离职管理-新版打印-设计模板', NOW()
FROM DUAL WHERE @grp IS NOT NULL AND NOT EXISTS (SELECT 1 FROM sys_menu WHERE permission = 'hr:employee:relation:leave:print:template:design' AND delete_flag = 0);

INSERT IGNORE INTO sys_pv_menu (pv_id, menu_id)
SELECT pm.pv_id, m.menu_id FROM sys_pv_menu pm
JOIN sys_menu m ON m.parent_id = pm.menu_id AND m.delete_flag = 0 AND m.permission IN ('hr:employee:relation:leave:print:single', 'hr:employee:relation:leave:print:batch', 'hr:employee:relation:leave:print:template:view', 'hr:employee:relation:leave:print:template:design')
WHERE pm.menu_id = @grp;

INSERT INTO sys_role_menu (role_id, menu_id, is_system_created_show, tenant_id)
SELECT sr.role_id, m.menu_id, 1, sr.tenant_id FROM sys_role sr
JOIN sys_role_menu g ON g.role_id = sr.role_id AND g.menu_id = @grp
JOIN sys_menu m ON m.parent_id = @grp AND m.delete_flag = 0 AND m.permission IN ('hr:employee:relation:leave:print:single', 'hr:employee:relation:leave:print:batch', 'hr:employee:relation:leave:print:template:view', 'hr:employee:relation:leave:print:template:design')
WHERE sr.role_type = 2 AND sr.delete_flag = 0
  AND NOT EXISTS (SELECT 1 FROM sys_role_menu t WHERE t.role_id = sr.role_id AND t.menu_id = m.menu_id AND t.tenant_id = sr.tenant_id);
