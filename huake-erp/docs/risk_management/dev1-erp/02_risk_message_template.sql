-- =====================================================================================
-- 【风控管理-脚本合集】02_消息模板：风控站内信模板（3 条）
-- =====================================================================================
-- 目标库：dev1-erp（message_template 为系统主库表）
-- 来源文件：huake-erp-biz/system-service/src/main/resources/sql/risk_message_template.sql
--           jh-risk/jh-risk-biz/src/main/resources/sql/risk_message_template.sql（同源副本）
-- 用途：风控命中梯次后向接收人推送站内信，依赖 message_template 表中对应 message_key 的模板。
-- 占位符（hutool MessageFormat 风格，按顺序）：
--   RISK_BROWSE_WARN_MSG / RISK_BROWSE_BLOCK_MSG 共用：
--     {0}=用户姓名 {1}=部门 {2}=模块名称 {3}=浏览量 {4}=阈值 {5}=梯次名称 {6}=时间(触发/锁定)
--   RISK_BROWSE_UNLOCK_MSG：
--     {0}=用户姓名 {1}=模块名称 {2}=操作人 {3}=解锁时间 {4}=解锁原因
-- 说明：
--   1. message_key 必须与后端 MessageKeyEnum 中 RISK_BROWSE_*_MSG 保持一致。
--   2. template_id 为雪花占位值，请按需替换为实际生成的唯一 id；本脚本使用 INSERT IGNORE，
--      重复执行不会因主键冲突报错。
--   3. 仅插入主表 message_template 即可发送中文消息；如需英文通知可补充 message_template_lang。
-- =====================================================================================
SET NAMES utf8mb4;

INSERT IGNORE INTO message_template
    (template_id, message_type, message_key, message_title, message_content, is_jump, bill_type, delete_flag, create_time, create_by, create_name)
VALUES
    (1900000000000000011, 1, 'RISK_BROWSE_WARN_MSG', '数据浏览量预警提醒',
     '【数据浏览预警】用户 {0}（部门：{1}）在「{2}」模块的当日浏览量已达 {3} 次，超过预警阈值 {4}，命中梯次：{5}，触发时间：{6}。',
     0, NULL, 0, NOW(), 1, '系统');

INSERT IGNORE INTO message_template
    (template_id, message_type, message_key, message_title, message_content, is_jump, bill_type, delete_flag, create_time, create_by, create_name)
VALUES
    (1900000000000000012, 1, 'RISK_BROWSE_BLOCK_MSG', '数据浏览量拦截提醒',
     '【数据浏览拦截】用户 {0}（部门：{1}）在「{2}」模块的当日浏览量已达 {3} 次，超过拦截阈值 {4}，命中梯次：{5}，已对其拦截至 {6}，请关注数据泄露风险。',
     0, NULL, 0, NOW(), 1, '系统');

INSERT IGNORE INTO message_template
    (template_id, message_type, message_key, message_title, message_content, is_jump, bill_type, delete_flag, create_time, create_by, create_name)
VALUES
    (1900000000000000013, 1, 'RISK_BROWSE_UNLOCK_MSG', '数据浏览量解锁提醒',
     '【数据浏览解锁】{0}（模块：{1}）的浏览拦截已由 {2} 于 {3} 解除，解锁原因：{4}。',
     0, NULL, 0, NOW(), 1, '系统');

-- -------------------------------------------------------------------------------------
-- 校验
-- -------------------------------------------------------------------------------------
SELECT template_id, message_key, message_title
  FROM message_template
 WHERE message_key IN ('RISK_BROWSE_WARN_MSG','RISK_BROWSE_BLOCK_MSG','RISK_BROWSE_UNLOCK_MSG')
 ORDER BY template_id;