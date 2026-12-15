-- ========================================================
-- 广告管理模块数据库表结构
-- 包含：广告申请、渠道字典、广告台账、消费台账、广告素材
-- @author 苗朝府
-- @since 2026-07-24
-- ========================================================

-- --------------------------------------------------------
-- 1. 广告渠道字典表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `marketing_ad_channel` (
    `channel_id`       BIGINT(20)   NOT NULL COMMENT '渠道ID（雪花主键）',
    `channel_code`     VARCHAR(32)  NOT NULL COMMENT '渠道编码（alibaba/baidu/facebook/zhongguotu/youtube）',
    `channel_name`     VARCHAR(64)  NOT NULL COMMENT '渠道名称（阿里巴巴国际站/百度广告/Facebook/中国制图网/YouTube）',
    `icon`             VARCHAR(255) DEFAULT NULL COMMENT '渠道图标标识/URL',
    `platform_type`    VARCHAR(32)  DEFAULT NULL COMMENT '平台类型分类',
    `sort_order`       INT(11)      DEFAULT 0 COMMENT '排序号',
    `subtitle`         VARCHAR(100) DEFAULT NULL COMMENT '副标题（账号标识，如 gaimcos-official）',
    `tag_text`         VARCHAR(100) DEFAULT NULL COMMENT '标签文字（如 阿里巴巴官方 / 飞书互动（代运营））',
    `tag_icon`         VARCHAR(50)  DEFAULT NULL COMMENT '标签图标（emoji 或 icon 名称）',
    `status`           TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '启用状态：0-停用，1-启用',
    `org_id`           BIGINT(20)   NOT NULL COMMENT '组织ID',
    `tenant_id`        BIGINT(20)   NOT NULL COMMENT '租户ID',
    `delete_flag`      TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0-正常，1-删除',
    `create_by`        BIGINT(20)   DEFAULT NULL COMMENT '创建人',
    `create_time`      DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`        BIGINT(20)   DEFAULT NULL COMMENT '更新人',
    `update_time`      DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`channel_id`),
    UNIQUE INDEX `uk_ten_org_code` (`tenant_id` ASC, `org_id` ASC, `channel_code` ASC) USING BTREE COMMENT '租户组织编码唯一索引'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告渠道字典表';

-- 初始化渠道数据
INSERT INTO `marketing_ad_channel` (`channel_id`, `channel_code`, `channel_name`, `icon`, `platform_type`, `sort_order`, `subtitle`, `tag_text`, `tag_icon`, `status`, `org_id`, `tenant_id`, `delete_flag`, `create_time`) VALUES
(1, 'alibaba',    '阿里巴巴国际站', 'A',   'B2B',  1, 'gaimcos-official',     '阿里巴巴官方',   'office-building', 1, 0, 0, 0, NOW()),
(2, 'google',     '谷歌广告',       'G',   'SEM',  2, 'gaimcos.com',         '飞书互动（代运营）', 'promotion',       1, 0, 0, 0, NOW()),
(3, 'facebook',   'Facebook',      'F',   'SNS',  3, 'b-alice Official',    '水瓜移动',          'water',           1, 0, 0, 0, NOW()),
(4, 'zhongguotu', '中国制造网',     'C',   'B2B',  4, 'gaimcos-cn',         '中国制造网官方',   'office-building', 1, 0, 0, 0, NOW()),
(5, 'youtube',    'YouTube',       'Y',   '视频', 5, 'GaIMCOS Official',    'YouTube官方',      'video-camera',    1, 0, 0, 0, NOW());

-- --------------------------------------------------------
-- 2. 广告申请主表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `marketing_ad_apply` (
    `apply_id`          BIGINT(20)    NOT NULL COMMENT '申请ID（雪花主键）',
    `apply_no`          VARCHAR(32)   NOT NULL COMMENT '申请编号（AD-YYYY-NNNN格式）',
    `plan_name`         VARCHAR(200)  NOT NULL COMMENT '计划名称',
    `channel_id`        BIGINT(20)    DEFAULT NULL COMMENT '投放渠道ID（关联marketing_ad_channel，渠道改为客户来源辅助资料后可为空）',
    `channel_name`      VARCHAR(64)   DEFAULT NULL COMMENT '投放渠道名称（取自客户来源辅助资料的来源渠道）',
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
    `currency`          VARCHAR(10)   DEFAULT 'RMB' COMMENT '币种（RMB/USD/EUR等）',
    `exchange_rate`     DECIMAL(10,6) DEFAULT 1.000000 COMMENT '汇率',
    `status`            TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '状态：0-草稿，1-待审批，2-审批通过，3-已驳回，4-执行中，5-已完成',
    `instance_id`       BIGINT(20)    DEFAULT NULL COMMENT '审批流程模型ID（前端流程选择组件回传，部署后回填；关联 pcs_re_model.id）',
    `flow_status`       TINYINT(1)    NOT NULL DEFAULT 4 COMMENT '流程状态：4-未提交，0-审批中，1-审核通过，2-审批驳回（由 ProcessOperation.setStateColumn 自动回写）',
    `reject_reason`     VARCHAR(500)  DEFAULT NULL COMMENT '驳回原因',
    `remark`            TEXT          DEFAULT NULL COMMENT '备注',
    `org_id`            BIGINT(20)    NOT NULL COMMENT '组织ID',
    `tenant_id`         BIGINT(20)    NOT NULL COMMENT '租户ID',
    `delete_flag`       TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0-正常，1-删除',
    `create_by`         BIGINT(20)    DEFAULT NULL COMMENT '创建人',
    `create_time`       DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`         BIGINT(20)    DEFAULT NULL COMMENT '更新人',
    `update_time`       DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`apply_id`),
    UNIQUE INDEX `uk_ten_org_apply_no` (`tenant_id` ASC, `org_id` ASC, `apply_no` ASC) USING BTREE COMMENT '租户组织编号唯一索引',
    INDEX `idx_channel_id` (`channel_id`),
    INDEX `idx_applicant_id` (`applicant_id`),
    INDEX `idx_dept_id` (`dept_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_apply_date` (`apply_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告申请主表';

-- --------------------------------------------------------
-- 3. 广告素材表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `marketing_ad_material` (
    `material_id`       BIGINT(20)   NOT NULL COMMENT '素材ID（雪花主键）',
    `apply_id`          BIGINT(20)   NOT NULL COMMENT '关联广告申请ID',
    `material_type`     VARCHAR(20)  NOT NULL COMMENT '素材类型：image-图片，video-视频，text-文本，link-链接',
    `material_name`     VARCHAR(200) DEFAULT NULL COMMENT '素材名称',
    `material_url`      VARCHAR(500) DEFAULT NULL COMMENT '素材文件URL或链接地址',
    `material_size`     VARCHAR(50)  DEFAULT NULL COMMENT '尺寸规格（如1920x1080）',
    `file_size`         BIGINT(20)   DEFAULT NULL COMMENT '文件大小（字节）',
    `thumbnail_url`     VARCHAR(500) DEFAULT NULL COMMENT '缩略图URL',
    `sort_order`        INT(11)      DEFAULT 0 COMMENT '排序号',
    `status`            TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '状态：0-��用，1-启用',
    `org_id`            BIGINT(20)   NOT NULL COMMENT '组织ID',
    `tenant_id`         BIGINT(20)   NOT NULL COMMENT '租户ID',
    `delete_flag`       TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0-正常，1-删除',
    `create_by`         BIGINT(20)   DEFAULT NULL COMMENT '创建人',
    `create_time`       DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`         BIGINT(20)   DEFAULT NULL COMMENT '更新人',
    `update_time`       DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`material_id`),
    INDEX `idx_apply_id` (`apply_id`),
    INDEX `idx_material_type` (`material_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告素材表';

-- --------------------------------------------------------
-- 4. 广告台账表（执行明细）
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `marketing_ad_ledger` (
    `ledger_id`            BIGINT(20)    NOT NULL COMMENT '台账ID（雪花主键）',
    `apply_id`             BIGINT(20)    NOT NULL COMMENT '关联广告申请ID',
    `channel_id`           BIGINT(20)    NOT NULL COMMENT '渠道ID',
    `channel_category`     VARCHAR(100)  DEFAULT NULL COMMENT '渠道类目',
    `product_keyword`      VARCHAR(255)  DEFAULT NULL COMMENT '商品/产品/关键词',
    `cost_type`            VARCHAR(50)   DEFAULT NULL COMMENT '费用类型（一站通费用/点击费用/展示费用等）',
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
    `status`               TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '执行状态：0-待执行，1-执行中，2-暂停待调整，3-已结束',
    `remark`               VARCHAR(500)  DEFAULT NULL COMMENT '备注',
    `org_id`               BIGINT(20)    NOT NULL COMMENT '组织ID',
    `tenant_id`            BIGINT(20)    NOT NULL COMMENT '租户ID',
    `delete_flag`          TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0-正常，1-删除',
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

-- --------------------------------------------------------
-- 5. 消费台账表（月度数据统计）
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS `marketing_ad_consumption` (
    `consumption_id`       BIGINT(20)    NOT NULL COMMENT '消费记录ID（雪花主键）',
    `apply_id`             BIGINT(20)    DEFAULT NULL COMMENT '关联广告申请ID（消费台账为渠道月度聚合，可为空）',
    `channel_id`           BIGINT(20)    DEFAULT NULL COMMENT '渠道ID（历史兼容，渠道现取自客户来源辅助资料，可能为空）',
    `channel_name`         VARCHAR(100)  NOT NULL COMMENT '渠道名称（现以渠道名称作为主关联字段，取自客户来源辅助资料）',
    `shop_account_id`      VARCHAR(64)   DEFAULT NULL COMMENT '店铺账号ID（同渠道多店铺时区分数据）',
    `stat_year`            INT(4)        NOT NULL COMMENT '统计年份',
    `stat_month`           TINYINT(2)    NOT NULL COMMENT '统计月份（1-12）',
    `impressions`          BIGINT(20)    DEFAULT 0 COMMENT '展现量',
    `clicks`               BIGINT(20)    DEFAULT 0 COMMENT '点击量',
    `inquiry_count`        INT(11)        DEFAULT 0 COMMENT '询盘量',
    `ctr`                  DECIMAL(8,4)   DEFAULT 0.0000 COMMENT '点击率（%）',
    `search_ctr`           DECIMAL(8,4)   DEFAULT 0.0000 COMMENT '展现点击率（%）',
    `new_customer_ctr`     DECIMAL(8,4)   DEFAULT 0.0000 COMMENT '新客点击率（%）',
    `new_customer_count`   INT(11)        DEFAULT 0 COMMENT '新客咨询户数',
    `avg_new_customer_cost` DECIMAL(14,2) DEFAULT 0.00 COMMENT '新客咨询户均成本',
    `cpc`                  DECIMAL(10,4)  DEFAULT 0.0000 COMMENT '平均点击成本(CPC)',
    `consultation_cost`    DECIMAL(14,2)  DEFAULT 0.00 COMMENT '单次咨询成本',
    `cac`                  DECIMAL(14,2)  DEFAULT 0.00 COMMENT '平均获客成本(CAC)',
    `budget_executed`      DECIMAL(14,2)  DEFAULT 0.00 COMMENT '预算执行金额',
    `actual_consumption`   DECIMAL(14,2)  DEFAULT 0.00 COMMENT '实际消耗金额',
    `monthly_budget`       DECIMAL(14,2)  DEFAULT 0.00 COMMENT '本月预算合计',
    `remark`               VARCHAR(500)  DEFAULT NULL COMMENT '备注',
    `org_id`               BIGINT(20)    NOT NULL COMMENT '组织ID',
    `tenant_id`            BIGINT(20)    NOT NULL COMMENT '租户ID',
    `delete_flag`          TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '逻辑删除标志：0-正常，1-删除',
    `create_by`            BIGINT(20)    DEFAULT NULL COMMENT '创建人',
    `create_time`          DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`            BIGINT(20)    DEFAULT NULL COMMENT '更新人',
    `update_time`          DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`consumption_id`),
    UNIQUE INDEX `uk_ten_channel_year_month` (`tenant_id` ASC, `channel_name` ASC, `shop_account_id` ASC, `stat_year` ASC, `stat_month` ASC) USING BTREE COMMENT '租户渠道(名称)+店铺+年月唯一索引',
    INDEX `idx_channel_id` (`channel_id`),
    INDEX `idx_channel_name` (`channel_name`),
    INDEX `idx_stat_period` (`stat_year`, `stat_month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告消费台账月度统计表';
