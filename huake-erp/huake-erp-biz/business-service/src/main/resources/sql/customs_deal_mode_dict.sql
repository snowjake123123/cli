-- ==================================================================
-- 海关总署 官方成交方式代码表 → 系统字典
-- 字典类型: customs_deal_mode（成交方式）
-- 数据来源: 海关总署公共参数-成交方式代码表（与监管方式 CusTrade 同参数服务）
-- 数据条数: 7
-- 字段语义: dict_value = 成交方式代码, dict_label = 成交方式名称
-- 主键段  : sys_dict_type.dict_id=64（顺延 customs_unit=60 / customs_trade=61 / customs_transport=62 / customs_levy_mode=63）,
--           sys_dict_data.dict_code=1881000009001~1881000009007
-- 幂等    : 字典类型走 NOT EXISTS，字典数据走 INSERT IGNORE + 显式主键，均可重复执行。
--
-- 执行注意：
--   a) 执行前务必先核对 dict_id 是否被占用：
--      SELECT MAX(dict_id) FROM sys_dict_type;
--      SELECT dict_id, dict_name FROM sys_dict_type WHERE dict_id = 64;
--      若已占用，把上面的 64 改成下一个空号即可。
--   b) 本库 sys_dict_type / sys_dict_data 无 delete_flag 列（与 customs_trade_dict.sql 口径一致）。
-- ==================================================================

-- 1. 字典类型
INSERT INTO `sys_dict_type`
    (`dict_id`, `dict_name`, `dict_type`, `status`, `remark`, `create_by`, `create_time`)
SELECT 64, '成交方式', 'customs_deal_mode', '0', '海关总署公共参数-成交方式', 1681833346817495040, NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM `sys_dict_type` WHERE `dict_type` = 'customs_deal_mode' LIMIT 1) t);

-- 2. 字典数据（7 条）
INSERT IGNORE INTO `sys_dict_data`
    (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `is_default`, `status`, `remark`, `create_by`, `create_time`)
VALUES
    (1881000009001, 1, 'CIF',    '1', 'customs_deal_mode', 'N', '0', '成交方式代码=1', 1681833346817495040, NOW()),
    (1881000009002, 2, 'C&F',    '2', 'customs_deal_mode', 'N', '0', '成交方式代码=2', 1681833346817495040, NOW()),
    (1881000009003, 3, 'FOB',    '3', 'customs_deal_mode', 'N', '0', '成交方式代码=3', 1681833346817495040, NOW()),
    (1881000009004, 4, 'C&I',    '4', 'customs_deal_mode', 'N', '0', '成交方式代码=4', 1681833346817495040, NOW()),
    (1881000009005, 5, '市场价', '5', 'customs_deal_mode', 'N', '0', '成交方式代码=5', 1681833346817495040, NOW()),
    (1881000009006, 6, '垫仓',   '6', 'customs_deal_mode', 'N', '0', '成交方式代码=6', 1681833346817495040, NOW()),
    (1881000009007, 7, 'EXW',    '7', 'customs_deal_mode', 'N', '0', '成交方式代码=7', 1681833346817495040, NOW());

-- 校验：SELECT dict_code, dict_sort, dict_label, dict_value FROM sys_dict_data WHERE dict_type = 'customs_deal_mode' ORDER BY dict_sort;
