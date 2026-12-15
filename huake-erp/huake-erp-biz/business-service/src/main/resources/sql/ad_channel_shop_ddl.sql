-- 广告渠道店铺配置表（PRD 4.1.3：投放渠道与店铺/账号的绑定，供申请单按渠道级联选择店铺）
CREATE TABLE IF NOT EXISTS `marketing_ad_channel_shop` (
  `shop_id`       BIGINT       NOT NULL                COMMENT '配置ID',
  `channel_id`    BIGINT       DEFAULT NULL            COMMENT '投放渠道ID（关联 marketing_ad_channel.channel_id）',
  `channel_code`  VARCHAR(64)  DEFAULT NULL            COMMENT '投放渠道编码（冗余）',
  `channel_name`  VARCHAR(128) DEFAULT NULL            COMMENT '投放渠道名称（冗余）',
  `source_way`    VARCHAR(64)  DEFAULT NULL            COMMENT '来源方式（取自客户来源辅助资料）',
  `shop_name`     VARCHAR(255) DEFAULT NULL            COMMENT '店铺/账号名称',
  `shop_account`  VARCHAR(128) DEFAULT NULL            COMMENT '店铺/账号标识（如 gaimcos-official）',
  `brand_product` VARCHAR(64)  DEFAULT NULL            COMMENT '品牌或产品（GAMICOS/GALOCE/GAIMC）',
  `sort_order`    INT          DEFAULT 0               COMMENT '排序号',
  `status`        TINYINT      DEFAULT 1               COMMENT '启用状态：0-停用，1-启用',
  `remark`        VARCHAR(500) DEFAULT NULL            COMMENT '备注',
  `tenant_id`     BIGINT       DEFAULT NULL            COMMENT '租户号',
  `org_id`        BIGINT       DEFAULT NULL            COMMENT '组织ID',
  `create_by`     BIGINT       DEFAULT NULL            COMMENT '创建人',
  `create_name`   VARCHAR(64)  DEFAULT NULL            COMMENT '创建人姓名',
  `create_time`   DATETIME     DEFAULT NULL            COMMENT '创建时间',
  `update_by`     BIGINT       DEFAULT NULL            COMMENT '更新人',
  `update_name`   VARCHAR(64)  DEFAULT NULL            COMMENT '更新人姓名',
  `update_time`   DATETIME     DEFAULT NULL            COMMENT '更新时间',
  `delete_flag`   INT          DEFAULT 0               COMMENT '逻辑删除标志',
  PRIMARY KEY (`shop_id`),
  KEY `idx_ad_channel_shop_tenant_org` (`tenant_id`, `org_id`),
  KEY `idx_ad_channel_shop_channel` (`channel_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='广告渠道店铺配置表';

-- 已部署环境增量字段：来源方式（取自客户来源辅助资料）
ALTER TABLE `marketing_ad_channel_shop`
  ADD COLUMN IF NOT EXISTS `source_way` VARCHAR(64) DEFAULT NULL COMMENT '来源方式（取自客户来源辅助资料）' AFTER `channel_name`;
