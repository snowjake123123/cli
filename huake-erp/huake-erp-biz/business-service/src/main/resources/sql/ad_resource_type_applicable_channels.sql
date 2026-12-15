-- ==================================================================
-- 辅助资料-广告资源类型：m_auxiliary 增加「适用渠道」字段
-- 适用库：dev1-erp / dev2-erp（m_auxiliary 为系统内置跨租户表）
-- 业务背景：
--   1) 系统内置的 6 条广告资源类型(basic_service/wen_ding/top_show/p4p/window/other) → 适用渠道='all'（全部启用客户来源）
--   2) 用户新增的广告资源类型 → 必须选择适用渠道，可选「all」或具体客户来源 id（逗号分隔）
-- 幂等：可重复执行
-- @author 苗朝府
-- @since 2026-09-04
-- ==================================================================

-- 1. 新增列（不存在则加）
SET @col_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'm_auxiliary'
      AND COLUMN_NAME = 'applicable_channels'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE `m_auxiliary` ADD COLUMN `applicable_channels` VARCHAR(500) DEFAULT NULL COMMENT ''适用渠道（仅广告资源类型使用）：all=全部；其他为客户来源id，逗号分隔'' AFTER `use_group`',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2. 给现有 6 条系统内置广告资源类型回填 applicable_channels='all'
UPDATE `m_auxiliary`
SET `applicable_channels` = 'all'
WHERE `auxiliary_type` = 'AdResourceType'
  AND `is_build_in` = 1
  AND (`applicable_channels` IS NULL OR `applicable_channels` = '');

-- ==================================================================
-- 校验
-- ==================================================================
-- DESC m_auxiliary;
-- 应看到 applicable_channels VARCHAR(500) NULL
--
-- SELECT id, cn_name, en_name, applicable_channels FROM m_auxiliary WHERE auxiliary_type = 'AdResourceType' ORDER BY id;
-- 系统内置 6 条：applicable_channels 应全部为 'all'
-- ==================================================================