-- ========================================================
-- 广告渠道字典种子数据（幂等，可重复执行）
-- 渠道为系统级字典，tenant_id/org_id 固定为 0（与 tenant 拦截器忽略保持一致）
-- @author 苗朝府
-- @since 2026-07-24
-- ========================================================

INSERT IGNORE INTO `marketing_ad_channel` (`channel_id`, `channel_code`, `channel_name`, `icon`, `platform_type`, `sort_order`, `subtitle`, `tag_text`, `tag_icon`, `status`, `org_id`, `tenant_id`, `delete_flag`, `create_time`) VALUES
(1, 'alibaba',    '阿里巴巴国际站', 'A',   'B2B',  1, 'gaimcos-official',     '阿里巴巴官方',   'office-building', 1, 0, 0, 0, NOW()),
(2, 'google',     '谷歌广告',       'G',   'SEM',  2, 'gaimcos.com',         '飞书互动（代运营）', 'promotion',       1, 0, 0, 0, NOW()),
(3, 'facebook',   'Facebook',      'F',   'SNS',  3, 'b-alice Official',    '水瓜移动',          'water',           1, 0, 0, 0, NOW()),
(4, 'zhongguotu', '中国制造网',     'C',   'B2B',  4, 'gaimcos-cn',         '中国制造网官方',   'office-building', 1, 0, 0, 0, NOW()),
(5, 'youtube',    'YouTube',       'Y',   '视频', 5, 'GaIMCOS Official',    'YouTube官方',      'video-camera',    1, 0, 0, 0, NOW());
