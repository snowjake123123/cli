-- 配置数据可重跑；须在01/02之后、新代码恢复写入之前执行。
-- 分类初始化完成后须执行 temp-contract-05-category-code-history.sql 同步编号流水，再恢复写入。
START TRANSACTION;

-- 固定业务分类：旧分类不改名、不删除、不迁移关联。
INSERT INTO sys_contract_category
    (category_id,category_code,category_cn_name,category_en_name,parent_id,contract_type,sort,is_init,is_enabled,
     org_id,tenant_id,delete_flag,create_by,create_time,update_by,update_time)
SELECT UUID_SHORT(),CONCAT('YWHT-',DATE_FORMAT(NOW(),'%y%m'),'-',LPAD(p.sort,3,'0')),p.name,p.en_name,0,2,p.sort,1,1,o.org_id,o.tenant_id,0,-1,NOW(),-1,NOW()
FROM sys_organization o
CROSS JOIN (
    SELECT 'CONTRACT_SALE' AS code,'销售合同' AS name,'Sales contract' AS en_name,1 AS sort
    UNION ALL SELECT 'CONTRACT_PURCHASE','采购合同','Purchase contract',2
    UNION ALL SELECT 'CONTRACT_OUTSOURCING','委外合同','Outsourcing contract',3
) p
WHERE o.delete_flag=0 AND NOT EXISTS (
    SELECT 1 FROM sys_contract_category c
    WHERE c.tenant_id=o.tenant_id AND c.org_id=o.org_id AND c.contract_type=2
      AND (c.category_code=p.code
           OR c.category_code REGEXP CONCAT('^YWHT-[0-9]{4}-',LPAD(p.sort,3,'0'),'$'))
);

-- 行政/商务各自预置七类，可启停、增删；保留现有分类和默认未分组。
INSERT INTO sys_contract_category
    (category_id,category_code,category_cn_name,category_en_name,parent_id,contract_type,sort,is_init,is_enabled,
     org_id,tenant_id,delete_flag,create_by,create_time,update_by,update_time)
SELECT UUID_SHORT(),CONCAT(t.prefix,'-',DATE_FORMAT(NOW(),'%y%m'),'-',LPAD(p.n,3,'0')),p.name,p.en_name,0,t.type,p.n,0,1,o.org_id,o.tenant_id,0,-1,NOW(),-1,NOW()
FROM sys_organization o
CROSS JOIN (SELECT 1 AS type,'XZHT' AS prefix UNION ALL SELECT 3,'SWHT') t
CROSS JOIN (
    SELECT 1 AS n,'销售协议类' AS name,'Sales agreements' AS en_name
    UNION ALL SELECT 2,'采购协议类','Purchase agreements'
    UNION ALL SELECT 3,'委外/框架协议类','Outsourcing and framework agreements'
    UNION ALL SELECT 4,'营销推广类','Marketing'
    UNION ALL SELECT 5,'商务办公工具类','Business office tools'
    UNION ALL SELECT 6,'房屋租赁类','Property leases'
    UNION ALL SELECT 7,'物业类','Property management'
) p
WHERE o.delete_flag=0 AND NOT EXISTS (
    SELECT 1 FROM sys_contract_category c WHERE c.tenant_id=o.tenant_id AND c.org_id=o.org_id
    AND c.contract_type=t.type
    -- 兼容旧预置编码与往月编码，跨月重跑不重复初始化。
    AND (c.category_code=CONCAT('CONTRACT_PRESET_',p.n)
         OR c.category_code REGEXP CONCAT('^',t.prefix,'-[0-9]{4}-',LPAD(p.n,3,'0'),'$'))
);

-- 新权限不自动授予角色。下载保留现有角色绑定，调整为高级限制按钮。
UPDATE sys_menu SET btn_type=2 WHERE permission IN (
    'fms:contract:business:download','fms:contract:administrative:download','fms:contract:commercial:download'
);
INSERT INTO sys_menu
    (menu_id,menu_name,parent_id,parent_ids,btn_flag,btn_type,menu_type,order_num,request_path,is_frame,delete_flag,permission,create_by,create_time,update_by,update_time)
SELECT UUID_SHORT(),a.name,p.menu_id,CONCAT(COALESCE(p.parent_ids,''),p.menu_id,','),a.action,2,2,a.sort,
       a.path,1,0,CONCAT(p.permission,':',a.action),-1,NOW(),-1,NOW()
FROM sys_menu p CROSS JOIN (
    SELECT 'archive' AS action,'归档' AS name,80 AS sort,'/system/contract/archive' AS path
    UNION ALL SELECT 'unarchive','取消归档',81,'/system/contract/unarchive'
    UNION ALL SELECT 'recycle','回收站',82,'/system/contract/page'
    UNION ALL SELECT 'restore','恢复',83,'/system/contract/restore'
) a
WHERE p.permission IN ('fms:contract:business','fms:contract:administrative','fms:contract:commercial')
AND NOT EXISTS (SELECT 1 FROM sys_menu x WHERE x.permission=CONCAT(p.permission,':',a.action));

-- 版本可用与角色授权分开：仅继承父菜单已开放的版本，不添加角色授权。
INSERT INTO sys_pv_menu (pv_id,menu_id)
SELECT pm.pv_id,c.menu_id FROM sys_menu c
JOIN sys_menu p ON p.menu_id=c.parent_id
JOIN sys_pv_menu pm ON pm.menu_id=p.menu_id
WHERE p.permission IN ('fms:contract:business','fms:contract:administrative','fms:contract:commercial')
AND c.permission IN (CONCAT(p.permission,':archive'),CONCAT(p.permission,':unarchive'),CONCAT(p.permission,':recycle'),CONCAT(p.permission,':restore'))
AND NOT EXISTS (SELECT 1 FROM sys_pv_menu x WHERE x.pv_id=pm.pv_id AND x.menu_id=c.menu_id);

-- 维护入口停用，历史分类仍由合同列表漏斗查询。
UPDATE sys_menu SET delete_flag=1 WHERE permission IN ('fms:contract:business:catagory','fms:contract:business:catagory:set');

-- 旧GET详情路径继续兼容，POST详情复用三类合同查看授权。
UPDATE sys_menu SET request_path=CONCAT(COALESCE(request_path,''),',/system/contract/detail')
WHERE permission IN ('fms:contract:business','fms:contract:administrative','fms:contract:commercial')
AND FIND_IN_SET('/system/contract/detail',COALESCE(request_path,''))=0;

UPDATE sys_rule_bill SET is_code_rule_enable=1
WHERE bill_code IN ('CONTRACT_ADMINISTRATIVE','CONTRACT_COMMERCIAL');

-- 全局内置模板由现有查询按当前租户组织投影，既覆盖旧组织也覆盖未来新组织。
-- 保留已存在的模板及自定义规则，不重置用户流水号。
INSERT INTO m_code_rule_bill
    (bill_id,module_id,sys_bill_id,bill_name,bill_key,code_unique_key,is_build_in,is_enabled,delete_flag,create_by,create_time,update_by,update_time)
SELECT UUID_SHORT(),r.module_id,r.id,r.bill_name,
       CASE r.bill_code WHEN 'CONTRACT_ADMINISTRATIVE' THEN 'XZHT' ELSE 'SWHT' END,
       MD5(CONCAT('contract-change:',r.bill_code)),1,0,0,-1,NOW(),-1,NOW()
FROM sys_rule_bill r WHERE r.bill_code IN ('CONTRACT_ADMINISTRATIVE','CONTRACT_COMMERCIAL')
AND NOT EXISTS (SELECT 1 FROM m_code_rule_bill m WHERE m.sys_bill_id=r.id);

INSERT INTO m_code_rule_segment
    (segment_id,bill_id,segment_order,segment_type,segment_value,segment_level,reset_cycle,segment_separator,unique_segment_key)
SELECT UUID_SHORT(),m.bill_id,s.n,s.type,
       CASE s.n WHEN 1 THEN m.bill_key WHEN 2 THEN 'yyMMdd' ELSE '6' END,
       CASE WHEN s.n IN (2,3) THEN 2 END,
       CASE WHEN s.n=3 THEN 1 END,
       CASE WHEN s.n<3 THEN '-' ELSE '' END,
       MD5(CONCAT(m.code_unique_key,':',s.n))
FROM m_code_rule_bill m JOIN sys_rule_bill r ON r.id=m.sys_bill_id
CROSS JOIN (SELECT 1 AS n,1 AS type UNION ALL SELECT 2,2 UNION ALL SELECT 3,3) s
WHERE r.bill_code IN ('CONTRACT_ADMINISTRATIVE','CONTRACT_COMMERCIAL')
AND m.code_unique_key=MD5(CONCAT('contract-change:',r.bill_code))
AND NOT EXISTS (SELECT 1 FROM m_code_rule_segment e WHERE e.bill_id=m.bill_id AND e.segment_order=s.n);

-- 已有自定义启用规则的组织关闭新引入的默认模板，避免同一组织匹配两套规则。
INSERT INTO sys_build_in_data_relate (id,data_type,data_id,is_enabled,is_default,tenant_id,org_id,sort)
SELECT UUID_SHORT(),4,m.bill_id,1,0,b.tenant_id,b.org_id,0
FROM m_code_rule_bill m JOIN sys_rule_bill r ON r.id=m.sys_bill_id
JOIN sys_code_rule_bill b ON b.sys_bill_id=r.id AND b.delete_flag=0 AND b.is_enabled=0
WHERE r.bill_code IN ('CONTRACT_ADMINISTRATIVE','CONTRACT_COMMERCIAL')
AND m.code_unique_key=MD5(CONCAT('contract-change:',r.bill_code))
AND NOT EXISTS (SELECT 1 FROM sys_build_in_data_relate x WHERE x.org_id=b.org_id AND x.tenant_id=b.tenant_id AND x.data_type=4 AND x.data_id=m.bill_id)
GROUP BY m.bill_id,b.tenant_id,b.org_id;

COMMIT;
