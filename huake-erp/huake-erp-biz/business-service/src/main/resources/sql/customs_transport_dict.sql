-- ==================================================================
-- 海关总署 官方运输方式代码表 → 系统字典
-- 字典类型: customs_transport（运输方式）
-- 数据来源: 海关总署公共参数-运输方式代码表（TransMode，与监管方式 CusTrade 同参数服务）
-- 数据条数: 18
-- 字段语义: dict_value = 运输方式代码, dict_label = 运输方式名称
-- 主键段  : sys_dict_type.dict_id=62（顺延 customs_unit=60 / customs_trade=61）,
--           sys_dict_data.dict_code=1881000007001~1881000007018
-- 幂等    : 字典类型走 NOT EXISTS，字典数据走 INSERT IGNORE + 显式主键，均可重复执行。
--
-- 执行注意：
--   a) 执行前务必先核对 dict_id 是否被占用：
--      SELECT MAX(dict_id) FROM sys_dict_type;
--      SELECT dict_id, dict_name FROM sys_dict_type WHERE dict_id = 62;
--      若已占用，把上面的 62 改成下一个空号即可。
--   b) 本库 sys_dict_type / sys_dict_data 无 delete_flag 列（与 customs_trade_dict.sql 口径一致）。
--   c) dict_code 用的是 1881000007001 起的高段位，与库中现有小序号不会冲突。
-- ==================================================================

-- 1. 字典类型
--    用 NOT EXISTS 保证幂等；若 dict_id 被别的字典类型占了会直接报主键重复，
--    不会像 INSERT IGNORE 那样静默跳过导致字典不生效。
INSERT INTO `sys_dict_type`
    (`dict_id`, `dict_name`, `dict_type`, `status`, `remark`, `create_by`, `create_time`)
SELECT 62, '运输方式', 'customs_transport', '0', '海关总署公共参数-运输方式(TransMode)', 1681833346817495040, NOW()
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM `sys_dict_type` WHERE `dict_type` = 'customs_transport' LIMIT 1) t);

-- 2. 字典数据（18 条）
INSERT IGNORE INTO `sys_dict_data`
    (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `is_default`, `status`, `remark`, `create_by`, `create_time`)
VALUES
    (1881000007001, 1,  '非保税区',           '0', 'customs_transport', 'N', '0', '运输方式代码=0',  1681833346817495040, NOW()),
    (1881000007002, 2,  '监管仓库',           '1', 'customs_transport', 'N', '0', '运输方式代码=1',  1681833346817495040, NOW()),
    (1881000007003, 3,  '水路运输',           '2', 'customs_transport', 'N', '0', '运输方式代码=2',  1681833346817495040, NOW()),
    (1881000007004, 4,  '铁路运输',           '3', 'customs_transport', 'N', '0', '运输方式代码=3',  1681833346817495040, NOW()),
    (1881000007005, 5,  '公路运输',           '4', 'customs_transport', 'N', '0', '运输方式代码=4',  1681833346817495040, NOW()),
    (1881000007006, 6,  '航空运输',           '5', 'customs_transport', 'N', '0', '运输方式代码=5',  1681833346817495040, NOW()),
    (1881000007007, 7,  '邮件运输',           '6', 'customs_transport', 'N', '0', '运输方式代码=6',  1681833346817495040, NOW()),
    (1881000007008, 8,  '保税区',             '7', 'customs_transport', 'N', '0', '运输方式代码=7',  1681833346817495040, NOW()),
    (1881000007009, 9,  '保税仓库',           '8', 'customs_transport', 'N', '0', '运输方式代码=8',  1681833346817495040, NOW()),
    (1881000007010, 10, '其他方式运输',       '9', 'customs_transport', 'N', '0', '运输方式代码=9',  1681833346817495040, NOW()),
    (1881000007011, 11, '边境特殊海关作业区', 'H', 'customs_transport', 'N', '0', '运输方式代码=H',  1681833346817495040, NOW()),
    (1881000007012, 12, '综合实验区',         'T', 'customs_transport', 'N', '0', '运输方式代码=T',  1681833346817495040, NOW()),
    (1881000007013, 13, '物流中心',           'W', 'customs_transport', 'N', '0', '运输方式代码=W',  1681833346817495040, NOW()),
    (1881000007014, 14, '物流园区',           'X', 'customs_transport', 'N', '0', '运输方式代码=X',  1681833346817495040, NOW()),
    (1881000007015, 15, '保税港区',           'Y', 'customs_transport', 'N', '0', '运输方式代码=Y',  1681833346817495040, NOW()),
    (1881000007016, 16, '出口加工区',         'Z', 'customs_transport', 'N', '0', '运输方式代码=Z',  1681833346817495040, NOW()),
    (1881000007017, 17, '旅客携带',           'L', 'customs_transport', 'N', '0', '运输方式代码=L',  1681833346817495040, NOW()),
    (1881000007018, 18, '固定设施运输',       'G', 'customs_transport', 'N', '0', '运输方式代码=G',  1681833346817495040, NOW());

-- 校验：SELECT dict_code, dict_sort, dict_label, dict_value FROM sys_dict_data WHERE dict_type = 'customs_transport' ORDER BY dict_sort;
