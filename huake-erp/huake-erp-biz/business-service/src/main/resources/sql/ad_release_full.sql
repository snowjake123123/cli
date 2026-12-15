-- ==================================================================
-- 广告管理模块 - 提测完整初始化脚本
-- 适用库：dev2-erp（业务库，含 sys_menu / sys_rule_* 等用户中心表）
-- 执行方式：MySQL 客户端直连，整体执行或分段执行均可
-- 设计原则：全部幂等（CREATE IF NOT EXISTS / INSERT IGNORE / REPLACE INTO）
-- @author 苗朝府
-- @since 2026-08-10
-- ==================================================================

-- ==================================================================
-- 第一部分：表结构（DDL）
-- ==================================================================

-- 1.1 广告渠道字典表
CREATE TABLE IF NOT EXISTS `marketing_ad_channel` (
    `channel_id`       BIGINT(20)   NOT NULL COMMENT '渠道ID（雪花主键）',
    `channel_code`     VARCHAR(32)  NOT NULL COMMENT '渠道编码',
    `channel_name`     VARCHAR(64)  NOT NULL COMMENT '渠道名称',
    `icon`             VARCHAR(255) DEFAULT NULL COMMENT '渠道图标标识/URL',
    `platform_type`    VARCHAR(32)  DEFAULT NULL COMMENT '平台类型分类',
    `sort_order`       INT(11)      DEFAULT 0 COMMENT '排序号',
    `subtitle`         VARCHAR(100) DEFAULT NULL COMMENT '副标题',
    `tag_text`         VARCHAR(100) DEFAULT NULL COMMENT '标签文字',
    `tag_icon`         VARCHAR(50)  DEFAULT NULL COMMENT '标签图标',
    `status`           TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '启用状态：0-停用，1-启用',
    `org_id`           BIGINT(20)   NOT NULL COMMENT '组织ID',
    `tenant_id`        BIGINT(20)   NOT NULL COMMENT '租户ID',
    `delete_flag`      TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除标志',
    `create_by`        BIGINT(20)   DEFAULT NULL COMMENT '创建人',
    `create_time`      DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`        BIGINT(20)   DEFAULT NULL COMMENT '更新人',
    `update_time`      DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`channel_id`),
    UNIQUE INDEX `uk_ten_org_code` (`tenant_id` ASC, `org_id` ASC, `channel_code` ASC) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告渠道字典表';

-- 1.2 广告渠道店铺配置表
CREATE TABLE IF NOT EXISTS `marketing_ad_channel_shop` (
    `shop_id`       VARCHAR(100) NOT NULL COMMENT '配置ID（店铺编号，支持字符串/前导0，用户录入）',
    `channel_id`    BIGINT       DEFAULT NULL COMMENT '投放渠道ID',
    `channel_code`  VARCHAR(64)  DEFAULT NULL COMMENT '投放渠道编码（冗余）',
    `channel_name`  VARCHAR(128) DEFAULT NULL COMMENT '投放渠道名称（冗余）',
    `source_way`    VARCHAR(64)  DEFAULT NULL COMMENT '来源方式（取自客户来源辅助资料）',
    `shop_name`     VARCHAR(255) DEFAULT NULL COMMENT '店铺/账号名称',
    `shop_account`  VARCHAR(128) DEFAULT NULL COMMENT '店铺/账号标识',
    `brand_product` VARCHAR(64)  DEFAULT NULL COMMENT '品牌或产品',
    `sort_order`    INT          DEFAULT 0 COMMENT '排序号',
    `status`        TINYINT      DEFAULT 1 COMMENT '启用状态',
    `remark`        VARCHAR(500) DEFAULT NULL COMMENT '备注',
    `tenant_id`     BIGINT       DEFAULT NULL COMMENT '租户号',
    `org_id`        BIGINT       DEFAULT NULL COMMENT '组织ID',
    `create_by`     BIGINT       DEFAULT NULL COMMENT '创建人',
    `create_name`   VARCHAR(64)  DEFAULT NULL COMMENT '创建人姓名',
    `create_time`   DATETIME     DEFAULT NULL COMMENT '创建时间',
    `update_by`     BIGINT       DEFAULT NULL COMMENT '更新人',
    `update_name`   VARCHAR(64)  DEFAULT NULL COMMENT '更新人姓名',
    `update_time`   DATETIME     DEFAULT NULL COMMENT '更新时间',
    `delete_flag`   INT          DEFAULT 0 COMMENT '逻辑删除标志',
    PRIMARY KEY (`shop_id`),
    KEY `idx_ad_channel_shop_tenant_org` (`tenant_id`, `org_id`),
    KEY `idx_ad_channel_shop_channel` (`channel_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告渠道店铺配置表';

-- 1.3 广告申请主表
CREATE TABLE IF NOT EXISTS `marketing_ad_apply` (
    `apply_id`          BIGINT(20)    NOT NULL COMMENT '申请ID（雪花主键）',
    `apply_no`          VARCHAR(32)   NOT NULL COMMENT '申请编号',
    `plan_name`         VARCHAR(200)  NOT NULL COMMENT '计划名称',
    `channel_id`        BIGINT(20)    DEFAULT NULL COMMENT '投放渠道ID（可为空）',
    `channel_name`      VARCHAR(64)   DEFAULT NULL COMMENT '投放渠道名称',
    `brand_product`     VARCHAR(200)  DEFAULT NULL COMMENT '品牌或产品名称',
    `shop_account_id`   VARCHAR(100)  DEFAULT NULL COMMENT '店铺或账号ID',
    `service_provider`  VARCHAR(100)  DEFAULT NULL COMMENT '服务商/联系人',
    `applicant_id`      BIGINT(20)    NOT NULL COMMENT '申请人用户ID',
    `applicant_name`    VARCHAR(64)   DEFAULT NULL COMMENT '申请人姓名（冗余）',
    `dept_id`           BIGINT(20)    NOT NULL COMMENT '申请部门ID',
    `dept_name`         VARCHAR(100)  DEFAULT NULL COMMENT '申请部门名称（冗余）',
    `apply_date`        DATE          NOT NULL COMMENT '申请日期',
    `deadline_date`     DATE          DEFAULT NULL COMMENT '截止日期（提醒日）',
    `plan_start_date`   DATE          DEFAULT NULL COMMENT '计划开始日期',
    `plan_end_date`     DATE          DEFAULT NULL COMMENT '计划结束日期',
    `description`       TEXT          DEFAULT NULL COMMENT '输入范围提示/推广说明',
    `total_budget`      DECIMAL(14,2) DEFAULT 0.00 COMMENT '费用总计（本位币）',
    `base_currency_amount` DECIMAL(14,2) DEFAULT 0.00 COMMENT '费用总计（本位币换算）',
    `currency`          VARCHAR(10)   DEFAULT 'RMB' COMMENT '币种',
    `exchange_rate`     DECIMAL(10,6) DEFAULT 1.000000 COMMENT '汇率',
    `status`            TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '状态：0草稿 1待审批 2通过 3驳回 4执行中 5完成',
    `instance_id`       BIGINT(20)    DEFAULT NULL COMMENT '审批流程模型ID',
    `flow_status`       TINYINT(1)    NOT NULL DEFAULT 4 COMMENT '流程状态：4未提交 0审批中 1通过 2驳回',
    `reject_reason`     VARCHAR(500)  DEFAULT NULL COMMENT '驳回原因',
    `remark`            TEXT          DEFAULT NULL COMMENT '备注',
    `org_id`            BIGINT(20)    NOT NULL COMMENT '组织ID',
    `tenant_id`         BIGINT(20)    NOT NULL COMMENT '租户ID',
    `delete_flag`       TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除标志',
    `create_by`         BIGINT(20)    DEFAULT NULL COMMENT '创建人',
    `create_time`       DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`         BIGINT(20)    DEFAULT NULL COMMENT '更新人',
    `update_time`       DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`apply_id`),
    UNIQUE INDEX `uk_ten_org_apply_no` (`tenant_id` ASC, `org_id` ASC, `apply_no` ASC) USING BTREE,
    INDEX `idx_channel_id` (`channel_id`),
    INDEX `idx_applicant_id` (`applicant_id`),
    INDEX `idx_dept_id` (`dept_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_apply_date` (`apply_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告申请主表';

-- 1.4 广告资源表
CREATE TABLE IF NOT EXISTS `marketing_ad_material` (
    `material_id`       BIGINT(20)   NOT NULL COMMENT '资源ID（雪花主键）',
    `apply_id`          BIGINT(20)   NOT NULL COMMENT '关联广告申请ID',
    `material_type`     VARCHAR(20)  NOT NULL COMMENT '资源类型：image/video/text/link',
    `material_name`     VARCHAR(200) DEFAULT NULL COMMENT '资源名称',
    `material_url`      VARCHAR(500) DEFAULT NULL COMMENT '资源链接',
    `material_size`     VARCHAR(50)  DEFAULT NULL COMMENT '尺寸规格',
    `file_size`         BIGINT(20)   DEFAULT NULL COMMENT '文件大小（字节）',
    `thumbnail_url`     VARCHAR(500) DEFAULT NULL COMMENT '缩略图URL',
    `sort_order`        INT(11)      DEFAULT 0 COMMENT '排序号',
    `cost_type`         VARCHAR(50)  DEFAULT NULL COMMENT '费用类型（cpc/cpm/cpa/fixed）',
    `cost_amount`       DECIMAL(14,2) DEFAULT 0.00 COMMENT '费用金额（原币）',
    `base_currency_amount` DECIMAL(14,2) DEFAULT 0.00 COMMENT '费用金额（本位币换算，提交审批时按提交时汇率换算）',
    `currency`          VARCHAR(10)  DEFAULT 'CNY' COMMENT '币种',
    `plan_start_date`   DATE         DEFAULT NULL COMMENT '计划开始日期',
    `plan_end_date`     DATE         DEFAULT NULL COMMENT '计划结束日期',
    `actual_start_date` DATE         DEFAULT NULL COMMENT '实际开始日期',
    `actual_end_date`   DATE         DEFAULT NULL COMMENT '实际结束日期',
    `resource_status`   TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '资源状态：0未开始 1执行中 2已完成',
    `remark`            VARCHAR(500) DEFAULT NULL COMMENT '备注',
    `terminal`          VARCHAR(20)  DEFAULT NULL COMMENT '投放终端：pc/mobile/pc_mobile',
    `status`            TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '状态：0停用 1启用',
    `org_id`            BIGINT(20)   NOT NULL COMMENT '组织ID',
    `tenant_id`         BIGINT(20)   NOT NULL COMMENT '租户ID',
    `delete_flag`       TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除标志',
    `create_by`         BIGINT(20)   DEFAULT NULL COMMENT '创建人',
    `create_time`       DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`         BIGINT(20)   DEFAULT NULL COMMENT '更新人',
    `update_time`       DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`material_id`),
    INDEX `idx_apply_id` (`apply_id`),
    INDEX `idx_material_type` (`material_type`),
    INDEX `idx_resource_status` (`resource_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告资源表';

-- 1.5 广告台账表（执行明细）
CREATE TABLE IF NOT EXISTS `marketing_ad_ledger` (
    `ledger_id`            BIGINT(20)    NOT NULL COMMENT '台账ID（雪花主键）',
    `apply_id`             BIGINT(20)    NOT NULL COMMENT '关联广告申请ID',
    `channel_id`           BIGINT(20)    NOT NULL COMMENT '渠道ID',
    `channel_category`     VARCHAR(100)  DEFAULT NULL COMMENT '渠道类目',
    `product_keyword`      VARCHAR(255)  DEFAULT NULL COMMENT '商品/产品/关键词',
    `cost_type`            VARCHAR(50)   DEFAULT NULL COMMENT '费用类型',
    `cost_amount`          DECIMAL(14,2) DEFAULT 0.00 COMMENT '费用金额（原币）',
    `base_currency_amount` DECIMAL(14,2) DEFAULT 0.00 COMMENT '费用金额（本位币）',
    `currency`             VARCHAR(10)   DEFAULT 'RMB' COMMENT '币种',
    `plan_start_date`      DATE          DEFAULT NULL COMMENT '计划开始日期',
    `plan_end_date`        DATE          DEFAULT NULL COMMENT '计划结束日期',
    `plan_quantity`        INT(11)       DEFAULT 0 COMMENT '计划数量',
    `actual_start_date`    DATE          DEFAULT NULL COMMENT '成交/实际开始日期',
    `actual_end_date`      DATE          DEFAULT NULL COMMENT '结束日期',
    `planned_impressions`  BIGINT(20)    DEFAULT 0 COMMENT '计划打码量（展现量）',
    `actual_impressions`   BIGINT(20)    DEFAULT 0 COMMENT '实际打码量（展现量）',
    `status`               TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '执行状态：0待执行 1执行中 2暂停 3结束',
    `remark`               VARCHAR(500)  DEFAULT NULL COMMENT '备注',
    `org_id`               BIGINT(20)    NOT NULL COMMENT '组织ID',
    `tenant_id`            BIGINT(20)    NOT NULL COMMENT '租户ID',
    `delete_flag`          TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除标志',
    `create_by`            BIGINT(20)    DEFAULT NULL COMMENT '创建人',
    `create_time`          DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`            BIGINT(20)    DEFAULT NULL COMMENT '更新人',
    `update_time`          DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`ledger_id`),
    INDEX `idx_apply_id` (`apply_id`),
    INDEX `idx_channel_id` (`channel_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_plan_dates` (`plan_start_date`, `plan_end_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告台账执行明细表';

-- 1.6 消费台账表（月度数据统计）
CREATE TABLE IF NOT EXISTS `marketing_ad_consumption` (
    `consumption_id`       BIGINT(20)    NOT NULL COMMENT '消费记录ID（雪花主键）',
    `apply_id`             BIGINT(20)    DEFAULT NULL COMMENT '关联广告申请ID（可为空）',
    `channel_id`           BIGINT(20)    DEFAULT NULL COMMENT '渠道ID（历史兼容，可为空）',
    `channel_name`         VARCHAR(100)  DEFAULT NULL COMMENT '渠道名称（主关联字段）',
    `shop_account_id`      VARCHAR(100)  DEFAULT NULL COMMENT '店铺账号ID（同渠道多店铺区分）',
    `stat_year`            INT(4)        NOT NULL COMMENT '统计年份',
    `stat_month`           TINYINT(2)    NOT NULL COMMENT '统计月份（1-12）',
    `impressions`          BIGINT(20)    DEFAULT 0 COMMENT '展现量',
    `clicks`               BIGINT(20)    DEFAULT 0 COMMENT '点击量',
    `inquiry_count`        INT(11)       DEFAULT 0 COMMENT '询盘量',
    `ctr`                  DECIMAL(8,4)  DEFAULT 0.0000 COMMENT '点击率（%）',
    `search_ctr`           DECIMAL(8,4)  DEFAULT 0.0000 COMMENT '展现点击率（%）',
    `new_customer_ctr`     DECIMAL(8,4)  DEFAULT 0.0000 COMMENT '新客点击率（%）',
    `new_customer_count`   INT(11)       DEFAULT 0 COMMENT '���客咨询户数',
    `new_lead_count`       INT(11)       DEFAULT 0 COMMENT '新增线索数',
    `new_contact_count`    INT(11)       DEFAULT 0 COMMENT '新增联系人数',
    `avg_new_customer_cost` DECIMAL(14,2) DEFAULT 0.00 COMMENT '新客咨询户均成本',
    `cpc`                  DECIMAL(10,4) DEFAULT 0.0000 COMMENT '平均点击成本(CPC)',
    `consultation_cost`    DECIMAL(14,2) DEFAULT 0.00 COMMENT '单次咨询成本',
    `cac`                  DECIMAL(14,2) DEFAULT 0.00 COMMENT '平均获客成本(CAC)',
    `budget_executed`      DECIMAL(14,2) DEFAULT 0.00 COMMENT '预算执行金额',
    `actual_consumption`   DECIMAL(14,2) DEFAULT 0.00 COMMENT '实际消耗金额',
    `monthly_budget`       DECIMAL(14,2) DEFAULT 0.00 COMMENT '本月预算合计',
    `remark`               VARCHAR(500)  DEFAULT NULL COMMENT '备注',
    `org_id`               BIGINT(20)    NOT NULL COMMENT '组织ID',
    `tenant_id`            BIGINT(20)    NOT NULL COMMENT '租户ID',
    `delete_flag`          TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除标志',
    `create_by`            BIGINT(20)    DEFAULT NULL COMMENT '创建人',
    `create_time`          DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`            BIGINT(20)    DEFAULT NULL COMMENT '更新人',
    `update_time`          DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`consumption_id`),
    UNIQUE INDEX `uk_ten_channel_shop_year_month` (`tenant_id` ASC, `channel_name` ASC, `shop_account_id` ASC, `stat_year` ASC, `stat_month` ASC) USING BTREE COMMENT '租户渠道(名称)+店铺+年月唯一索引',
    INDEX `idx_channel_id` (`channel_id`),
    INDEX `idx_channel_name` (`channel_name`),
    INDEX `idx_stat_period` (`stat_year`, `stat_month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告消费台账月度统计表';


-- ==================================================================
-- 第二部分：种子数据
-- ==================================================================

-- 2.1 广告渠道字典种子数据（系统级字典，tenant_id/org_id=0）
INSERT IGNORE INTO `marketing_ad_channel` (`channel_id`, `channel_code`, `channel_name`, `icon`, `platform_type`, `sort_order`, `subtitle`, `tag_text`, `tag_icon`, `status`, `org_id`, `tenant_id`, `delete_flag`, `create_time`) VALUES
(1, 'alibaba',    '阿里巴巴国际站', 'A',   'B2B',  1, 'gaimcos-official',     '阿里巴巴官方',   'office-building', 1, 0, 0, 0, NOW()),
(2, 'google',     '谷歌广告',       'G',   'SEM',  2, 'gaimcos.com',         '飞书互动（代运营）', 'promotion',       1, 0, 0, 0, NOW()),
(3, 'facebook',   'Facebook',      'F',   'SNS',  3, 'b-alice Official',    '水瓜移动',          'water',           1, 0, 0, 0, NOW()),
(4, 'zhongguotu', '中国制造网',     'C',   'B2B',  4, 'gaimcos-cn',         '中国制造网官方',   'office-building', 1, 0, 0, 0, NOW()),
(5, 'youtube',    'YouTube',       'Y',   '视频', 5, 'GaIMCOS Official',    'YouTube官方',      'video-camera',    1, 0, 0, 0, NOW());


-- ==================================================================
-- 第三部分：编码规则预置模板
-- 格式 AD-yyMMdd-NNN（示例：AD-260801-001）
-- 关键：module_id 指向顶级「营销管理」模块（动态取，与 edm_*/bo_* 等营销单据一致）
-- ==================================================================

-- 3.1 预置模板主表
INSERT IGNORE INTO `m_code_rule_bill`
    (`bill_id`, `module_id`, `sys_bill_id`, `bill_name`, `bill_key`, `code_unique_key`,
     `code_preview`, `remark`, `is_enabled`, `is_build_in`, `delete_flag`, `create_time`)
VALUES
    (1881000000022,
     1807965066766086144,
     1881000000021, '广告申请单', 'ADAPPLY',
     '2c2eb09c4e325682a24f98a32dc4870b',
     'AD-260801-001', '广告申请单预置编码规则', 0, 1, 0, NOW());

-- 3.1 兜底：确保 module_id 指向顶级「营销管理」模块
UPDATE `m_code_rule_bill`
SET `module_id` = 1807965066766086144
WHERE `sys_bill_id` = 1881000000021;

-- 3.2 预置模板分段
-- 段1：常量 AD
INSERT IGNORE INTO `m_code_rule_segment`
    (`segment_id`, `bill_id`, `segment_order`, `segment_type`, `segment_value`,
     `segment_level`, `reset_cycle`, `segment_separator`, `unique_segment_key`)
VALUES (1881000000023, 1881000000022, 1, 1, 'AD', 0, 0, '-', NULL);

-- 段2：日期 yyMMdd
INSERT IGNORE INTO `m_code_rule_segment`
    (`segment_id`, `bill_id`, `segment_order`, `segment_type`, `segment_value`,
     `segment_level`, `reset_cycle`, `segment_separator`, `unique_segment_key`)
VALUES (1881000000024, 1881000000022, 2, 2, 'yyMMdd', 2, 0, '-', NULL);

-- 段3：流水号 3 位（按年重置）
INSERT IGNORE INTO `m_code_rule_segment`
    (`segment_id`, `bill_id`, `segment_order`, `segment_type`, `segment_value`,
     `segment_level`, `reset_cycle`, `segment_separator`, `unique_segment_key`)
VALUES (1881000000025, 1881000000022, 3, 3, '3', 6, 5, '', 'cbe6b1954289d14d2b4f15d2c5424d18');


-- ==================================================================
-- 第四部分：sys_rule_bill 单据注册
-- 关键：module_id 指向顶级「营销管理」模块（1807965066766086144）
--       AD_APPLY 的 is_approve_enable=1, is_code_rule_enable=1
-- ==================================================================

INSERT IGNORE INTO `sys_rule_bill`
    (`id`, `bill_code`, `bill_name`, `bill_operation_scene`, `module_id`, `menu_id`,
     `is_approve_enable`, `is_code_rule_enable`, `is_print_enable`, `create_time`)
VALUES
    (1881000000021, 'AD_APPLY', '广告申请单', '0',
     1807965066766086144,
     2084839754758444112, 1, 1, 0, NOW()),
    (1881000000031, 'AD_LEDGER', '广告台账', NULL,
     1807965066766086144,
     2084839754758444113, 0, 0, 0, NOW()),
    (1881000000041, 'AD_CONSUMPTION', '消费台账', NULL,
     1807965066766086144,
     2084839754758444114, 0, 0, 0, NOW());

-- 兜底：确保编码规则开关开启
UPDATE `sys_rule_bill` SET `is_code_rule_enable` = 1 WHERE `bill_code` = 'AD_APPLY';

-- 兜底：确保 module_id 指向顶级「营销管理」模块
UPDATE `sys_rule_bill`
SET `module_id` = 1807965066766086144
WHERE `bill_code` IN ('AD_APPLY', 'AD_LEDGER', 'AD_CONSUMPTION');


-- ==================================================================
-- 第五部分：sys_rule_bill_module 单据模块
-- ==================================================================

INSERT IGNORE INTO `sys_rule_bill_module`
    (`id`, `bill_id`, `mdl_code`, `mdl_name`, `is_base`, `is_package`, `sort`, `db_tables`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000001031, 1881000000021, 'base', '基本信息', b'1', b'1', 1, 'marketing_ad_apply',
     '1681833346817495040', 'admin', NOW()),
    (1881000001032, 1881000000031, 'base', '基本信息', b'1', b'1', 1, 'marketing_ad_material',
     '1681833346817495040', 'admin', NOW()),
    (1881000001033, 1881000000041, 'base', '基本信息', b'1', b'1', 1, 'marketing_ad_consumption',
     '1681833346817495040', 'admin', NOW());


-- ==================================================================
-- 第六部分：菜单 & 按钮权限
-- ==================================================================

-- 6.1 目录：广告管理（parent_id 硬编码为「营销管理」顶级模块 1807965066766086144）
-- 避免 sys_menu 同表 INSERT 子查询触发 MySQL 1093 错误
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `parent_ids`, `btn_flag`, `btn_type`,
                        `order_num`, `menu_type`, `permission`, `is_dynamic_data_scope`,
                        `is_field_config`, `is_view_system_created_bill`, `is_frame`,
                        `request_path`, `remarks`, `delete_flag`)
VALUES (2084839754758444111, '广告管理', 1807965066766086144, '1807965066766086144',
        NULL, NULL, 10, 0, NULL, 0, 0, 0, 0, '/ad', '广告管理模块目录', 0);

-- 6.2 菜单：广告申请 / 广告台账 / 消费台账
-- parent_id 硬编码为「营销管理」顶级模块 1807965066766086144（避免 sys_menu 同表 INSERT 子查询触发 1093）
-- parent_ids 同理硬编码
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `parent_ids`, `btn_flag`, `btn_type`,
                        `order_num`, `menu_type`, `permission`, `is_dynamic_data_scope`,
                        `is_field_config`, `is_view_system_created_bill`, `is_frame`,
                        `request_path`, `remarks`, `delete_flag`)
VALUES
    (2084839754758444112, '广告申请', 2084839754758444111, '1807965066766086144,2084839754758444111', NULL, NULL,
     1, 1, 'ad:apply:page', 1, 0, 0, 0, '/ad/apply', '广告申请列表页', 0),
    (2084839754758444113, '广告台账', 2084839754758444111, '1807965066766086144,2084839754758444111', NULL, NULL,
     2, 1, 'ad:ledger:page', 0, 0, 0, 0, '/ad/ledger', '广告台账执行列表页', 0),
    (2084839754758444114, '消费台账', 2084839754758444111, '1807965066766086144,2084839754758444111', NULL, NULL,
     3, 1, 'ad:consumption:page', 0, 0, 0, 0, '/ad/consumption', '消费台账月度数据页', 0);

-- 6.3 按钮：广告申请
-- 说明：原 ad:apply:detail(查看) 与 ad:ledger:viewApply(查看申请单) 是同一动作（查看广告申请详情），
--       统一保留台账侧 ad:ledger:viewApply(4131)，此处不再定义查看按钮
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `parent_ids`, `btn_flag`, `btn_type`,
                        `order_num`, `menu_type`, `permission`, `is_dynamic_data_scope`,
                        `is_field_config`, `is_view_system_created_bill`, `is_frame`,
                        `request_path`, `remarks`, `delete_flag`)
VALUES
    (2084839754758444115, '新增', 2084839754758444112, '2084839754758444111,2084839754758444112', 'add', 1,
     1, 2, 'ad:apply:add', 0, 0, 0, 0, NULL, '新增广告申请', 0),
    (2084839754758444116, '编辑', 2084839754758444112, '2084839754758444111,2084839754758444112', 'edit', 1,
     2, 2, 'ad:apply:edit', 0, 0, 0, 0, NULL, '编辑广告申请', 0),
    (2084839754758444117, '删除', 2084839754758444112, '2084839754758444111,2084839754758444112', 'delete', 1,
     3, 2, 'ad:apply:delete', 0, 0, 0, 0, NULL, '删除广告申请', 0),
    (2084839754758444118, '提交', 2084839754758444112, '2084839754758444111,2084839754758444112', 'submit', 1,
     4, 2, 'ad:apply:submit', 0, 0, 0, 0, NULL, '提交/送审广告申请', 0);

-- 6.4 按钮：广告台账
-- 说明：原 ad:ledger:add / ad:ledger:updateStatus / ad:ledger:detail 前端均未引用，已移除；
--       台账实际使用的权限仅 ad:ledger:edit(4130) / ad:ledger:viewApply(4131)，见 6.6.2
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `parent_ids`, `btn_flag`, `btn_type`,
                        `order_num`, `menu_type`, `permission`, `is_dynamic_data_scope`,
                        `is_field_config`, `is_view_system_created_bill`, `is_frame`,
                        `request_path`, `remarks`, `delete_flag`)
VALUES
    (2084839754758444130, '编辑', 2084839754758444113, '2084839754758444111,2084839754758444113', 'edit', 1,
     1, 2, 'ad:ledger:edit', 0, 0, 0, 0, NULL, '编辑台账记录', 0),
    (2084839754758444131, '查看申请单', 2084839754758444113, '2084839754758444111,2084839754758444113', 'viewApply', 1,
     2, 2, 'ad:ledger:viewApply', 0, 0, 0, 0, NULL, '跳转查看关联广告申请单', 0);

-- 6.5 按钮：消费台账
-- 说明：原 ad:consumption:save / ad:consumption:detail 前端均未引用，已移除；
--       保存动作由 ad:consumption:edit(4133) 控制，无独立查看入口
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `parent_ids`, `btn_flag`, `btn_type`,
                        `order_num`, `menu_type`, `permission`, `is_dynamic_data_scope`,
                        `is_field_config`, `is_view_system_created_bill`, `is_frame`,
                        `request_path`, `remarks`, `delete_flag`)
VALUES
    (2084839754758444124, '导出', 2084839754758444114, '2084839754758444111,2084839754758444114', 'export', 2,
     1, 2, 'ad:consumption:export', 0, 0, 0, 0, NULL, '导出消费台账(高级按钮)', 0);

-- 6.6 补充按钮（提测发现缺失）
-- 6.6.1 广告申请：生成付款申请 / 审核 / 保存草稿 / 店铺配置
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `parent_ids`, `btn_flag`, `btn_type`,
                        `order_num`, `menu_type`, `permission`, `is_dynamic_data_scope`,
                        `is_field_config`, `is_view_system_created_bill`, `is_frame`,
                        `request_path`, `remarks`, `delete_flag`)
VALUES
    (2084839754758444126, '生成付款申请', 2084839754758444112, '2084839754758444111,2084839754758444112', 'generatePayment', 1,
     6, 2, 'ad:apply:generatePayment', 0, 0, 0, 0, NULL, '生成付款申请单', 0),
    (2084839754758444127, '审核', 2084839754758444112, '2084839754758444111,2084839754758444112', 'audit', 2,
     7, 2, 'ad:apply:audit', 0, 0, 0, 0, NULL, '审批/审核广告申请(高级功能)', 0),
    (2084839754758444128, '保存草稿', 2084839754758444112, '2084839754758444111,2084839754758444112', 'save', 1,
     8, 2, 'ad:apply:save', 0, 0, 0, 0, NULL, '保存草稿', 0),
    (2084839754758444129, '店铺配置', 2084839754758444112, '2084839754758444111,2084839754758444112', 'shopConfig', 1,
     9, 2, 'ad:apply:shopConfig', 0, 0, 0, 0, NULL, '配置投放店铺', 0);

-- 6.6.3 消费台账：新增 / 修改 / 删除 / 导入
INSERT IGNORE INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `parent_ids`, `btn_flag`, `btn_type`,
                        `order_num`, `menu_type`, `permission`, `is_dynamic_data_scope`,
                        `is_field_config`, `is_view_system_created_bill`, `is_frame`,
                        `request_path`, `remarks`, `delete_flag`)
VALUES
    (2084839754758444132, '新增', 2084839754758444114, '2084839754758444111,2084839754758444114', 'add', 1,
     2, 2, 'ad:consumption:add', 0, 0, 0, 0, NULL, '新增消费记账', 0),
    (2084839754758444133, '修改', 2084839754758444114, '2084839754758444111,2084839754758444114', 'edit', 1,
     3, 2, 'ad:consumption:edit', 0, 0, 0, 0, NULL, '修改消费记账', 0),
    (2084839754758444134, '删除', 2084839754758444114, '2084839754758444111,2084839754758444114', 'delete', 1,
     4, 2, 'ad:consumption:delete', 0, 0, 0, 0, NULL, '删除消费记账', 0),
    (2084839754758444135, '导入', 2084839754758444114, '2084839754758444111,2084839754758444114', 'import', 1,
     5, 2, 'ad:consumption:import', 0, 0, 0, 0, NULL, '导入消费台账(高级按钮)', 0);


-- ==================================================================
-- 第七部分：角色权限 & 功能组授权
-- 说明：不再按产品版本(pv_id)固定授权，改为「按已有智能营销模块权限的租户」收敛授权，
--       并把广告菜单加入「智能营销」功能组(2001600081370755072)。
--       智能营销模块锚点菜单：顶级「营销管理」1807965066766086144
--       （智能营销功能组内的线索管理/邮件营销/展会营销均挂在该顶级菜单下）。
-- ==================================================================

-- 7.1 给「已有智能营销模块权限」租户的总经理角色授权
--     判断标准：该租户在 sys_role_menu 中已授权顶级「营销管理」锚点菜单(1807965066766086144)
REPLACE INTO `sys_role_menu`
    (SELECT role.role_id, menu.menu_id, 1, role.tenant_id
     FROM sys_menu menu, sys_role role
     WHERE menu.menu_id IN (
         2084839754758444111,  -- 目录
         2084839754758444112, 2084839754758444113, 2084839754758444114,  -- 菜单
         2084839754758444115, 2084839754758444116, 2084839754758444117, 2084839754758444118,  -- 广告申请按钮(新增/编辑/删除/提交)
         2084839754758444124,  -- 消费台账导出
         2084839754758444126, 2084839754758444127, 2084839754758444128, 2084839754758444129,  -- 广告申请补充按钮
         2084839754758444130, 2084839754758444131,  -- 广告台账按钮(编辑/查看申请单)
         2084839754758444132, 2084839754758444133, 2084839754758444134, 2084839754758444135   -- 消费台账补充按钮
     )
     AND role.tenant_id IN (
         -- 已有智能营销模块权限的租户（已授权顶级「营销管理」锚点菜单）
         SELECT DISTINCT sr.tenant_id
         FROM sys_role_menu srm
         JOIN sys_role sr ON sr.role_id = srm.role_id
         WHERE srm.menu_id = 1807965066766086144
     )
     AND (role.role_code = 'GENERAL_MANAGER'));

-- 7.2 给「已有智能营销模块权限」租户登记可见菜单
--     不再写入 sys_pv_menu（按版本），改为写入 sys_tenant_menu（按租户），
--     与诊断结论「菜单需在 sys_role_menu 授权 且 在 sys_pv_menu 或 sys_tenant_menu 登记」一致。
REPLACE INTO `sys_tenant_menu` (menu_id, tenant_id, create_by, create_time)
SELECT m.menu_id, t.tenant_id, 1681833346817495040, NOW()
FROM (
    SELECT 2084839754758444111 AS menu_id  -- 目录
    UNION ALL SELECT 2084839754758444112   -- 广告申请
    UNION ALL SELECT 2084839754758444113   -- 广告台账
    UNION ALL SELECT 2084839754758444114   -- 消费台账
    UNION ALL SELECT 2084839754758444115   -- 广告申请-新增
    UNION ALL SELECT 2084839754758444116   -- 广告申请-编辑
    UNION ALL SELECT 2084839754758444117   -- 广告申请-删除
    UNION ALL SELECT 2084839754758444118   -- 广告申请-提交
    UNION ALL SELECT 2084839754758444124   -- 消费台账-导出
    UNION ALL SELECT 2084839754758444126   -- 广告申请-生成付款申请
    UNION ALL SELECT 2084839754758444127   -- 广告申请-审核
    UNION ALL SELECT 2084839754758444128   -- 广告申请-保存草稿
    UNION ALL SELECT 2084839754758444129   -- 广告申请-店铺配置
    UNION ALL SELECT 2084839754758444130   -- 广告台账-编辑
    UNION ALL SELECT 2084839754758444131   -- 广告台账-查看申请单
    UNION ALL SELECT 2084839754758444132   -- 消费台账-新增
    UNION ALL SELECT 2084839754758444133   -- 消费台账-修改
    UNION ALL SELECT 2084839754758444134   -- 消费台账-删除
    UNION ALL SELECT 2084839754758444135   -- 消费台账-导入
) m
CROSS JOIN (
    SELECT DISTINCT sr.tenant_id
    FROM sys_role_menu srm
    JOIN sys_role sr ON sr.role_id = srm.role_id
    WHERE srm.menu_id = 1807965066766086144
) t;

-- 7.3 广告菜单加入「智能营销」功能组(2001600081370755072)
--     id 复用菜单ID（前缀替换为 5，保证唯一且不冲突），INSERT IGNORE 幂等可重跑
INSERT IGNORE INTO `sys_menu_group_relation` (id, menu_id, group_id, create_by, create_time)
SELECT (menu_id - 2084839754758444111) + 5084839754758444111 AS id,
       menu_id, 2001600081370755072, 1681833346817495040, NOW()
FROM sys_menu
WHERE menu_id IN (
    2084839754758444111,  -- 目录
    2084839754758444112, 2084839754758444113, 2084839754758444114,  -- 菜单
    2084839754758444115, 2084839754758444116, 2084839754758444117, 2084839754758444118,  -- 广告申请按钮
    2084839754758444124,  -- 消费台账导出
    2084839754758444126, 2084839754758444127, 2084839754758444128, 2084839754758444129,  -- 广告申请补充按钮
    2084839754758444130, 2084839754758444131,  -- 广告台账按钮
    2084839754758444132, 2084839754758444133, 2084839754758444134, 2084839754758444135   -- 消费台账补充按钮
);


-- ==================================================================
-- 第八部分：列设置（字段配置）—— 与 dev1-erp 当前保持一致
-- ==================================================================

-- 8.1 模块字段定义（sys_rule_bill_field）
-- 8.1.1 广告申请（13 列）
INSERT IGNORE INTO `sys_rule_bill_field`
    (`id`, `mdl_id`, `s_table`, `s_field_code`, `s_field_name`, `field_code`, `field_name`, `is_enable_config`, `sort`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000002001, 1881000001031, 'marketing_ad_apply', 'apply_no', '申请编号', 'applyNo', '申请编号', b'0', 1, '1681833346817495040', 'admin', NOW()),
    (1881000002002, 1881000001031, 'marketing_ad_apply', 'plan_name', '计划名称', 'planName', '计划名称', b'0', 2, '1681833346817495040', 'admin', NOW()),
    (1881000002003, 1881000001031, 'marketing_ad_apply', 'brand_product', '品牌名称', 'brandProduct', '品牌名称', b'0', 3, '1681833346817495040', 'admin', NOW()),
    (1881000002004, 1881000001031, 'marketing_ad_apply', 'channel_name', '投放渠道', 'channelName', '投放渠道', b'0', 4, '1681833346817495040', 'admin', NOW()),
    (1881000002005, 1881000001031, NULL, NULL, '', 'shopName', '店铺名称', b'0', 5, '1681833346817495040', 'admin', NOW()),
    (1881000002006, 1881000001031, 'marketing_ad_apply', 'applicant_name', '申请人', 'applicantName', '申请人', b'0', 6, '1681833346817495040', 'admin', NOW()),
    (1881000002007, 1881000001031, 'marketing_ad_apply', 'dept_name', '申请部门', 'deptName', '申请部门', b'0', 7, '1681833346817495040', 'admin', NOW()),
    (1881000002012, 1881000001031, 'marketing_ad_apply', 'status', '审核状态', 'status', '审核状态', b'0', 8, '1681833346817495040', 'admin', NOW()),
    (1881000002008, 1881000001031, 'marketing_ad_apply', 'total_budget', '申请预算总额', 'totalBudget', '申请预算总额', b'0', 9, '1681833346817495040', 'admin', NOW()),
    (1881000002060, 1881000001031, 'marketing_ad_apply', 'currency', '币别', 'currency', '币别', b'0', 10, '1681833346817495040', 'admin', NOW()),
    (1881000002009, 1881000001031, 'marketing_ad_apply', 'service_provider', '服务商', 'serviceProvider', '服务商', b'0', 11, '1681833346817495040', 'admin', NOW()),
    -- 申请付款总额 / 付款申请单号：数据实时查询（fms 关联表），无实际存储列，此处仅注册列表列配置
    (1881000002010, 1881000001031, NULL, NULL, '', 'paidAmount', '申请付款总额', b'0', 12, '1681833346817495040', 'admin', NOW()),
    (1881000002011, 1881000001031, NULL, NULL, '', 'paymentNo', '付款申请单号', b'0', 13, '1681833346817495040', 'admin', NOW());

-- 8.1.2 广告台账（19 列）
INSERT IGNORE INTO `sys_rule_bill_field`
    (`id`, `mdl_id`, `s_table`, `s_field_code`, `s_field_name`, `field_code`, `field_name`, `is_enable_config`, `sort`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000002022, 1881000001032, 'marketing_ad_apply', 'channel_name', '渠道名称', 'channelCategory', '渠道名称', b'0', 1, '1681833346817495040', 'admin', NOW()),
    (1881000002021, 1881000001032, 'marketing_ad_apply', 'brand_product', '品牌名称', 'brandProduct', '品牌名称', b'0', 2, '1681833346817495040', 'admin', NOW()),
    (1881000002023, 1881000001032, 'marketing_ad_material', 'material_type', '资源类型', 'resourceType', '资源类型', b'0', 3, '1681833346817495040', 'admin', NOW()),
    (1881000002024, 1881000001032, 'marketing_ad_material', 'material_name', '产品关键词', 'productKeyword', '产品关键词', b'0', 4, '1681833346817495040', 'admin', NOW()),
    (1881000002025, 1881000001032, 'marketing_ad_apply', 'applicant_name', '申请人', 'applicantName', '申请人', b'0', 5, '1681833346817495040', 'admin', NOW()),
    (1881000002026, 1881000001032, 'marketing_ad_apply', 'apply_date', '申请日期', 'applyDate', '申请日期', b'0', 6, '1681833346817495040', 'admin', NOW()),
    (2083110458562707460, 1881000001032, 'marketing_ad_apply', 'apply_no', '关联广告申请', 'applyNo', '关联广告申请', b'0', 7, '1681833346817495040', 'admin', NOW()),
    (1881000002027, 1881000001032, 'marketing_ad_material', 'cost_type', '费用类型', 'costType', '费用类型', b'0', 8, '1681833346817495040', 'admin', NOW()),
    (1881000002028, 1881000001032, 'marketing_ad_material', 'cost_amount', '费用金额', 'costAmount', '费用金额', b'0', 9, '1681833346817495040', 'admin', NOW()),
    (1881000002037, 1881000001032, 'marketing_ad_material', 'resource_status', '状态', 'resourceStatus', '状态', b'0', 10, '1681833346817495040', 'admin', NOW()),
    (1881000002029, 1881000001032, 'marketing_ad_material', 'plan_start_date', '计划开始日期', 'planStartDate', '计划开始日期', b'0', 11, '1681833346817495040', 'admin', NOW()),
    (1881000002030, 1881000001032, 'marketing_ad_material', 'plan_end_date', '计划结束日期', 'planEndDate', '计划结束日期', b'0', 12, '1681833346817495040', 'admin', NOW()),
    (1881000002031, 1881000001032, NULL, NULL, '', 'planExecMonths', '计划执行月数', b'0', 13, '1681833346817495040', 'admin', NOW()),
    (1881000002032, 1881000001032, 'marketing_ad_material', 'actual_start_date', '实际开始日期', 'actualStartDate', '实际开始日期', b'0', 14, '1681833346817495040', 'admin', NOW()),
    (1881000002033, 1881000001032, 'marketing_ad_material', 'actual_end_date', '实际结束日期', 'actualEndDate', '实际结束日期', b'0', 15, '1681833346817495040', 'admin', NOW()),
    (1881000002034, 1881000001032, NULL, NULL, '', 'actualExecMonths', '实际执行月数', b'0', 16, '1681833346817495040', 'admin', NOW()),
    (1881000002035, 1881000001032, NULL, NULL, '', 'planMonthlyAmort', '计划月均摊', b'0', 17, '1681833346817495040', 'admin', NOW()),
    (1881000002036, 1881000001032, NULL, NULL, '', 'actualMonthlyAmort', '实际月均摊', b'0', 18, '1681833346817495040', 'admin', NOW()),
    (1881000002038, 1881000001032, 'marketing_ad_material', 'remark', '备注', 'remark', '备注', b'0', 19, '1681833346817495040', 'admin', NOW());

-- 8.1.3 消费台账（15 列）
INSERT IGNORE INTO `sys_rule_bill_field`
    (`id`, `mdl_id`, `s_table`, `s_field_code`, `s_field_name`, `field_code`, `field_name`, `is_enable_config`, `sort`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000002041, 1881000001033, 'marketing_ad_consumption', 'stat_month', '月份', 'statMonth', '月份', b'0', 1, '1681833346817495040', 'admin', NOW()),
    (1881000002042, 1881000001033, 'marketing_ad_consumption', 'impressions', '曝光量', 'impressions', '曝光量', b'0', 2, '1681833346817495040', 'admin', NOW()),
    (1881000002043, 1881000001033, 'marketing_ad_consumption', 'clicks', '点击量', 'clicks', '点击量', b'0', 3, '1681833346817495040', 'admin', NOW()),
    (1881000002044, 1881000001033, 'marketing_ad_consumption', 'ctr', '曝光点击率', 'ctr', '曝光点击率', b'0', 4, '1681833346817495040', 'admin', NOW()),
    (1881000002045, 1881000001033, 'marketing_ad_consumption', 'inquiry_count', '询盘量', 'inquiryCount', '询盘量', b'0', 5, '1681833346817495040', 'admin', NOW()),
    (1881000002046, 1881000001033, NULL, NULL, '', 'inquiryRate', '点击询盘率', b'0', 6, '1681833346817495040', 'admin', NOW()),
    (1881000002047, 1881000001033, 'marketing_ad_consumption', 'new_lead_count', '新增线索数', 'newLeadCount', '新增线索数', b'0', 7, '1681833346817495040', 'admin', NOW()),
    (1881000002048, 1881000001033, 'marketing_ad_consumption', 'new_customer_count', '新增客户数', 'newCustomerCount', '新增客户数', b'0', 8, '1681833346817495040', 'admin', NOW()),
    (1881000002049, 1881000001033, 'marketing_ad_consumption', 'new_contact_count', '新增联系人', 'newContactCount', '新增联系人', b'0', 9, '1681833346817495040', 'admin', NOW()),
    (1881000002050, 1881000001033, NULL, NULL, '', 'amortizedConsumption', '均摊消耗', b'0', 10, '1681833346817495040', 'admin', NOW()),
    (1881000002051, 1881000001033, 'marketing_ad_consumption', 'actual_consumption', '实际消耗', 'actualConsumption', '实际消耗', b'0', 11, '1681833346817495040', 'admin', NOW()),
    (1881000002052, 1881000001033, NULL, NULL, '', 'totalConsumption', '消耗合计', b'0', 12, '1681833346817495040', 'admin', NOW()),
    (1881000002053, 1881000001033, 'marketing_ad_consumption', 'cpc', 'CPC', 'cpc', 'CPC', b'0', 13, '1681833346817495040', 'admin', NOW()),
    (1881000002054, 1881000001033, 'marketing_ad_consumption', 'consultation_cost', '询盘成本', 'inquiryCost', '询盘成本', b'0', 14, '1681833346817495040', 'admin', NOW()),
    (1881000002055, 1881000001033, 'marketing_ad_consumption', 'cac', 'CAC', 'cac', 'CAC', b'0', 15, '1681833346817495040', 'admin', NOW());

-- 8.2 菜单列表方案（sys_rule_field_scheme，scheme_type=1）
INSERT IGNORE INTO `sys_rule_field_scheme`
    (`id`, `scheme_type`, `bill_id`, `mdl_id`, `scheme_code`, `scheme_name`, `menu_id`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000003011, 1, 1881000000021, 1881000001031, 'ad:apply:page:list', '列表', 2084839754758444112, '1681833346817495040', 'admin', NOW()),
    (1881000003012, 1, 1881000000031, 1881000001032, 'ad:ledger:page:list', '列表', 2084839754758444113, '1681833346817495040', 'admin', NOW()),
    (1881000003013, 1, 1881000000041, 1881000001033, 'ad:consumption:page:list', '列表', 2084839754758444114, '1681833346817495040', 'admin', NOW());

-- 8.3 方案字段开关（sys_rule_field）—— 与 dev1-erp 当前列顺序精确一致
-- 8.3.1 广告申请（13 个字段）
INSERT IGNORE INTO `sys_rule_field`
    (`field_id`, `scheme_id`, `is_enable_config`, `is_hidden_config`, `tenant_enable`, `sort`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000002001, 1881000003011, b'1', b'0', b'1', 1, '1681833346817495040', 'admin', NOW()),
    (1881000002002, 1881000003011, b'1', b'0', b'1', 2, '1681833346817495040', 'admin', NOW()),
    (1881000002003, 1881000003011, b'1', b'0', b'1', 3, '1681833346817495040', 'admin', NOW()),
    (1881000002004, 1881000003011, b'1', b'0', b'1', 4, '1681833346817495040', 'admin', NOW()),
    (1881000002005, 1881000003011, b'1', b'0', b'1', 5, '1681833346817495040', 'admin', NOW()),
    (1881000002006, 1881000003011, b'1', b'0', b'1', 6, '1681833346817495040', 'admin', NOW()),
    (1881000002007, 1881000003011, b'1', b'0', b'1', 7, '1681833346817495040', 'admin', NOW()),
    (1881000002012, 1881000003011, b'1', b'0', b'1', 8, '1681833346817495040', 'admin', NOW()),
    (1881000002008, 1881000003011, b'1', b'0', b'1', 9, '1681833346817495040', 'admin', NOW()),
    (1881000002060, 1881000003011, b'1', b'0', b'1', 10, '1681833346817495040', 'admin', NOW()),
    (1881000002009, 1881000003011, b'1', b'0', b'1', 11, '1681833346817495040', 'admin', NOW()),
    (1881000002010, 1881000003011, b'1', b'0', b'1', 12, '1681833346817495040', 'admin', NOW()),
    (1881000002011, 1881000003011, b'1', b'0', b'1', 13, '1681833346817495040', 'admin', NOW());

-- 8.3.2 广告台账（19 个字段）
INSERT IGNORE INTO `sys_rule_field`
    (`field_id`, `scheme_id`, `is_enable_config`, `is_hidden_config`, `tenant_enable`, `sort`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000002022, 1881000003012, b'1', b'0', b'1', 1, '1681833346817495040', 'admin', NOW()),
    (1881000002021, 1881000003012, b'1', b'0', b'1', 2, '1681833346817495040', 'admin', NOW()),
    (1881000002023, 1881000003012, b'1', b'0', b'1', 3, '1681833346817495040', 'admin', NOW()),
    (1881000002024, 1881000003012, b'1', b'0', b'1', 4, '1681833346817495040', 'admin', NOW()),
    (1881000002025, 1881000003012, b'1', b'0', b'1', 5, '1681833346817495040', 'admin', NOW()),
    (1881000002026, 1881000003012, b'1', b'0', b'1', 6, '1681833346817495040', 'admin', NOW()),
    (2083110458562707460, 1881000003012, b'1', b'0', b'1', 7, '1681833346817495040', 'admin', NOW()),
    (1881000002027, 1881000003012, b'1', b'0', b'1', 8, '1681833346817495040', 'admin', NOW()),
    (1881000002028, 1881000003012, b'1', b'0', b'1', 9, '1681833346817495040', 'admin', NOW()),
    (1881000002037, 1881000003012, b'1', b'0', b'1', 10, '1681833346817495040', 'admin', NOW()),
    (1881000002029, 1881000003012, b'1', b'0', b'1', 11, '1681833346817495040', 'admin', NOW()),
    (1881000002030, 1881000003012, b'1', b'0', b'1', 12, '1681833346817495040', 'admin', NOW()),
    (1881000002031, 1881000003012, b'1', b'0', b'1', 13, '1681833346817495040', 'admin', NOW()),
    (1881000002032, 1881000003012, b'1', b'0', b'1', 14, '1681833346817495040', 'admin', NOW()),
    (1881000002033, 1881000003012, b'1', b'0', b'1', 15, '1681833346817495040', 'admin', NOW()),
    (1881000002034, 1881000003012, b'1', b'0', b'1', 16, '1681833346817495040', 'admin', NOW()),
    (1881000002035, 1881000003012, b'1', b'0', b'1', 17, '1681833346817495040', 'admin', NOW()),
    (1881000002036, 1881000003012, b'1', b'0', b'1', 18, '1681833346817495040', 'admin', NOW()),
    (1881000002038, 1881000003012, b'1', b'0', b'1', 19, '1681833346817495040', 'admin', NOW());

-- 8.3.3 消费台账（15 个字段）
INSERT IGNORE INTO `sys_rule_field`
    (`field_id`, `scheme_id`, `is_enable_config`, `is_hidden_config`, `tenant_enable`, `sort`,
     `create_by`, `create_name`, `create_time`)
VALUES
    (1881000002041, 1881000003013, b'1', b'0', b'1', 1, '1681833346817495040', 'admin', NOW()),
    (1881000002042, 1881000003013, b'1', b'0', b'1', 2, '1681833346817495040', 'admin', NOW()),
    (1881000002043, 1881000003013, b'1', b'0', b'1', 3, '1681833346817495040', 'admin', NOW()),
    (1881000002044, 1881000003013, b'1', b'0', b'1', 4, '1681833346817495040', 'admin', NOW()),
    (1881000002045, 1881000003013, b'1', b'0', b'1', 5, '1681833346817495040', 'admin', NOW()),
    (1881000002046, 1881000003013, b'1', b'0', b'1', 6, '1681833346817495040', 'admin', NOW()),
    (1881000002047, 1881000003013, b'1', b'0', b'1', 7, '1681833346817495040', 'admin', NOW()),
    (1881000002048, 1881000003013, b'1', b'0', b'1', 8, '1681833346817495040', 'admin', NOW()),
    (1881000002049, 1881000003013, b'1', b'0', b'1', 9, '1681833346817495040', 'admin', NOW()),
    (1881000002050, 1881000003013, b'1', b'0', b'1', 10, '1681833346817495040', 'admin', NOW()),
    (1881000002051, 1881000003013, b'1', b'0', b'1', 11, '1681833346817495040', 'admin', NOW()),
    (1881000002052, 1881000003013, b'1', b'0', b'1', 12, '1681833346817495040', 'admin', NOW()),
    (1881000002053, 1881000003013, b'1', b'0', b'1', 13, '1681833346817495040', 'admin', NOW()),
    (1881000002054, 1881000003013, b'1', b'0', b'1', 14, '1681833346817495040', 'admin', NOW()),
    (1881000002055, 1881000003013, b'1', b'0', b'1', 15, '1681833346817495040', 'admin', NOW());

-- 8.3.4 流程变量
INSERT INTO `pcs_re_variable` (`id`, `category_id`, `name`, `f_column`, `description`, `bill_id`, `bill_name`, `org_id`, `tenant_id`) VALUES (2086978102493011970, NULL, '申请部门', 'deptName', '', 1881000000021, NULL, -1, 0);
INSERT INTO `pcs_re_variable` (`id`, `category_id`, `name`, `f_column`, `description`, `bill_id`, `bill_name`, `org_id`, `tenant_id`) VALUES (2086978038307577858, NULL, '预算总额', 'totalBudget', '', 1881000000021, NULL, -1, 0);
INSERT INTO `pcs_re_variable` (`id`, `category_id`, `name`, `f_column`, `description`, `bill_id`, `bill_name`, `org_id`, `tenant_id`) VALUES (2086978038307577859, NULL, '预算总额（本位币）', 'baseCurrencyAmount', '', 1881000000021, NULL, -1, 0);

-- ==================================================================
-- 第九部分：广告类型 - 辅助资料初始化（幂等，可重复执行）
-- 1) 在系统字典 sys_auxiliary_type 中新增辅助资料分类「广告类型」(AdResourceType)
-- 2) 将 6 个基础广告类型初始化到 m_auxiliary（系统内置表，跨租户/组织共享）
--    广告申请-资源明细下拉通过辅助资料接口读取，value=en_name，label=cn_name
-- 说明：m_auxiliary / sys_dict_data 均在 MybatisTenantHandler 租户忽略表中，不受租户隔离
-- ==================================================================

-- 9.1 辅助资料页面左侧分类字典项（sys_auxiliary_type）
INSERT IGNORE INTO `sys_dict_data`
    (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `is_default`, `status`, `remark`, `create_by`, `create_time`)
VALUES
    (1881000004001, 999, '广告类型', 'AdResourceType', 'sys_auxiliary_type', 'N', '0', '广告申请-资源明细-广告类型', 1681833346817495040, NOW());

-- 9.2 基础广告资源类型种子数据（m_auxiliary，status=0 启用，is_build_in=1 系统内置）
-- 注意：m_auxiliary 为系统内置跨租户表，无 tenant_id 列，勿写入
-- applicable_channels='all'：系统内置广告资源类型默认适配全部启用客户来源
-- （若 dev 库 m_auxiliary 缺 applicable_channels 列，请先执行 ad_resource_type_applicable_channels.sql）
INSERT IGNORE INTO `m_auxiliary`
    (`id`, `cn_name`, `en_name`, `auxiliary_type`, `status`, `sort`, `is_build_in`, `applicable_channels`, `delete_flag`, `create_by`, `create_time`)
VALUES
    (1881000004101, '基础服务', 'basic_service', 'AdResourceType', 0, 1, 1, 'all', 0, 1681833346817495040, NOW()),
    (1881000004102, '问鼎',    'wen_ding',      'AdResourceType', 0, 2, 1, 'all', 0, 1681833346817495040, NOW()),
    (1881000004103, '顶展',    'top_show',      'AdResourceType', 0, 3, 1, 'all', 0, 1681833346817495040, NOW()),
    (1881000004104, 'P4P',    'p4p',           'AdResourceType', 0, 4, 1, 'all', 0, 1681833346817495040, NOW()),
    (1881000004105, '橱窗',    'window',        'AdResourceType', 0, 5, 1, 'all', 0, 1681833346817495040, NOW()),
    (1881000004106, '其他',    'other',         'AdResourceType', 0, 6, 1, 'all', 0, 1681833346817495040, NOW());


-- ==================================================================
-- 第十部分：执行后校验
-- ==================================================================
-- 9.1 表是否存在（应为 6）
-- SELECT TABLE_NAME FROM information_schema.TABLES
-- WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME LIKE 'marketing_ad_%' ORDER BY TABLE_NAME;

-- 9.2 marketing_ad_consumption 唯一索引是否存在（应为 4，含 PRIMARY）
-- SHOW INDEX FROM marketing_ad_consumption;

-- 9.3 菜单定义行数（应 >= 17）
-- SELECT COUNT(*) FROM sys_menu WHERE menu_id >= 1881000000000 AND menu_id < 1882000000000;

-- 9.4 编码规则预置模板（应为 >0）
-- SELECT bill_id, bill_name, code_preview FROM m_code_rule_bill WHERE sys_bill_id = 1881000000021;

-- 9.5 列配置字段数（应分别为 13 / 19 / 15）
-- SELECT s.menu_id, COUNT(*) FROM sys_rule_field_scheme s
-- JOIN sys_rule_field f ON f.scheme_id = s.id AND f.is_enable_config = 1
-- WHERE s.menu_id IN (2084839754758444112, 2084839754758444113, 2084839754758444114)
-- GROUP BY s.menu_id;

-- ==================================================================
-- END
-- ==================================================================
