-- =============================================================
-- 广告管理 菜单 & 按钮 初始化脚本
-- 适用库：用户中心数据库（sys_menu 所在库，jh-userservice / dev-erp）
-- 说明：
--   1) menu_type: 0=目录 1=菜单 2=按钮
--   2) permission 为前端路由 meta.permissions 中配置的权限码，
--      同时也是后端 @DataScope 数据权限取数的 MENU_KEY；
--      前端调用列表接口时会将该 permission 作为 MENU_KEY 请求头传入。
--   3) btn_flag 为按钮标识（与 permission 后缀保持一致），btn_type: 1=基础按钮 2=高级按钮。
--   4) 以下 menu_id 为示例雪花值，若与现网冲突请自行调整（保证父子 parent_id 对应即可）。
--   5) 广告申请菜单已开启 is_dynamic_data_scope=1，与后端 BizAdApplyMapper 上
--      @DataScope(tableAlias = "baa", tableColumn = "applicant_id") 对应。
-- =============================================================

-- -------------------- 1. 目录：广告管理 --------------------
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `parent_ids`, `btn_flag`, `btn_type`,
                        `order_num`, `menu_type`, `permission`, `is_dynamic_data_scope`,
                        `is_field_config`, `is_view_system_created_bill`, `is_frame`,
                        `request_path`, `remarks`, `delete_flag`)
VALUES (1881000000001, '广告管理', 0, '0', NULL, NULL,
        1, 0, NULL, 0,
        0, 0, 0,
        '/ad', '广告管理模块目录', 0);

-- -------------------- 2. 菜单：广告申请 / 广告台账 / 消费台账 --------------------
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `parent_ids`, `btn_flag`, `btn_type`,
                        `order_num`, `menu_type`, `permission`, `is_dynamic_data_scope`,
                        `is_field_config`, `is_view_system_created_bill`, `is_frame`,
                        `request_path`, `remarks`, `delete_flag`)
VALUES
    (1881000000011, '广告申请', 1881000000001, '1881000000001', NULL, NULL,
     1, 1, 'ad:apply:page', 1,
     0, 0, 0,
     '/ad/apply', '广告申请列表页', 0),
    (1881000000012, '广告台账', 1881000000001, '1881000000001', NULL, NULL,
     2, 1, 'ad:ledger:page', 0,
     0, 0, 0,
     '/ad/ledger', '广告台账执行列表页', 0),
    (1881000000013, '消费台账', 1881000000001, '1881000000001', NULL, NULL,
     3, 1, 'ad:consumption:page', 0,
     0, 0, 0,
     '/ad/consumption', '消费台账月度数据页', 0);

-- -------------------- 3. 按钮：广告申请 --------------------
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `parent_ids`, `btn_flag`, `btn_type`,
                        `order_num`, `menu_type`, `permission`, `is_dynamic_data_scope`,
                        `is_field_config`, `is_view_system_created_bill`, `is_frame`,
                        `request_path`, `remarks`, `delete_flag`)
VALUES
    (1881000000111, '广告申请-新增', 1881000000011, '1881000000001,1881000000011', 'add', 1,
     1, 2, 'ad:apply:add', 0, 0, 0, 0, NULL, '新增广告申请', 0),
    (1881000000112, '广告申请-编辑', 1881000000011, '1881000000001,1881000000011', 'edit', 1,
     2, 2, 'ad:apply:edit', 0, 0, 0, 0, NULL, '编辑广告申请', 0),
    (1881000000113, '广告申请-删除', 1881000000011, '1881000000001,1881000000011', 'delete', 1,
     3, 2, 'ad:apply:delete', 0, 0, 0, 0, NULL, '删除广告申请', 0),
    (1881000000114, '广告申请-提交审批', 1881000000011, '1881000000001,1881000000011', 'submit', 1,
     4, 2, 'ad:apply:submit', 0, 0, 0, 0, NULL, '提交/送审广告申请', 0),
    (1881000000115, '广告申请-详情', 1881000000011, '1881000000001,1881000000011', 'detail', 1,
     5, 2, 'ad:apply:detail', 0, 0, 0, 0, NULL, '查看广告申请详情', 0);

-- -------------------- 4. 按钮：广告台账 --------------------
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `parent_ids`, `btn_flag`, `btn_type`,
                        `order_num`, `menu_type`, `permission`, `is_dynamic_data_scope`,
                        `is_field_config`, `is_view_system_created_bill`, `is_frame`,
                        `request_path`, `remarks`, `delete_flag`)
VALUES
    (1881000000121, '广告台账-新增', 1881000000012, '1881000000001,1881000000012', 'add', 1,
     1, 2, 'ad:ledger:add', 0, 0, 0, 0, NULL, '新增台账记录', 0),
    (1881000000122, '广告台账-状态变更', 1881000000012, '1881000000001,1881000000012', 'updateStatus', 1,
     2, 2, 'ad:ledger:updateStatus', 0, 0, 0, 0, NULL, '更新台账执行状态', 0),
    (1881000000123, '广告台账-详情', 1881000000012, '1881000000001,1881000000012', 'detail', 1,
     3, 2, 'ad:ledger:detail', 0, 0, 0, 0, NULL, '查看台账详情', 0);

-- -------------------- 5. 按钮：消费台账 --------------------
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `parent_ids`, `btn_flag`, `btn_type`,
                        `order_num`, `menu_type`, `permission`, `is_dynamic_data_scope`,
                        `is_field_config`, `is_view_system_created_bill`, `is_frame`,
                        `request_path`, `remarks`, `delete_flag`)
VALUES
    (1881000000131, '消费台账-保存', 1881000000013, '1881000000001,1881000000013', 'save', 1,
     1, 2, 'ad:consumption:save', 0, 0, 0, 0, NULL, '保存/更新消费记账数据', 0),
    (1881000000132, '消费台账-导出', 1881000000013, '1881000000001,1881000000013', 'export', 2,
     2, 2, 'ad:consumption:export', 0, 0, 0, 0, NULL, '导出消费台账(高级按钮)', 0),
    (1881000000133, '消费台账-详情', 1881000000013, '1881000000001,1881000000013', 'detail', 1,
     3, 2, 'ad:consumption:detail', 0, 0, 0, 0, NULL, '查看消费台账详情', 0);


-- 给企业版、旗舰版总经理角色权限
REPLACE
    into sys_role_menu
    (SELECT role.role_id,
            menu.menu_id,
            1,
            role.tenant_id
     FROM sys_menu menu,
          sys_role role
     WHERE menu.menu_id in
           (1881000000001,1881000000011,1881000000012,1881000000013,1881000000111,1881000000112,1881000000113,1881000000114,1881000000115,1881000000121,1881000000122,1881000000123,1881000000131,1881000000132,1881000000133)
       and role.tenant_id IN (SELECT tenant_id FROM sys_tenant_expansion WHERE pv_id IN (2, 6))
       AND (role.role_code = 'GENERAL_MANAGER'));

-- 添加版本
-- 企业版 和旗舰版
REPLACE
    into sys_pv_menu (pv_id, menu_id)
select pv.pv_id, menu_id
from (
         select 2 as pv_id
         union all
         select 6 as pv_id
     ) pv,
     sys_menu
where menu_id in (1881000000001,1881000000011,1881000000012,1881000000013,1881000000111,1881000000112,1881000000113,1881000000114,1881000000115,1881000000121,1881000000122,1881000000123,1881000000131,1881000000132,1881000000133);

-- =============================================================
-- 【重要】执行顺序（务必先插菜单，再授权，否则授权 SELECT 0 行）
--   第 1 步：上面的 1~5 段 INSERT IGNORE INTO sys_menu（定义菜单/按钮）
--   第 2 步：sys_role_menu 授权（依赖第 1 步的菜单行已存在）
--   第 3 步：sys_pv_menu 版本授权（同样依赖菜单行已存在）
-- 本文件已改为 INSERT IGNORE，可整体重跑；若菜单已存在不会报错。
-- =============================================================

-- =============================================================
-- 执行后校验（应为 3 / >0 / >0）
-- =============================================================
-- 1) 菜单定义行是否到位（应为 3：申请/台账/消费）
-- SELECT COUNT(*) FROM sys_menu
-- WHERE menu_id IN (1881000000011,1881000000012,1881000000013);
--
-- 2) 总经理角色是否关联到这三个菜单（应为 >0）
-- SELECT srm.menu_id
-- FROM sys_role_menu srm
-- JOIN sys_role r ON r.role_id = srm.role_id
-- WHERE r.role_code = 'GENERAL_MANAGER'
--   AND srm.menu_id IN (1881000000011,1881000000012,1881000000013);
--
-- 若第 1 条为 0：菜单 INSERT 未执行或库不对（确认在用户中心库）。
-- 若第 1 条有、第 2 条为 0：role_code 不匹配（确认实际角色码）或租户 pv 不在 (2,6)。
-- 两条都有仍报错：检查 getInfo 是否按 sys_pv_menu 做版本门禁，确认租户 pv 已含菜单。