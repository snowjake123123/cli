-- 上线后只读检查；下面违规计数应为0，历史重复合同不要求清零。
SELECT COUNT(*) AS invalid_new_business_contracts FROM sys_contract
WHERE record_source IN (1,2) AND contract_type=2 AND (bill_type NOT IN (3,12,13,112) OR bill_type IS NULL OR bill_id IS NULL OR bill_id=0);
SELECT tenant_id,org_id,bill_type,bill_id,COUNT(*) AS cnt FROM sys_contract
WHERE record_source IN (1,2) AND contract_type=2 AND delete_flag=0
GROUP BY tenant_id,org_id,bill_type,bill_id HAVING COUNT(*)>1;
SELECT n.contract_id,l.contract_id AS legacy_id FROM sys_contract n JOIN sys_contract l
ON n.tenant_id=l.tenant_id AND n.org_id=l.org_id AND n.bill_type=l.bill_type AND n.bill_id=l.bill_id
WHERE n.contract_type=2 AND n.record_source IN (1,2) AND n.delete_flag=0
AND l.contract_type=2 AND l.record_source=0 AND l.delete_flag=0;
SELECT COUNT(*) AS archived_in_recycle FROM sys_contract WHERE archive_status=1 AND delete_flag=1;
SELECT tenant_id,org_id,contract_type,contract_code,COUNT(*) AS cnt FROM sys_contract
WHERE delete_flag=0 GROUP BY tenant_id,org_id,contract_type,contract_code HAVING COUNT(*)>1;
SELECT contract_type,record_source,delete_flag,COUNT(*) AS cnt FROM sys_contract GROUP BY contract_type,record_source,delete_flag;
SELECT COUNT(*) AS contract_count FROM sys_contract;
SELECT COUNT(*) AS category_relation_count FROM sys_contract_category_relation;
SELECT COUNT(*) AS attachment_relation_count FROM sys_file_related WHERE obj_type IN (27,28,29);
