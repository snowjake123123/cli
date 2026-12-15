-- =============================================================
-- 广告管理菜单迁移脚本：从顶级目录 → 营销一级菜单下
-- 目标层级：营销 > 广告管理 > 广告申请 / 广告台账 / 消费台账
-- 适用库：用户中心数据库（sys_menu / sys_role_menu / sys_pv_menu 所在库）
--
-- 特点：
--   1) 自动查找"营销"一级菜单的 menu_id（无需硬编码）；
--      若不存在则创建一个"营销"目录。
--   2) 仅更新广告管理相关菜单的 parent_id / parent_ids（祖先链），
--      不动 menu_id、permission、request_path 等业务字段。
--   3) 版本授权：旗舰版（pv_id=6）可见；角色授权：旗舰版总经理（GENERAL_MANAGER）。
--   4) 幂等可重跑（UPDATE / REPLACE INTO 不产生重复数据）。
--
-- 执行后需【彻底退出重新登录】才生效（menuList 在登录时拉取）。
-- =============================================================

-- -------------------- 0. 查找或创建"营销"一级菜单 --------------------
-- 0.1 查找已存在的营销目录（parent_id=0, menu_type=0）
SELECT @mk_id := menu_id
FROM sys_menu
WHERE menu_name = '营销'
  AND parent_id = 0
  AND menu_type = 0
  AND delete_flag = 0
LIMIT 1;

-- 0.2 若不存在则创建（menu_id=1881000000009，若冲突请调整）
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `parent_ids`, `btn_flag`, `btn_type`,
                               `order_num`, `menu_type`, `permission`, `is_dynamic_data_scope`,
                               `is_field_config`, `is_view_system_created_bill`, `is_frame`,
                               `request_path`, `remarks`, `delete_flag`)
VALUES (1881000000009, '营销', 0, '0', NULL, NULL,
        3, 0, NULL, 0,
        0, 0, 0,
        '/marketing', '营销一级目录', 0);

-- 0.3 重新获取营销菜单ID（兼容"0.1未查到、0.2刚创建"的情况）
SELECT @mk_id := IFNULL(@mk_id, 1881000000009);

-- 校验：此处应输出营销菜单的 menu_id（非 NULL）
SELECT @mk_id AS marketing_menu_id;


-- -------------------- 1. 广告管理目录：挂到营销菜单下 --------------------
-- 原：parent_id=0, parent_ids='0'  →  新：parent_id=营销ID, parent_ids='0,营销ID'
UPDATE `sys_menu`
SET `parent_id`  = @mk_id,
    `parent_ids` = CONCAT('0,', @mk_id),
    `order_num`  = 10
WHERE `menu_id` = 1881000000001
  AND `delete_flag` = 0;


-- -------------------- 2. 子菜单（广告申请/台账/消费台账）：更新祖先链 --------------------
-- 原 parent_ids='1881000000001'  →  新 '0,营销ID,1881000000001'
UPDATE `sys_menu`
SET `parent_ids` = CONCAT('0,', @mk_id, ',1881000000001')
WHERE `menu_id` IN (1881000000011, 1881000000012, 1881000000013)
  AND `delete_flag` = 0;


-- -------------------- 3. 按钮层：更新祖先链 --------------------
-- 原理：按钮的 parent_id 不变（仍指向所属菜单），只更新 parent_ids 祖先链
--       原 '1881000000001,1881000000011'  →  新 '0,营销ID,1881000000001,1881000000011'

-- 3.1 广告申请按钮
UPDATE `sys_menu`
SET `parent_ids` = CONCAT('0,', @mk_id, ',1881000000001,1881000000011')
WHERE `parent_id` = 1881000000011
  AND `menu_type` = 2
  AND `delete_flag` = 0;

-- 3.2 广告台账按钮
UPDATE `sys_menu`
SET `parent_ids` = CONCAT('0,', @mk_id, ',1881000000001,1881000000012')
WHERE `parent_id` = 1881000000012
  AND `menu_type` = 2
  AND `delete_flag` = 0;

-- 3.3 消费台账按钮
UPDATE `sys_menu`
SET `parent_ids` = CONCAT('0,', @mk_id, ',1881000000001,1881000000013')
WHERE `parent_id` = 1881000000013
  AND `menu_type` = 2
  AND `delete_flag` = 0;


-- -------------------- 4. 版本授权：旗舰版（pv_id=6）可见 --------------------
-- 营销目录 + 广告管理全树（目录1 + 菜单3 + 按钮11 = 15行）
-- 注：如需保留企业版(pv_id=2)授权，把下面的 (SELECT 6) 改为 (SELECT 2 UNION ALL SELECT 6)
REPLACE INTO `sys_pv_menu` (`pv_id`, `menu_id`)
SELECT 6, `menu_id`
FROM `sys_menu`
WHERE `menu_id` IN (1881000000009,                                                       -- 营销目录
                    1881000000001,                                                       -- 广告管理目录
                    1881000000011, 1881000000012, 1881000000013,                         -- 三个菜单
                    1881000000111, 1881000000112, 1881000000113, 1881000000114, 1881000000115,  -- 广告申请按钮
                    1881000000121, 1881000000122, 1881000000123,                         -- 广告台账按钮
                    1881000000131, 1881000000132, 1881000000133);                       -- 消费台账按钮


-- -------------------- 5. 角色授权：旗舰版总经理（GENERAL_MANAGER） --------------------
-- 旗舰版租户(pv_id=6)的总经理角色，授权广告管理全树 + 营销目录
REPLACE INTO `sys_role_menu` (`role_id`, `menu_id`, `is_system_created_show`, `tenant_id`)
SELECT role.role_id,
       menu.menu_id,
       1,
       role.tenant_id
FROM sys_menu menu
CROSS JOIN sys_role role
WHERE menu.menu_id IN (1881000000009,                                                       -- 营销目录
                       1881000000001,                                                       -- 广告管理目录
                       1881000000011, 1881000000012, 1881000000013,                         -- 三个菜单
                       1881000000111, 1881000000112, 1881000000113, 1881000000114, 1881000000115,
                       1881000000121, 1881000000122, 1881000000123,
                       1881000000131, 1881000000132, 1881000000133)
  AND role.tenant_id IN (SELECT tenant_id FROM sys_tenant_expansion WHERE pv_id = 6)
  AND role.role_code = 'GENERAL_MANAGER';


-- =============================================================
-- 执行后校验
-- =============================================================

-- 1) 广告管理目录应挂在营销菜单下（parent_id = 营销菜单ID）
-- SELECT menu_id, menu_name, parent_id, parent_ids FROM sys_menu WHERE menu_id = 1881000000001;

-- 2) 子菜单祖先链应包含营销菜单ID
-- SELECT menu_id, menu_name, parent_id, parent_ids FROM sys_menu WHERE menu_id IN (1881000000011, 1881000000012, 1881000000013);

-- 3) 旗舰版版本授权（应为 15 行：1营销+1广告目录+3菜单+11按钮...此处校验广告树14行+营销1行）
-- SELECT COUNT(*) FROM sys_pv_menu WHERE pv_id = 6 AND menu_id IN (1881000000009, 1881000000001, 1881000000011, 1881000000012, 1881000000013);

-- 4) 旗舰版总经理角色授权（应 >0）
-- SELECT COUNT(*) FROM sys_role_menu srm
-- JOIN sys_role r ON r.role_id = srm.role_id
-- WHERE r.role_code = 'GENERAL_MANAGER'
--   AND srm.menu_id IN (1881000000011, 1881000000012, 1881000000013);
