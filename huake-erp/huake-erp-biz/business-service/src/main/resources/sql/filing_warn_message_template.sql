-- ==================================================================
-- 退税备案库预警消息模板入库（message_template 主表中文 + message_template_lang 英文）
-- 消息 Key 对应 MessageKeyEnum.FILING_OVERDUE_MSG（代码已于 2026-11-12 落地）。
-- 产品确认：任务① 备案逾期催办与任务② 预警点提醒共用同一条模板。
-- message_type=4 预警消息（MessageTypeEnum.WARNING）；占位符 {n} 按数组下标，对齐既有模板格式；
-- body 参数顺序 {0}=报关单号,{1}=当前进度(n/8),{2}=逾期线/预警点天数（模板未用的参数不影响渲染）
-- 主键段: template_id=1881000007101（高段位,与库中雪花段不冲突）
-- 幂等  : NOT EXISTS + INSERT IGNORE,可重复执行；
--         历史合并前的 FILING_WARN_MSG 模板（template_id=1881000007102）一并清理
-- ==================================================================

-- 1. 主模板（中文,lang 表不存在中文行——中文以主表为基准,对齐库内既有约定）
INSERT INTO `message_template`
    (`template_id`, `message_type`, `message_key`, `message_title`, `message_content`, `is_jump`, `bill_type`, `delete_flag`, `create_time`)
SELECT 1881000007101, 4, 'FILING_OVERDUE_MSG', '退税备案逾期',
       '【退税备案逾期】报关单{0}，备案资料尚未完成，请尽快处理！', 1, 161, 0, NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM `message_template` WHERE `message_key` = 'FILING_OVERDUE_MSG' LIMIT 1) t);

-- 2. 英文模板（message_template_lang,lang='en',template_id 挂主表）
INSERT IGNORE INTO `message_template_lang`
    (`template_lang_id`, `template_id`, `lang`, `message_title`, `message_content`, `create_time`)
VALUES
    (1881000008101, 1881000007101, 'en', 'Tax Refund Filing Overdue',
     '[Filing Overdue] Customs declaration {0}: filing documents are not yet complete. Please handle it as soon as possible!', NOW());

-- 3. 清理合并前废弃的 FILING_WARN_MSG 模板（两任务共用同一模板,2026-11-12 产品确认）
DELETE FROM `message_template_lang` WHERE `template_id` = 1881000007102;
DELETE FROM `message_template` WHERE `message_key` = 'FILING_WARN_MSG';

-- 校验：
--   SELECT t.template_id, t.message_key, t.message_title, t.message_content, l.lang, l.message_content
--   FROM message_template t LEFT JOIN message_template_lang l ON l.template_id = t.template_id
--   WHERE t.message_key = 'FILING_OVERDUE_MSG';
