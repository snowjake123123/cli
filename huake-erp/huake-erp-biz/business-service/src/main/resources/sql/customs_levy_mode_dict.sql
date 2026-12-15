-- ==================================================================
-- 海关总署 官方征免方式代码表（征减免税方式）→ 系统字典
-- 字典类型: customs_levy_mode（征免方式）
-- 数据来源: 海关总署公共参数-征减免税方式代码表（CutMode，与监管方式 CusTrade 同参数服务）
-- 数据条数: 14
-- 字段语义: dict_value = 征减免税方式代码, dict_label = 征减免税方式名称
-- 主键段  : sys_dict_type.dict_id=63（顺延 customs_unit=60 / customs_trade=61 / customs_transport=62）,
--           sys_dict_data.dict_code=1881000008001~1881000008014
-- 幂等    : 字典类型走 NOT EXISTS，字典数据走 INSERT IGNORE + 显式主键，均可重复执行。
--
-- 执行注意：
--   a) 执行前务必先核对 dict_id 是否被占用：
--      SELECT MAX(dict_id) FROM sys_dict_type;
--      SELECT dict_id, dict_name FROM sys_dict_type WHERE dict_id = 63;
--      若已占用，把上面的 63 改成下一个空号即可。
--   b) 本库 sys_dict_type / sys_dict_data 无 delete_flag 列（与 customs_trade_dict.sql 口径一致）。
--   c) dict_code 用的是 1881000008001 起的高段位，与库中现有小序号不会冲突。
-- ==================================================================

-- 1. 字典类型
--    用 NOT EXISTS 保证幂等；若 dict_id 被别的字典类型占了会直接报主键重复，
--    不会像 INSERT IGNORE 那样静默跳过导致字典不生效。
INSERT INTO `sys_dict_type`
    (`dict_id`, `dict_name`, `dict_type`, `status`, `remark`, `create_by`, `create_time`)
SELECT 63, '征免方式', 'customs_levy_mode', '0', '海关总署公共参数-征减免税方式(CutMode)', 1681833346817495040, NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM `sys_dict_type` WHERE `dict_type` = 'customs_levy_mode' LIMIT 1) t);

-- 2. 字典数据（14 条）
INSERT IGNORE INTO `sys_dict_data`
    (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `is_default`, `status`, `remark`, `create_by`, `create_time`)
VALUES
    (1881000008001, 1,  '照章征税',                       '1', 'customs_levy_mode', 'N', '0', '征免方式代码=1', 1681833346817495040, NOW()),
    (1881000008002, 2,  '折半征税',                       '2', 'customs_levy_mode', 'N', '0', '征免方式代码=2', 1681833346817495040, NOW()),
    (1881000008003, 3,  '全免',                           '3', 'customs_levy_mode', 'N', '0', '征免方式代码=3', 1681833346817495040, NOW()),
    (1881000008004, 4,  '特案',                           '4', 'customs_levy_mode', 'N', '0', '征免方式代码=4', 1681833346817495040, NOW()),
    (1881000008005, 5,  '随征免性质',                     '5', 'customs_levy_mode', 'N', '0', '征免方式代码=5', 1681833346817495040, NOW()),
    (1881000008006, 6,  '保证金',                         '6', 'customs_levy_mode', 'N', '0', '征免方式代码=6', 1681833346817495040, NOW()),
    (1881000008007, 7,  '保函',                           '7', 'customs_levy_mode', 'N', '0', '征免方式代码=7', 1681833346817495040, NOW()),
    (1881000008008, 8,  '折半补税',                       '8', 'customs_levy_mode', 'N', '0', '征免方式代码=8', 1681833346817495040, NOW()),
    (1881000008009, 9,  '全额退税',                       '9', 'customs_levy_mode', 'N', '0', '征免方式代码=9', 1681833346817495040, NOW()),
    (1881000008010, 10, '不计征关税、增值税和消费税',     'A', 'customs_levy_mode', 'N', '0', '征免方式代码=A', 1681833346817495040, NOW()),
    (1881000008011, 11, '不计征关税',                     'B', 'customs_levy_mode', 'N', '0', '征免方式代码=B', 1681833346817495040, NOW()),
    (1881000008012, 12, '不计征关税、增值税',             'C', 'customs_levy_mode', 'N', '0', '征免方式代码=C', 1681833346817495040, NOW()),
    (1881000008013, 13, '不计征增值税和消费税',           'D', 'customs_levy_mode', 'N', '0', '征免方式代码=D', 1681833346817495040, NOW()),
    (1881000008014, 14, '不计征增值税',                   'E', 'customs_levy_mode', 'N', '0', '征免方式代码=E', 1681833346817495040, NOW());

-- 校验：SELECT dict_code, dict_sort, dict_label, dict_value FROM sys_dict_data WHERE dict_type = 'customs_levy_mode' ORDER BY dict_sort;
