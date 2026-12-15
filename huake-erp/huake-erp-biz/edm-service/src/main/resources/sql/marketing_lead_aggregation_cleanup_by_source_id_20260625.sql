-- 线索聚合按来源ID清理脚本
-- 用途：删除指定 source_id 下已导入的客户、线索以及聚合中间表数据，便于重复拉取/重复导入。
--
-- 使用说明：
-- 1. 先把 @source_id 改成待清理的来源ID。
-- 2. 先执行预览区，确认数量符合预期后，再执行删除区。
-- 3. 本脚本只会回溯 import_record 中 business_id 不为空的数据。
--    代码里“重复/失败”结果不会回填 business_id，因此不会误删系统里原有的判重命中数据。
-- 4. 本脚本覆盖聚合导入直接落库的主表、常见联系人/日志子表和聚合中间表。
--    如果这些客户/线索后续已经挂接订单、审批、附件等跨模块业务，请先单独评估再删。

SET @source_id = 2069664500543627265;

DROP TEMPORARY TABLE IF EXISTS tmp_lead_agg_source_scope;
DROP TEMPORARY TABLE IF EXISTS tmp_lead_agg_clue_ids;
DROP TEMPORARY TABLE IF EXISTS tmp_lead_agg_customer_ids;
DROP TEMPORARY TABLE IF EXISTS tmp_lead_agg_customer_contact_ids;

CREATE TEMPORARY TABLE tmp_lead_agg_source_scope AS
SELECT
    source_id,
    source_name,
    source_platform,
    import_target,
    tenant_id,
    org_id,
    last_receive_time,
    last_success_time,
    last_result_status
FROM marketing_lead_aggregation_source
WHERE source_id = @source_id;

CREATE TEMPORARY TABLE tmp_lead_agg_clue_ids AS
SELECT DISTINCT business_id AS clue_id
FROM marketing_lead_aggregation_import_record
WHERE source_id = @source_id
  AND business_type = 1
  AND business_id IS NOT NULL;

CREATE TEMPORARY TABLE tmp_lead_agg_customer_ids AS
SELECT DISTINCT business_id AS customer_id
FROM marketing_lead_aggregation_import_record
WHERE source_id = @source_id
  AND business_type = 2
  AND business_id IS NOT NULL;

CREATE TEMPORARY TABLE tmp_lead_agg_customer_contact_ids AS
SELECT DISTINCT sc.contact_id
FROM sys_contact sc
WHERE sc.module_name = 'Customer'
  AND sc.module_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

-- ====================
-- 预览区
-- ====================

SELECT
    source_id,
    source_name,
    source_platform,
    import_target,
    tenant_id,
    org_id,
    last_receive_time,
    last_success_time,
    last_result_status
FROM tmp_lead_agg_source_scope;

SELECT
    result_status,
    business_type,
    COUNT(*) AS record_count
FROM marketing_lead_aggregation_import_record
WHERE source_id = @source_id
GROUP BY result_status, business_type
ORDER BY result_status, business_type;

SELECT 'clue' AS business_type, COUNT(*) AS business_count
FROM tmp_lead_agg_clue_ids
UNION ALL
SELECT 'customer' AS business_type, COUNT(*) AS business_count
FROM tmp_lead_agg_customer_ids
UNION ALL
SELECT 'customer_contact' AS business_type, COUNT(*) AS business_count
FROM tmp_lead_agg_customer_contact_ids;

SELECT 'receive_lead' AS table_name, COUNT(*) AS row_count
FROM marketing_lead_aggregation_receive_lead
WHERE source_id = @source_id
UNION ALL
SELECT 'receive_log' AS table_name, COUNT(*) AS row_count
FROM marketing_lead_aggregation_receive_log
WHERE source_id = @source_id
UNION ALL
SELECT 'sync_history' AS table_name, COUNT(*) AS row_count
FROM marketing_lead_aggregation_sync_history
WHERE source_id = @source_id
UNION ALL
SELECT 'assign_count' AS table_name, COUNT(*) AS row_count
FROM marketing_lead_aggregation_assign_count
WHERE source_id = @source_id;

-- ====================
-- 删除区
-- ====================

START TRANSACTION;

-- 线索相关
DELETE FROM bo_clue_relate_operatelog
WHERE clue_id IN (SELECT clue_id FROM tmp_lead_agg_clue_ids);

DELETE FROM bo_clue_operate_record
WHERE clue_id IN (SELECT clue_id FROM tmp_lead_agg_clue_ids);

DELETE FROM bo_clue_operate_log
WHERE clue_id IN (SELECT clue_id FROM tmp_lead_agg_clue_ids);

DELETE FROM bo_clue_contact_records
WHERE clue_id IN (SELECT clue_id FROM tmp_lead_agg_clue_ids);

DELETE FROM bo_clue_contact_type_value
WHERE clue_id IN (SELECT clue_id FROM tmp_lead_agg_clue_ids);

DELETE FROM bo_clue_base
WHERE clue_id IN (SELECT clue_id FROM tmp_lead_agg_clue_ids);

-- 客户相关
DELETE FROM crm_contact_record
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

DELETE FROM crm_guiding_suggestion
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

DELETE FROM crm_comment
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

DELETE FROM crm_consignee_address
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

DELETE FROM crm_billing_info
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

DELETE FROM crm_mail_relation
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

DELETE FROM contact_type_filed_value
WHERE module_name = 'Customer'
  AND contact_id IN (SELECT contact_id FROM tmp_lead_agg_customer_contact_ids);

DELETE FROM sys_contact
WHERE module_name = 'Customer'
  AND module_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

DELETE FROM crm_charge_user
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

DELETE FROM crm_open_pool_dept_relation
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

DELETE FROM crm_open_pool
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

DELETE FROM crm_customer_tag
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

DELETE FROM crm_operation_record
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

DELETE FROM crm_customer_detail
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

DELETE FROM crm_customer_base
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids);

-- 聚合中间表
DELETE FROM marketing_lead_aggregation_import_record
WHERE source_id = @source_id;

DELETE FROM marketing_lead_aggregation_receive_lead
WHERE source_id = @source_id;

DELETE FROM marketing_lead_aggregation_receive_log
WHERE source_id = @source_id;

DELETE FROM marketing_lead_aggregation_sync_history
WHERE source_id = @source_id;

DELETE FROM marketing_lead_aggregation_assign_count
WHERE source_id = @source_id;

UPDATE marketing_lead_aggregation_source
SET last_receive_time = NULL,
    last_success_time = NULL,
    last_result_status = NULL
WHERE source_id = @source_id;

COMMIT;

-- ====================
-- 删除后校验
-- ====================

SELECT 'bo_clue_base' AS table_name, COUNT(*) AS remaining_count
FROM bo_clue_base
WHERE clue_id IN (SELECT clue_id FROM tmp_lead_agg_clue_ids)
UNION ALL
SELECT 'crm_customer_base' AS table_name, COUNT(*) AS remaining_count
FROM crm_customer_base
WHERE customer_id IN (SELECT customer_id FROM tmp_lead_agg_customer_ids)
UNION ALL
SELECT 'marketing_lead_aggregation_import_record' AS table_name, COUNT(*) AS remaining_count
FROM marketing_lead_aggregation_import_record
WHERE source_id = @source_id
UNION ALL
SELECT 'marketing_lead_aggregation_receive_lead' AS table_name, COUNT(*) AS remaining_count
FROM marketing_lead_aggregation_receive_lead
WHERE source_id = @source_id
UNION ALL
SELECT 'marketing_lead_aggregation_receive_log' AS table_name, COUNT(*) AS remaining_count
FROM marketing_lead_aggregation_receive_log
WHERE source_id = @source_id
UNION ALL
SELECT 'marketing_lead_aggregation_sync_history' AS table_name, COUNT(*) AS remaining_count
FROM marketing_lead_aggregation_sync_history
WHERE source_id = @source_id
UNION ALL
SELECT 'marketing_lead_aggregation_assign_count' AS table_name, COUNT(*) AS remaining_count
FROM marketing_lead_aggregation_assign_count
WHERE source_id = @source_id;

SELECT
    source_id,
    source_name,
    last_receive_time,
    last_success_time,
    last_result_status
FROM marketing_lead_aggregation_source
WHERE source_id = @source_id;

DROP TEMPORARY TABLE IF EXISTS tmp_lead_agg_source_scope;
DROP TEMPORARY TABLE IF EXISTS tmp_lead_agg_clue_ids;
DROP TEMPORARY TABLE IF EXISTS tmp_lead_agg_customer_ids;
DROP TEMPORARY TABLE IF EXISTS tmp_lead_agg_customer_contact_ids;
