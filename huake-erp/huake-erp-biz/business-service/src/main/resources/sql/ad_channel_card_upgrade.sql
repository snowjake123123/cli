-- ========================================================
-- 广告渠道卡片样式升级：新增副标题/标签字段 + 渠道名称修正
-- 幂等执行，可重复运行
-- @author 苗朝府
-- @since 2026-07-24
-- ========================================================

-- 新增字段
ALTER TABLE `marketing_ad_channel` ADD COLUMN IF NOT EXISTS `subtitle` VARCHAR(100) DEFAULT NULL COMMENT '副标题（账号标识，如 gaimcos-official）' AFTER `sort_order`;
ALTER TABLE `marketing_ad_channel` ADD COLUMN IF NOT EXISTS `tag_text` VARCHAR(100) DEFAULT NULL COMMENT '标签文字（如 阿里巴巴官方 / 飞书互动（代运营））' AFTER `subtitle`;
ALTER TABLE `marketing_ad_channel` ADD COLUMN IF NOT EXISTS `tag_icon` VARCHAR(50) DEFAULT NULL COMMENT '标签图标（emoji 或 icon 名称）' AFTER `tag_text`;

-- 修正渠道名称对齐 UI 设计稿
UPDATE `marketing_ad_channel` SET `channel_code` = 'google', `channel_name` = '谷歌广告', `icon` = 'G', `platform_type` = 'SEM' WHERE `channel_id` = 2;
UPDATE `marketing_ad_channel` SET `channel_name` = '中国制造网', `platform_type` = 'B2B' WHERE `channel_id` = 4;

-- 填充副标题和标签数据
UPDATE `marketing_ad_channel` SET `subtitle` = 'gaimcos-official',     `tag_text` = '阿里巴巴官方',   `tag_icon` = 'office-building' WHERE `channel_id` = 1;
UPDATE `marketing_ad_channel` SET `subtitle` = 'gaimcos.com',         `tag_text` = '飞书互动（代运营）', `tag_icon` = 'promotion'       WHERE `channel_id` = 2;
UPDATE `marketing_ad_channel` SET `subtitle` = 'b-alice Official',    `tag_text` = '水瓜移动',          `tag_icon` = 'water'           WHERE `channel_id` = 3;
UPDATE `marketing_ad_channel` SET `subtitle` = 'gaimcos-cn',         `tag_text` = '中国制造网官方',   `tag_icon` = 'office-building' WHERE `channel_id` = 4;
UPDATE `marketing_ad_channel` SET `subtitle` = 'GaIMCOS Official',    `tag_text` = 'YouTube官方',      `tag_icon` = 'video-camera'    WHERE `channel_id` = 5;
