/*
 字段变更日志表 - 通用设计
 用于记录所有业务对象的字段级别变更历史
 支持国际化和枚举值翻译
*/

SET NAMES utf8mb4;
SET
FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- Table structure for sys_field_change_log
-- ----------------------------
DROP TABLE IF EXISTS `sys_field_change_log`;
CREATE TABLE `sys_field_change_log`
(
    `log_id`           bigint(20) NOT NULL COMMENT '日志主键ID',
    `batch_id`         varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '批次ID（同一次操作的多个字段变更使用相同的批次ID）',
    `trace_id`         varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '链路追踪ID',
    `action_type`      varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'UPDATE' COMMENT '操作类型（UPDATE-修改/CREATE-新增/DELETE-删除/SUBMIT-提交/APPROVE-审核/CANCEL-作废）',
    `action_title`     varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '行为标题（如：修改了单据基本信息、新增了产品）',
    `entity_name`      varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '业务对象（如：SalesInquiry、PurchaseOrder）',
    `entity_id`        bigint(20) NOT NULL COMMENT '业务主键 ID',
    `field_key`        varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '修改的字段名（对应数据库或实体类属性）',
    `field_label`      varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '字段中文名称（如：询价单金额）',
    `field_label_i18n` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '字段国际化key（用于多语言翻译）',
    `field_type`       varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'STRING' COMMENT '字段类型（STRING/NUMBER/DATE/ENUM/BOOLEAN）',
    `old_value`        text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '修改前的值（原始值）',
    `new_value`        text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '修改后的值（原始值）',
    `enum_type`        varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '枚举类型（如：UserStatus、OrderStatus，用于枚举值翻译）',
    `operator_id`      bigint(20) NULL DEFAULT NULL COMMENT '操作人 ID',
    `operator_name`    varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '操作人姓名',
    `remote_addr`      varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '操作IP地址',
    `tenant_id`        bigint(20) NULL DEFAULT NULL COMMENT '租户ID',
    `create_time`      datetime(0) NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间/创建时间'
    PRIMARY KEY (`log_id`) USING BTREE,
    INDEX              `idx_batch_id`(`batch_id`) USING BTREE COMMENT '批次ID索引（用于查询同一次操作的所有变更）',
    INDEX              `idx_entity`(`entity_name`, `entity_id`) USING BTREE COMMENT '业务对象索引',
    INDEX              `idx_field_key`(`field_key`) USING BTREE COMMENT '字段名称索引',
    INDEX              `idx_create_time`(`create_time`) USING BTREE COMMENT '创建时间索引',
    INDEX              `idx_operator`(`operator_id`) USING BTREE COMMENT '操作人索引',
    INDEX              `idx_tenant`(`tenant_id`) USING BTREE COMMENT '租户索引',
    INDEX              `idx_action_type`(`action_type`) USING BTREE COMMENT '操作类型索引'
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '字段变更日志表' ROW_FORMAT = Dynamic;

SET
FOREIGN_KEY_CHECKS = 1;
