-- =====================================================================================
-- 数据泄露风控（浏览量监控与梯次拦截） 建表脚本
-- PRD：【评审稿】PRD-数据泄露风控（浏览量监控与梯次拦截）-v2.1
-- 共 9 张表：受控模块 / 全局梯次头 / 全局梯次明细 / 覆盖限额 / 例外白名单
--            浏览计数(降级) / 风控事件 / 解锁记录 / 审计日志
-- 约定：utf8mb4 + InnoDB，公共字段 tenant_id、org_id、delete_flag、create_by/time、update_by/time
-- =====================================================================================

-- -------------------------------------------------------------------------------------
-- 1. 受控模块表
-- -------------------------------------------------------------------------------------
DROP TABLE IF EXISTS `risk_module`;
CREATE TABLE `risk_module`
(
    `module_id`     bigint(20)   NOT NULL COMMENT '受控模块ID',
    `menu_id`       bigint(20)   NOT NULL COMMENT '关联菜单ID(sys_menu.menu_id)',
    `module_name`   varchar(100) NOT NULL COMMENT '模块名称，默认取菜单名',
    `default_limit` int(11)      NOT NULL DEFAULT 0 COMMENT '默认日限额，0=不监控(短路放行)',
    `enabled`       tinyint(1)   NOT NULL DEFAULT 0 COMMENT '启用状态 0-停用 1-启用',
    `force_monitor` tinyint(1)   NOT NULL DEFAULT 0 COMMENT '强制监控(预留扩展，本期恒0)',
    `detail_paths`  varchar(2000)         DEFAULT NULL COMMENT '纳入计数的详情路径，逗号分隔(自动识别+人工复核结果)',
    `remarks`       varchar(255)          DEFAULT NULL COMMENT '备注',
    `org_id`        bigint(20)            DEFAULT NULL COMMENT '组织ID',
    `tenant_id`     bigint(20)            DEFAULT NULL COMMENT '租户ID',
    `delete_flag`   tinyint(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-正常 1-删除',
    `create_by`     bigint(20)            DEFAULT NULL COMMENT '创建人',
    `create_time`   datetime(0)           DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`     bigint(20)            DEFAULT NULL COMMENT '更新人',
    `update_time`   datetime(0)           DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`module_id`) USING BTREE,
    UNIQUE INDEX `uk_tenant_org_menu` (`tenant_id`, `org_id`, `menu_id`, `delete_flag`) USING BTREE COMMENT '同组织下菜单不可重复关联',
    INDEX `idx_enabled` (`tenant_id`, `org_id`, `enabled`) USING BTREE COMMENT '启用状态索引'
) ENGINE = InnoDB
  CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '风控-受控模块表' ROW_FORMAT = Dynamic;

-- -------------------------------------------------------------------------------------
-- 2. 全局统一梯次基线（租户+组织内单例）
-- -------------------------------------------------------------------------------------
DROP TABLE IF EXISTS `risk_global_tier`;
CREATE TABLE `risk_global_tier`
(
    `tier_id`            bigint(20) NOT NULL COMMENT '全局梯次基线ID',
    `base_limit`         int(11)    NOT NULL DEFAULT 100 COMMENT '全局默认基础限额(兜底基准)',
    `notify_channels`    varchar(64)         DEFAULT 'STATION,EMAIL' COMMENT '通知方式 STATION-站内信 EMAIL-邮件，逗号分隔',
    `unlock_policy`      varchar(20)         DEFAULT 'DAWN' COMMENT '自动解锁策略 DAWN-凌晨自动解锁 FORCE-强制N小时',
    `force_unlock_hours` int(11)             DEFAULT 2 COMMENT '强制解锁时长(小时)，unlock_policy=FORCE 时生效',
    `enabled`            tinyint(1) NOT NULL DEFAULT 1 COMMENT '启用状态 0-停用 1-启用',
    `org_id`             bigint(20)          DEFAULT NULL COMMENT '组织ID',
    `tenant_id`          bigint(20)          DEFAULT NULL COMMENT '租户ID',
    `delete_flag`        tinyint(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-正常 1-删除',
    `create_by`          bigint(20)          DEFAULT NULL COMMENT '创建人',
    `create_time`        datetime(0)         DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`          bigint(20)          DEFAULT NULL COMMENT '更新人',
    `update_time`        datetime(0)         DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`tier_id`) USING BTREE,
    UNIQUE INDEX `uk_tenant_org` (`tenant_id`, `org_id`, `delete_flag`) USING BTREE COMMENT '租户+组织内单例'
) ENGINE = InnoDB
  CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '风控-全局统一梯次基线表' ROW_FORMAT = Dynamic;

-- -------------------------------------------------------------------------------------
-- 3. 全局梯次明细行
-- -------------------------------------------------------------------------------------
DROP TABLE IF EXISTS `risk_global_tier_item`;
CREATE TABLE `risk_global_tier_item`
(
    `item_id`       bigint(20)  NOT NULL COMMENT '梯次明细ID',
    `tier_id`       bigint(20)  NOT NULL COMMENT '所属梯次基线ID',
    `tier_name`     varchar(50) NOT NULL COMMENT '梯次名称，如 预警/拦截/严拦',
    `trigger_type`  varchar(20) NOT NULL DEFAULT 'PERCENT' COMMENT '触发类型 PERCENT-百分比 ABSOLUTE-绝对值',
    `trigger_value` int(11)     NOT NULL COMMENT '触发值：百分比 1-999；绝对值为整数',
    `handle_type`   varchar(20) NOT NULL DEFAULT 'NOTIFY_ONLY' COMMENT '处理方式 NOTIFY_ONLY-仅通知 NOTIFY_BLOCK-通知+拦截 BLOCK_ONLY-仅拦截',
    `lock_policy`   varchar(20)          DEFAULT 'FOLLOW_GLOBAL' COMMENT '锁定时长 DAWN-凌晨解锁 FORCE-强制N小时 FOLLOW_GLOBAL-跟随全局',
    `lock_hours`    int(11)              DEFAULT NULL COMMENT '锁定小时数，lock_policy=FORCE 时生效',
    `receiver_ids`  varchar(1000)        DEFAULT NULL COMMENT '通知接收人ID，逗号分隔；为空取组织内总经理角色用户',
    `sort_no`       int(11)     NOT NULL DEFAULT 0 COMMENT '排序号',
    `enabled`       tinyint(1)  NOT NULL DEFAULT 1 COMMENT '梯次开关 0-停用 1-启用',
    `org_id`        bigint(20)           DEFAULT NULL COMMENT '组织ID',
    `tenant_id`     bigint(20)           DEFAULT NULL COMMENT '租户ID',
    `delete_flag`   tinyint(1)  NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-正常 1-删除',
    `create_by`     bigint(20)           DEFAULT NULL COMMENT '创建人',
    `create_time`   datetime(0)          DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`     bigint(20)           DEFAULT NULL COMMENT '更新人',
    `update_time`   datetime(0)          DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`item_id`) USING BTREE,
    INDEX `idx_tier` (`tier_id`, `delete_flag`) USING BTREE COMMENT '梯次头索引'
) ENGINE = InnoDB
  CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '风控-全局梯次明细表' ROW_FORMAT = Dynamic;

-- -------------------------------------------------------------------------------------
-- 4. 覆盖限额（部门/角色/用户 × 模块，仅用于提高额度）
-- -------------------------------------------------------------------------------------
DROP TABLE IF EXISTS `risk_limit_override`;
CREATE TABLE `risk_limit_override`
(
    `override_id`    bigint(20)  NOT NULL COMMENT '覆盖限额ID',
    `scope_type`     varchar(20) NOT NULL COMMENT '覆盖维度 DEPT-部门 ROLE-角色 USER-用户',
    `scope_id`       bigint(20)  NOT NULL COMMENT '维度对象ID(部门/角色/用户ID)',
    `module_id`      bigint(20)  NOT NULL COMMENT '受控模块ID',
    `override_limit` int(11)     NOT NULL COMMENT '覆盖限额(≥1)，参与 max 计算',
    `org_id`         bigint(20)           DEFAULT NULL COMMENT '组织ID',
    `tenant_id`      bigint(20)           DEFAULT NULL COMMENT '租户ID',
    `delete_flag`    tinyint(1)  NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-正常 1-删除',
    `create_by`      bigint(20)           DEFAULT NULL COMMENT '创建人',
    `create_time`    datetime(0)          DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`      bigint(20)           DEFAULT NULL COMMENT '更新人',
    `update_time`    datetime(0)          DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`override_id`) USING BTREE,
    UNIQUE INDEX `uk_scope_module` (`tenant_id`, `org_id`, `scope_type`, `scope_id`, `module_id`, `delete_flag`) USING BTREE COMMENT '同维度对象同模块唯一',
    INDEX `idx_module` (`module_id`, `delete_flag`) USING BTREE COMMENT '模块索引'
) ENGINE = InnoDB
  CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '风控-覆盖限额表' ROW_FORMAT = Dynamic;

-- -------------------------------------------------------------------------------------
-- 5. 例外白名单（用户 × 模块，module_id=0 表示全部模块）
-- -------------------------------------------------------------------------------------
DROP TABLE IF EXISTS `risk_whitelist`;
CREATE TABLE `risk_whitelist`
(
    `whitelist_id` bigint(20) NOT NULL COMMENT '白名单ID',
    `user_id`      bigint(20) NOT NULL COMMENT '豁免用户ID',
    `module_id`    bigint(20) NOT NULL DEFAULT 0 COMMENT '受控模块ID，0=全部模块',
    `status`       tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态 0-暂停 1-启用',
    `remarks`      varchar(255)        DEFAULT NULL COMMENT '备注',
    `org_id`       bigint(20)          DEFAULT NULL COMMENT '组织ID',
    `tenant_id`    bigint(20)          DEFAULT NULL COMMENT '租户ID',
    `delete_flag`  tinyint(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-正常 1-删除',
    `create_by`    bigint(20)          DEFAULT NULL COMMENT '创建人',
    `create_time`  datetime(0)         DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`    bigint(20)          DEFAULT NULL COMMENT '更新人',
    `update_time`  datetime(0)         DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`whitelist_id`) USING BTREE,
    UNIQUE INDEX `uk_user_module` (`tenant_id`, `org_id`, `user_id`, `module_id`, `delete_flag`) USING BTREE COMMENT '用户+模块唯一',
    INDEX `idx_user` (`user_id`, `status`, `delete_flag`) USING BTREE COMMENT '用户索引'
) ENGINE = InnoDB
  CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '风控-例外白名单表' ROW_FORMAT = Dynamic;

-- -------------------------------------------------------------------------------------
-- 5.1 例外白名单（角色维度，module_id=0 表示全部模块；角色成员变动自动生效）
-- -------------------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `risk_whitelist_role`
(
    `whitelist_id` bigint(20) NOT NULL COMMENT '白名单ID',
    `role_id`      bigint(20) NOT NULL COMMENT '豁免角色ID(sys_role.role_id)',
    `module_id`    bigint(20) NOT NULL DEFAULT 0 COMMENT '受控模块ID，0=全部模块',
    `status`       tinyint(1) NOT NULL DEFAULT 1 COMMENT '状态 0-暂停 1-启用',
    `remarks`      varchar(255)        DEFAULT NULL COMMENT '备注',
    `org_id`       bigint(20)          DEFAULT NULL COMMENT '组织ID',
    `tenant_id`    bigint(20)          DEFAULT NULL COMMENT '租户ID',
    `delete_flag`  tinyint(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-正常 1-删除',
    `create_by`    bigint(20)          DEFAULT NULL COMMENT '创建人',
    `create_time`  datetime(0)         DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`    bigint(20)          DEFAULT NULL COMMENT '更新人',
    `update_time`  datetime(0)         DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`whitelist_id`) USING BTREE,
    UNIQUE INDEX `uk_role_module` (`tenant_id`, `org_id`, `role_id`, `module_id`, `delete_flag`) USING BTREE COMMENT '角色+模块唯一',
    INDEX `idx_role` (`role_id`, `status`, `delete_flag`) USING BTREE COMMENT '角色索引'
) ENGINE = InnoDB
  CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '风控-例外白名单表(角色维度)' ROW_FORMAT = Dynamic;

-- -------------------------------------------------------------------------------------
-- 6. 浏览计数（Redis 降级存储 + 使用量落库）
-- -------------------------------------------------------------------------------------
DROP TABLE IF EXISTS `risk_browse_stat`;
CREATE TABLE `risk_browse_stat`
(
    `stat_id`      bigint(20) NOT NULL COMMENT '计数记录ID',
    `user_id`      bigint(20) NOT NULL COMMENT '用户ID',
    `module_id`    bigint(20) NOT NULL COMMENT '受控模块ID',
    `stat_date`    date       NOT NULL COMMENT '统计日期',
    `browse_count` int(11)    NOT NULL DEFAULT 0 COMMENT '当日浏览次数',
    `locked_until` datetime(0)         DEFAULT NULL COMMENT '降级模式下的拦截到期时间',
    `org_id`       bigint(20)          DEFAULT NULL COMMENT '组织ID',
    `tenant_id`    bigint(20)          DEFAULT NULL COMMENT '租户ID',
    `delete_flag`  tinyint(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-正常 1-删除',
    `create_by`    bigint(20)          DEFAULT NULL COMMENT '创建人',
    `create_time`  datetime(0)         DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`    bigint(20)          DEFAULT NULL COMMENT '更新人',
    `update_time`  datetime(0)         DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`stat_id`) USING BTREE,
    UNIQUE INDEX `uk_user_module_date` (`tenant_id`, `org_id`, `user_id`, `module_id`, `stat_date`, `delete_flag`) USING BTREE COMMENT '用户+模块+日期唯一',
    INDEX `idx_date` (`stat_date`, `module_id`) USING BTREE COMMENT '日期模块索引'
) ENGINE = InnoDB
  CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '风控-浏览计数表' ROW_FORMAT = Dynamic;

-- -------------------------------------------------------------------------------------
-- 7. 风控事件
-- -------------------------------------------------------------------------------------
DROP TABLE IF EXISTS `risk_event`;
CREATE TABLE `risk_event`
(
    `event_id`         bigint(20)  NOT NULL COMMENT '事件ID',
    `user_id`          bigint(20)  NOT NULL COMMENT '触发用户ID',
    `user_name`        varchar(64)          DEFAULT NULL COMMENT '触发用户姓名(快照)',
    `user_no`          varchar(64)          DEFAULT NULL COMMENT '触发账号(快照)',
    `dept_id`          bigint(20)           DEFAULT NULL COMMENT '部门ID',
    `dept_name`        varchar(100)         DEFAULT NULL COMMENT '部门名称(快照)',
    `module_id`        bigint(20)  NOT NULL COMMENT '受控模块ID',
    `module_name`      varchar(100)         DEFAULT NULL COMMENT '模块名称(快照)',
    `tier_item_id`     bigint(20)           DEFAULT NULL COMMENT '命中梯次明细ID',
    `tier_name`        varchar(50)          DEFAULT NULL COMMENT '命中梯次名称(快照)',
    `trigger_type`     varchar(20)          DEFAULT NULL COMMENT '触发类型 PERCENT/ABSOLUTE(快照)',
    `trigger_value`    int(11)              DEFAULT NULL COMMENT '触发值(快照)',
    `effective_limit`  int(11)              DEFAULT NULL COMMENT '生效限额(快照)',
    `actual_threshold` int(11)              DEFAULT NULL COMMENT '实际阈值(快照)',
    `hit_count`        int(11)              DEFAULT NULL COMMENT '命中时浏览次数',
    `handle_type`      varchar(20)          DEFAULT NULL COMMENT '处理方式 NOTIFY_ONLY/NOTIFY_BLOCK/BLOCK_ONLY',
    `status`           varchar(20) NOT NULL DEFAULT 'BLOCKED' COMMENT '状态 BLOCKED-拦截中 UNLOCKED-已解锁 AUTO_UNLOCKED-已自动解锁 NOTIFY_ONLY-仅通知',
    `lock_until`       datetime(0)          DEFAULT NULL COMMENT '锁定到期时间',
    `notify_status`    varchar(20)          DEFAULT 'NONE' COMMENT '通知状态 NONE-无需通知 SUCCESS-成功 FAILED-失败',
    `notify_channels`  varchar(64)          DEFAULT NULL COMMENT '通知渠道',
    `notify_receivers` varchar(1000)        DEFAULT NULL COMMENT '通知接收人ID，逗号分隔',
    `notify_time`      datetime(0)          DEFAULT NULL COMMENT '通知时间',
    `aggregated_flag`  tinyint(1)  NOT NULL DEFAULT 0 COMMENT '是否被聚合通知 0-否 1-是',
    `degrade_flag`     tinyint(1)  NOT NULL DEFAULT 0 COMMENT '是否 Redis 降级链路产生 0-否 1-是',
    `trigger_time`     datetime(0) NOT NULL COMMENT '触发时间',
    `org_id`           bigint(20)           DEFAULT NULL COMMENT '组织ID',
    `tenant_id`        bigint(20)           DEFAULT NULL COMMENT '租户ID',
    `delete_flag`      tinyint(1)  NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-正常 1-删除',
    `create_by`        bigint(20)           DEFAULT NULL COMMENT '创建人',
    `create_time`      datetime(0)          DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`        bigint(20)           DEFAULT NULL COMMENT '更新人',
    `update_time`      datetime(0)          DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`event_id`) USING BTREE,
    INDEX `idx_user_module` (`tenant_id`, `org_id`, `user_id`, `module_id`, `status`) USING BTREE COMMENT '用户模块状态索引',
    INDEX `idx_trigger_time` (`tenant_id`, `org_id`, `trigger_time`) USING BTREE COMMENT '触发时间索引',
    INDEX `idx_status` (`status`, `delete_flag`) USING BTREE COMMENT '状态索引'
) ENGINE = InnoDB
  CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '风控-风控事件表' ROW_FORMAT = Dynamic;

-- -------------------------------------------------------------------------------------
-- 8. 解锁记录
-- -------------------------------------------------------------------------------------
DROP TABLE IF EXISTS `risk_unlock_log`;
CREATE TABLE `risk_unlock_log`
(
    `unlock_id`       bigint(20)  NOT NULL COMMENT '解锁记录ID',
    `event_id`        bigint(20)           DEFAULT NULL COMMENT '关联事件ID',
    `user_id`         bigint(20)  NOT NULL COMMENT '被解锁用户ID',
    `module_id`       bigint(20)  NOT NULL COMMENT '被解锁模块ID',
    `unlock_type`     varchar(20) NOT NULL DEFAULT 'MANUAL' COMMENT '解锁类型 MANUAL-临时解锁 AUTO-自动解锁',
    `unlock_duration` varchar(20)          DEFAULT NULL COMMENT '解锁时长 ONE_HOUR/FOUR_HOUR/TODAY',
    `unlock_until`    datetime(0)          DEFAULT NULL COMMENT '解锁有效期至',
    `reason`          varchar(200)         DEFAULT NULL COMMENT '解锁原因(手动解锁必填 10-200 字)',
    `operator_id`     bigint(20)           DEFAULT NULL COMMENT '操作人ID',
    `operator_name`   varchar(64)          DEFAULT NULL COMMENT '操作人姓名',
    `org_id`          bigint(20)           DEFAULT NULL COMMENT '组织ID',
    `tenant_id`       bigint(20)           DEFAULT NULL COMMENT '租户ID',
    `delete_flag`     tinyint(1)  NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-正常 1-删除',
    `create_by`       bigint(20)           DEFAULT NULL COMMENT '创建人',
    `create_time`     datetime(0)          DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`       bigint(20)           DEFAULT NULL COMMENT '更新人',
    `update_time`     datetime(0)          DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`unlock_id`) USING BTREE,
    INDEX `idx_event` (`event_id`) USING BTREE COMMENT '事件索引',
    INDEX `idx_user_module` (`user_id`, `module_id`) USING BTREE COMMENT '用户模块索引'
) ENGINE = InnoDB
  CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '风控-解锁记录表' ROW_FORMAT = Dynamic;

-- -------------------------------------------------------------------------------------
-- 9. 审计日志（保留 180 天，由 XXL-JOB 清理归档）
-- -------------------------------------------------------------------------------------
DROP TABLE IF EXISTS `risk_audit_log`;
CREATE TABLE `risk_audit_log`
(
    `log_id`        bigint(20)  NOT NULL COMMENT '审计日志ID',
    `operator_id`   bigint(20)           DEFAULT NULL COMMENT '操作人ID',
    `operator_name` varchar(64)          DEFAULT NULL COMMENT '操作人姓名',
    `action_type`   varchar(20) NOT NULL COMMENT '动作 CREATE/UPDATE/DELETE/UNLOCK/WHITELIST',
    `target_type`   varchar(20) NOT NULL COMMENT '对象 MODULE/TIER/OVERRIDE/WHITELIST/EVENT',
    `target_id`     bigint(20)           DEFAULT NULL COMMENT '对象ID',
    `before_json`   text                 DEFAULT NULL COMMENT '变更前快照',
    `after_json`    text                 DEFAULT NULL COMMENT '变更后快照',
    `ip`            varchar(64)          DEFAULT NULL COMMENT '操作IP',
    `org_id`        bigint(20)           DEFAULT NULL COMMENT '组织ID',
    `tenant_id`     bigint(20)           DEFAULT NULL COMMENT '租户ID',
    `delete_flag`   tinyint(1)  NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-正常 1-删除',
    `create_by`     bigint(20)           DEFAULT NULL COMMENT '创建人',
    `create_time`   datetime(0)          DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`     bigint(20)           DEFAULT NULL COMMENT '更新人',
    `update_time`   datetime(0)          DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`log_id`) USING BTREE,
    INDEX `idx_target` (`tenant_id`, `org_id`, `target_type`, `target_id`) USING BTREE COMMENT '对象索引',
    INDEX `idx_create_time` (`create_time`) USING BTREE COMMENT '创建时间索引(清理用)'
) ENGINE = InnoDB
  CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '风控-审计日志表' ROW_FORMAT = Dynamic;

-- -------------------------------------------------------------------------------------
-- 10. 人机交互验证规则（按受控模块维度，每模块一条规则，命中 N 次触发验证弹窗）
--     一期降级方案：仅配置，不接完整验证逻辑；拦截链返回 challengeRequired，前端按类型弹窗
--     verify 接口通过即清零挑战计数，不阻塞正常业务
-- -------------------------------------------------------------------------------------
DROP TABLE IF EXISTS `risk_captcha_rule`;
CREATE TABLE `risk_captcha_rule`
(
    `rule_id`         bigint(20)  NOT NULL COMMENT '验证规则ID',
    `module_id`       bigint(20)  NOT NULL COMMENT '受控模块ID(risk_module.module_id)，一模块唯一',
    `window_seconds`  int(11)     NOT NULL DEFAULT 60 COMMENT '统计窗口期(秒)',
    `threshold_count` int(11)     NOT NULL DEFAULT 5 COMMENT '窗口期内触发阈值(次)',
    `challenge_type`  varchar(20) NOT NULL DEFAULT 'SLIDER' COMMENT '验证类型 SLIDER-滑块 IMAGE-图片验证码',
    `enabled`         tinyint(1)  NOT NULL DEFAULT 1 COMMENT '启用状态 0-停用 1-启用',
    `remarks`         varchar(255)         DEFAULT NULL COMMENT '备注',
    `org_id`          bigint(20)           DEFAULT NULL COMMENT '组织ID',
    `tenant_id`       bigint(20)           DEFAULT NULL COMMENT '租户ID',
    `delete_flag`     tinyint(1)  NOT NULL DEFAULT 0 COMMENT '逻辑删除 0-正常 1-删除',
    `create_by`       bigint(20)           DEFAULT NULL COMMENT '创建人',
    `create_time`     datetime(0)          DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_by`       bigint(20)           DEFAULT NULL COMMENT '更新人',
    `update_time`     datetime(0)          DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`rule_id`) USING BTREE,
    UNIQUE INDEX `uk_tenant_org_module` (`tenant_id`, `org_id`, `module_id`, `delete_flag`) USING BTREE COMMENT '同组织下模块验证规则唯一',
    INDEX `idx_module_enabled` (`tenant_id`, `org_id`, `module_id`, `enabled`, `delete_flag`) USING BTREE COMMENT '模块启用索引'
) ENGINE = InnoDB
  CHARACTER SET = utf8mb4
  COLLATE = utf8mb4_general_ci COMMENT = '风控-人机交互验证规则表' ROW_FORMAT = Dynamic;
