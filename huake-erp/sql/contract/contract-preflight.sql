-- 全部为只读盘点。记录结果与导出备份后，再执行 temp-contract-* 迁移。
SELECT VERSION() AS mysql_version;
SELECT contract_type,delete_flag,COUNT(*) AS cnt FROM sys_contract GROUP BY contract_type,delete_flag;
SELECT tenant_id,org_id,bill_type,bill_id,COUNT(*) AS cnt
FROM sys_contract WHERE contract_type=2 AND delete_flag=0 AND bill_id IS NOT NULL AND bill_id<>0
GROUP BY tenant_id,org_id,bill_type,bill_id HAVING COUNT(*)>1;
SELECT contract_id,tenant_id,org_id,bill_type,bill_id FROM sys_contract
WHERE contract_type=2 AND (bill_id IS NULL OR bill_id=0 OR bill_type NOT IN (3,12,13,112) OR bill_type IS NULL);
-- 有来源ID但主记录缺失、已删除或不属于同一组织/租户，单独核查，不能猜测重新绑定。
SELECT c.contract_id,c.tenant_id,c.org_id,c.bill_type,c.bill_id
FROM sys_contract c
LEFT JOIN biz_domestic_order_base d ON c.bill_type=12 AND c.bill_id=d.order_id AND c.tenant_id=d.tenant_id AND c.org_id=d.org_id AND d.delete_flag=0
LEFT JOIN biz_export_order_base e ON c.bill_type=13 AND c.bill_id=e.id AND c.tenant_id=e.tenant_id AND c.org_id=e.org_id AND e.delete_flag=0
LEFT JOIN biz_purchase_order_base p ON c.bill_type=3 AND c.bill_id=p.order_id AND c.tenant_id=p.tenant_id AND c.org_id=p.org_id AND p.delete_flag=0
LEFT JOIN pm_outsourcing_order o ON c.bill_type=112 AND c.bill_id=o.order_id AND c.tenant_id=o.tenant_id AND c.org_id=o.org_id AND o.delete_flag=0
WHERE c.contract_type=2 AND c.bill_type IN (3,12,13,112) AND c.bill_id IS NOT NULL AND c.bill_id<>0
AND COALESCE(d.order_id,e.id,p.order_id,o.order_id) IS NULL;
SELECT tenant_id,org_id,contract_type,contract_code,COUNT(*) AS cnt FROM sys_contract
WHERE delete_flag=0 GROUP BY tenant_id,org_id,contract_type,contract_code HAVING COUNT(*)>1;
SELECT contract_id FROM sys_contract WHERE tenant_id IS NULL OR org_id IS NULL OR delete_flag IS NULL;
SELECT r.related_id,r.obj_id,r.file_id FROM sys_file_related r LEFT JOIN sys_contract c ON c.contract_id=r.obj_id
WHERE r.obj_type IN (27,28,29) AND c.contract_id IS NULL;
SELECT r.related_id,r.obj_id,r.file_id FROM sys_file_related r LEFT JOIN sys_file f ON f.file_id=r.file_id
WHERE r.obj_type IN (27,28,29) AND (f.file_id IS NULL OR f.delete_flag<>0);
SELECT INDEX_NAME,NON_UNIQUE,GROUP_CONCAT(COLUMN_NAME ORDER BY SEQ_IN_INDEX) AS index_columns
FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='sys_contract'
GROUP BY INDEX_NAME,NON_UNIQUE;
SELECT r.bill_code,m.bill_id,m.code_unique_key,COUNT(s.segment_id) AS segment_count
FROM sys_rule_bill r LEFT JOIN m_code_rule_bill m ON m.sys_bill_id=r.id
LEFT JOIN m_code_rule_segment s ON s.bill_id=m.bill_id
WHERE r.bill_code IN ('CONTRACT_ADMINISTRATIVE','CONTRACT_COMMERCIAL')
GROUP BY r.bill_code,m.bill_id,m.code_unique_key;
SELECT COUNT(*) AS contract_count FROM sys_contract;
SELECT COUNT(*) AS category_relation_count FROM sys_contract_category_relation;
SELECT COUNT(*) AS attachment_relation_count FROM sys_file_related WHERE obj_type IN (27,28,29);
