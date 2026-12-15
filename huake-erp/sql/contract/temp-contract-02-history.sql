-- 仅在停写窗口内、01-DDL 成功后执行。不得在新代码已恢复写入后重跑历史标记。
-- 01 通过列默认0标记原有全部记录；此处不更新任何编号、名称、分类或附件归属。
START TRANSACTION;

UPDATE sys_contract SET prepared_by = create_by
WHERE record_source = 0 AND prepared_by IS NULL;

-- 仅使用当前有效流程中的真实发起人，不能以制单人或审批人冒充提交人。
UPDATE sys_contract c
JOIN (
    SELECT form_id,bill_type,org_id,tenant_id,user_id,
           ROW_NUMBER() OVER (PARTITION BY tenant_id,org_id,bill_type,form_id ORDER BY start_time DESC,id DESC) AS rn
    FROM pcs_hi_execution
    WHERE is_enabled = 1 AND user_id IS NOT NULL AND user_id <> 0
) p ON p.form_id = c.bill_id AND p.bill_type = c.bill_type AND p.org_id = c.org_id AND p.tenant_id = c.tenant_id AND p.rn = 1
SET c.submit_by = p.user_id
WHERE c.record_source = 0 AND c.contract_type = 2 AND c.submit_by IS NULL;

COMMIT;

-- 此后新增默认属于新规则，应用仍显式赋值1/2，不开放前端赋值。
ALTER TABLE sys_contract ALTER COLUMN record_source SET DEFAULT 1;
