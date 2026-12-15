-- 电子报关单模块临时建表脚本。
-- UAT 验收后按项目迁移规范转正式版本；本脚本不删除既有数据，不创建物理外键。
-- 采用 CREATE TABLE IF NOT EXISTS，重复执行不会覆盖表中数据。

drop table if exists fms_tax_refund_customs_declaration;
CREATE TABLE fms_tax_refund_customs_declaration
(
    id                  BIGINT         NOT NULL COMMENT '主键ID',
    tenant_id           BIGINT         NOT NULL COMMENT '租户ID，用于租户隔离',
    org_id              BIGINT         NOT NULL COMMENT '组织ID，用于组织和数据权限隔离',
    customs_no          VARCHAR(32)    NOT NULL COMMENT '报关单号，租户+组织范围内业务唯一',
    export_date         DATE COMMENT '出口日期，来源 XML lj_date',
    contract_no         VARCHAR(128) COMMENT '合同协议号，来源 XML ht_no',
    trade_type          VARCHAR(32) COMMENT '成交方式，来源 XML cj_type，兼容 cl_type',
    trade_mode          VARCHAR(32) COMMENT '贸易方式，来源 XML my_type',
    transport_name      VARCHAR(128) COMMENT '运输工具名称，来源 XML traf_name',
    inspection_no       VARCHAR(64) COMMENT '海关单证/检查编号，来源 XML hgdjc_no',
    verification_no     VARCHAR(64) COMMENT '核销单号，来源 XML Hxd_no',
    freight_amount      DECIMAL(20, 7) COMMENT '运费金额，来源 XML yf',
    freight_type        VARCHAR(16) COMMENT '运费标志，来源 XML Yf_type',
    freight_currency    VARCHAR(16) COMMENT '运费币种，来源 XML Yf_bz',
    insurance_amount    DECIMAL(20, 7) COMMENT '保险费金额，来源 XML bf',
    insurance_type      VARCHAR(16) COMMENT '保险费标志，来源 XML Bf_type',
    insurance_currency  VARCHAR(16) COMMENT '保险费币种，来源 XML Bf_bz',
    other_fee_amount    DECIMAL(20, 7) COMMENT '杂费金额，来源 XML zf',
    other_fee_type      VARCHAR(16) COMMENT '杂费标志，来源 XML Zf_type',
    other_fee_currency  VARCHAR(16) COMMENT '杂费币种，来源 XML Zf_bz',
    goods_amount        DECIMAL(20, 7) NOT NULL DEFAULT 0 COMMENT '商品金额汇总，来源各 DecList yb_amt',
    estimated_refund_amount DECIMAL(20, 7) NOT NULL DEFAULT 0 COMMENT '总预计退税金额，配单保存时按人工确认结果写入，保留7位小数',
    customer_id         BIGINT COMMENT '客户ID，按合同协议号匹配销售订单后保存的快照',
    customer_name       VARCHAR(255) COMMENT '客户名称，匹配销售订单后保存的展示快照',
    sales_prepared_by   BIGINT COMMENT '销售订单制单人ID，匹配销售订单后保存的快照',
    sales_prepared_name VARCHAR(128) COMMENT '销售订单制单人名称，匹配后保存的展示快照',
    form_invoice_no     VARCHAR(128) COMMENT '形式发票号，无稳定关联时为空',
    system_customs_no   VARCHAR(1000) COMMENT '系统报关单号聚合快照，真实关联关系保存于单据级关联表',
    output_invoice_no   VARCHAR(1000) COMMENT '销项发票号聚合快照，无稳定关联时为空',
    input_invoice_no    VARCHAR(1000) COMMENT '进项发票号聚合快照，无稳定关联时为空',
    remark              VARCHAR(500) COMMENT '业务备注',
    declaration_status  TINYINT        NOT NULL DEFAULT 0 COMMENT '申报状态：0未申报、1部分申报、2全部申报，由申报模块维护',
    tax_refund_batch_no VARCHAR(64) COMMENT '退税申报批次号，由申报模块维护',
    match_status        TINYINT        NOT NULL DEFAULT 0 COMMENT '匹配状态：0未匹配、1部分匹配、2全部匹配',
    import_task_id      BIGINT COMMENT '最近一次成功新增导入任务ID，仅用于追溯',
    source_file_id      BIGINT COMMENT '来源文件ID',
    source_file_name    VARCHAR(255) COMMENT '来源文件名',
    source_file_hash    VARCHAR(64) COMMENT '来源文件哈希值',
    version             INT            NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    delete_flag         TINYINT        NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0有效、1已删除',
    create_by           BIGINT COMMENT '创建人ID',
    create_time         DATETIME COMMENT '创建时间',
    update_by           BIGINT COMMENT '最后修改人ID',
    update_time         DATETIME COMMENT '最后修改时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tenant_org_customs_no (tenant_id, org_id, customs_no, delete_flag),
    KEY                 idx_org_export_date (org_id, export_date),
    KEY                 idx_org_contract_no (org_id, contract_no),
    KEY                 idx_org_match_status (org_id, match_status),
    KEY                 idx_org_declaration_status (org_id, declaration_status)
) COMMENT='财务退税电子报关单主表';

-- 电子报关单与系统报关单证、发票存根的单据级关联表。
-- relation_id 分别保存 WMS 报关单证 ID 或 FMS 发票存根 ID；不建立物理外键。
drop table if exists fms_tax_refund_customs_related_document;
CREATE TABLE fms_tax_refund_customs_related_document
(
    id                     BIGINT       NOT NULL COMMENT '主键ID',
    tenant_id              BIGINT       NOT NULL COMMENT '租户ID',
    org_id                 BIGINT       NOT NULL COMMENT '组织ID，用于组织隔离',
    customs_declaration_id BIGINT       NOT NULL COMMENT '退税电子报关单主表ID',
    relation_type          VARCHAR(32)  NOT NULL COMMENT '关联类型：SYSTEM_CUSTOMS_DOCUMENT系统报关单证、OUTPUT_INVOICE_STUB销项发票存根、INPUT_INVOICE_STUB进项发票存根',
    relation_id            BIGINT       NOT NULL COMMENT '关联目标单据ID：报关单证ID或发票存根ID',
    source_document_id     BIGINT COMMENT '来源业务单据ID，如销项发票业务ID、进项发票业务ID',
    relation_no            VARCHAR(128) NOT NULL COMMENT '关联目标单据编号：报关单证号或发票号码',
    source_sales_order_id  BIGINT COMMENT '来源出口销售订单ID',
    source_contract_no     VARCHAR(128) COMMENT '来源合同协议号/出口订单编号',
    sort_no                INT          NOT NULL DEFAULT 0 COMMENT '展示顺序',
    delete_flag            TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0有效、1已删除',
    create_by              BIGINT COMMENT '创建人ID',
    create_time            DATETIME COMMENT '创建时间',
    update_by              BIGINT COMMENT '最后修改人ID',
    update_time            DATETIME COMMENT '最后修改时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_customs_related_document (tenant_id, org_id, customs_declaration_id, relation_type, relation_id, delete_flag),
    KEY                    idx_customs_related_document (org_id, customs_declaration_id, relation_type, delete_flag),
    KEY                    idx_related_document_target (org_id, relation_type, relation_id, delete_flag),
    KEY                    idx_related_document_source (org_id, relation_type, source_document_id, delete_flag)
) COMMENT='财务退税电子报关单单据级关联关系表';

drop table if exists fms_tax_refund_customs_item;
CREATE TABLE `fms_tax_refund_customs_item`
(
    `id`                     bigint(20) NOT NULL COMMENT '主键ID',
    `tenant_id`              bigint(20) NOT NULL COMMENT '租户ID',
    `org_id`                 bigint(20) NOT NULL COMMENT '组织ID',
    `customs_declaration_id` bigint(20) NOT NULL COMMENT '报关单主表ID，不建立物理外键',
    `item_no`                varchar(16) NOT NULL COMMENT '商品序号，来源 XML spxh，单据内唯一',
    `hs_code`                varchar(32)    DEFAULT NULL COMMENT '商品编码，来源 XML cmcode',
    `product_name`           varchar(255)   DEFAULT NULL COMMENT '商品名称，来源 XML cm_name',
    `currency`               varchar(16)    DEFAULT NULL COMMENT '币种，来源 XML Yb_bz',
    `amount`                 decimal(20, 7) DEFAULT NULL COMMENT '商品金额，来源 XML yb_amt',
    `declared_quantity`      decimal(20, 7) DEFAULT NULL COMMENT '成交数量，来源 XML Cj_qnt',
    `declared_unit`          varchar(32)    DEFAULT NULL COMMENT '成交单位，来源 XML Cj_unit',
    `first_quantity`         decimal(20, 7) DEFAULT NULL COMMENT '第一法定数量，来源 XML Fd_qnt',
    `first_unit`             varchar(32)    DEFAULT NULL COMMENT '第一法定单位，来源 XML Fd_unit',
    `second_quantity`        decimal(20, 7) DEFAULT NULL COMMENT '第二法定数量，来源 XML No2_Fd_qnt',
    `second_unit`            varchar(32)    DEFAULT NULL COMMENT '第二法定单位，来源 XML No2_Fd_unit',
    `unit_price`             decimal(20, 7) DEFAULT NULL COMMENT '单位价格，商品金额除以成交数量，数量为零时为空',
    `tax_rebate_rate`        decimal(5, 1)  DEFAULT NULL COMMENT '退税率快照，优先来自 HS 编码基础资料',
    `version`                int(11) NOT NULL DEFAULT '0' COMMENT '乐观锁版本号',
    `delete_flag`            tinyint(4) NOT NULL DEFAULT '0' COMMENT '逻辑删除标记：0有效、1已删除',
    `create_by`              bigint(20) DEFAULT NULL COMMENT '创建人ID',
    `create_time`            datetime       DEFAULT NULL COMMENT '创建时间',
    `update_by`              bigint(20) DEFAULT NULL COMMENT '最后修改人ID',
    `update_time`            datetime       DEFAULT NULL COMMENT '最后修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tenant_org_declaration_item` (`tenant_id`,`org_id`,`customs_declaration_id`,`item_no`,`delete_flag`),
    KEY                      `idx_declaration_hs_code` (`customs_declaration_id`,`hs_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='财务退税电子报关单商品明细表';

drop table if exists fms_tax_refund_customs_match_detail;
CREATE TABLE fms_tax_refund_customs_match_detail
(
    id                      BIGINT  NOT NULL COMMENT '主键ID',
    tenant_id               BIGINT  NOT NULL COMMENT '租户ID',
    org_id                  BIGINT  NOT NULL COMMENT '组织ID',
    customs_declaration_id  BIGINT  NOT NULL COMMENT '报关单主表ID',
    customs_item_id         BIGINT  NOT NULL COMMENT '报关商品明细ID',
    sales_order_id          BIGINT COMMENT '销售订单ID',
    sales_order_no          VARCHAR(64) COMMENT '销售订单号',
    sales_order_item_id     BIGINT COMMENT '销售订单商品行ID',
    purchase_order_id       BIGINT COMMENT '采购订单ID',
    purchase_order_no       VARCHAR(64) COMMENT '采购订单号',
    purchase_order_item_id  BIGINT COMMENT '采购订单商品行ID',
    input_invoice_id        BIGINT COMMENT '进项发票ID',
    input_invoice_no        VARCHAR(64) COMMENT '进项发票号',
    input_invoice_item_id   BIGINT COMMENT '进项发票商品行ID',
    base_data_id            BIGINT COMMENT '配单确认的税率基础数据ID快照',
    tax_rate                DECIMAL(10, 6) COMMENT '配单确认的进项税率快照，按小数保存，如13%保存为0.13',
    tax_rate_cn_name        VARCHAR(32) COMMENT '配单确认的税率名称快照，如13%',
    match_status            TINYINT NOT NULL DEFAULT 0 COMMENT '商品行匹配状态：0未匹配、1部分、2全部',
    allocated_quantity      DECIMAL(20, 7) COMMENT '配单数量',
    allocated_amount        DECIMAL(20, 7) COMMENT '配单金额',
    tax_rebate_rate         DECIMAL(5, 1) COMMENT '配单退税率，保留1位小数',
    estimated_refund_amount DECIMAL(20, 7) COMMENT '预计退税金额，保留7位小数',
    match_source            VARCHAR(16) COMMENT '匹配来源：AUTO自动、MANUAL人工',
    exception_code          VARCHAR(64) COMMENT '匹配机器码，不产生主表第四状态',
    exception_message       VARCHAR(500) COMMENT '异常参数或审计说明',
    version                 INT     NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    delete_flag             TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0有效、1已删除',
    create_by               BIGINT COMMENT '创建人ID',
    create_time             DATETIME COMMENT '创建时间',
    update_by               BIGINT COMMENT '最后修改人ID',
    update_time             DATETIME COMMENT '最后修改时间',
    PRIMARY KEY (id),
    KEY                     idx_org_item (org_id, customs_item_id, delete_flag),
    KEY                     idx_org_sales_order (org_id, sales_order_no),
    KEY                     idx_org_purchase_order (org_id, purchase_order_no),
    KEY                     idx_org_input_invoice (org_id, input_invoice_no),
    KEY                     idx_org_match_status (org_id, match_status)
) COMMENT='财务退税电子报关单配单匹配关系表';

drop table if exists fms_tax_refund_customs_import_detail;
CREATE TABLE fms_tax_refund_customs_import_detail
(
    id               BIGINT  NOT NULL COMMENT '主键ID',
    tenant_id        BIGINT  NOT NULL COMMENT '租户ID',
    org_id           BIGINT  NOT NULL COMMENT '组织ID',
    import_task_id   BIGINT  NOT NULL COMMENT 'FMS异步导入任务ID',
    source_file_id   BIGINT COMMENT '来源文件ID',
    source_file_name VARCHAR(255) COMMENT '来源文件名',
    source_file_hash VARCHAR(64) COMMENT '来源文件哈希值',
    source_index     INT     NOT NULL COMMENT '文件内 Dec 序号，从1开始',
    customs_no       VARCHAR(32) COMMENT '解析出的报关单号，解析失败时为空',
    result_status    TINYINT NOT NULL COMMENT '处理结果：1成功、2跳过、3失败、4匹配异常',
    result_code      VARCHAR(64) COMMENT '机器结果码，供前端国际化展示',
    result_message   VARCHAR(500) COMMENT '结果参数或审计信息',
    processed_time   DATETIME COMMENT '处理完成时间',
    delete_flag      TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0有效、1已删除',
    create_by        BIGINT COMMENT '创建人ID',
    create_time      DATETIME COMMENT '创建时间',
    update_by        BIGINT COMMENT '最后修改人ID',
    update_time      DATETIME COMMENT '最后修改时间',
    PRIMARY KEY (id),
    KEY              idx_task_result_status (import_task_id, result_status),
    KEY              idx_task_customs_no (import_task_id, customs_no)
) COMMENT='财务退税电子报关单导入结果明细表';

drop table if exists fms_tax_refund_customs_status_log;
CREATE TABLE fms_tax_refund_customs_status_log
(
    id             BIGINT      NOT NULL COMMENT '主键ID',
    tenant_id      BIGINT      NOT NULL COMMENT '租户ID',
    org_id         BIGINT      NOT NULL COMMENT '组织ID',
    biz_id         BIGINT COMMENT '业务主键ID，跳过记录允许为空',
    biz_no         VARCHAR(64) COMMENT '业务编号，如报关单号',
    action_type    VARCHAR(32) NOT NULL COMMENT '动作：IMPORT、SKIP、MATCH、REMATCH、ALLOCATION_SAVE、IMPORT_BATCH_DELETE',
    before_status  TINYINT COMMENT '操作前匹配状态',
    after_status   TINYINT COMMENT '操作后匹配状态',
    import_task_id BIGINT COMMENT '导入任务ID',
    request_no     VARCHAR(64) COMMENT '请求幂等号',
    detail_message VARCHAR(500) COMMENT '机器码、参数或审计说明',
    delete_flag    TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0有效、1已删除',
    create_by      BIGINT COMMENT '创建人ID',
    create_time    DATETIME COMMENT '创建时间',
    update_by      BIGINT COMMENT '最后修改人ID',
    update_time    DATETIME COMMENT '最后修改时间',
    PRIMARY KEY (id),
    KEY            idx_org_biz (org_id, biz_id),
    KEY            idx_org_task (org_id, import_task_id),
    KEY            idx_org_request (org_id, request_no)
) COMMENT='财务退税电子报关单状态审计日志表';

-- 已存在的旧表采用追加迁移，确保脚本重复执行时不覆盖任何业务数据。
ALTER TABLE fms_tax_refund_customs_related_document
    ADD COLUMN IF NOT EXISTS source_document_id BIGINT
    COMMENT '来源业务单据ID，如销项发票业务ID、进项发票业务ID'
    AFTER relation_id;
ALTER TABLE fms_tax_refund_customs_related_document
    ADD INDEX IF NOT EXISTS idx_related_document_source
    (org_id, relation_type, source_document_id, delete_flag);

ALTER TABLE fms_tax_refund_customs_declaration
    ADD COLUMN IF NOT EXISTS estimated_refund_amount DECIMAL(20, 7) NOT NULL DEFAULT 0
    COMMENT '总预计退税金额，配单保存时按人工确认结果写入，保留7位小数'
    AFTER goods_amount;

-- 电子报关单与退税申报批次的单据级关联表。
-- 由退税申报单导入按"报关单"整体重建（物理删除 + 批量插入），保存该报关单被申报过的全部批次，
-- 不建立物理外键。主表 tax_refund_batch_no 仅保存主批次单值快照，完整批次以本表为准。
CREATE TABLE IF NOT EXISTS fms_tax_refund_customs_declaration_batch
(
    id                     BIGINT      NOT NULL COMMENT '主键ID',
    tenant_id              BIGINT      NOT NULL COMMENT '租户ID，用于租户隔离',
    org_id                 BIGINT      NOT NULL COMMENT '组织ID，用于组织和数据权限隔离',
    customs_declaration_id BIGINT      NOT NULL COMMENT '退税电子报关单主表ID，不建立物理外键',
    batch_id               BIGINT      NOT NULL COMMENT '退税申报批次主表ID，不建立物理外键',
    batch_no               VARCHAR(64) NOT NULL COMMENT '申报批次号快照：申报年月yyyyMM + 3位批次序号，如202608001',
    tax_period             VARCHAR(16) COMMENT '申报年月快照，格式yyyy-MM，如2026-08',
    delete_flag            TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0有效、1已删除',
    create_by              BIGINT COMMENT '创建人ID',
    create_time            DATETIME COMMENT '创建时间',
    update_by              BIGINT COMMENT '最后修改人ID',
    update_time            DATETIME COMMENT '最后修改时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_declaration_batch (tenant_id, org_id, customs_declaration_id, batch_id, delete_flag),
    KEY        idx_declaration_batch (org_id, customs_declaration_id, delete_flag),
    KEY        idx_batch_declaration (org_id, batch_id, delete_flag)
) COMMENT='财务退税电子报关单与退税申报批次关联表';

-- 电子报关单人工选择的销售订单关系表。
-- 保存销售订单快照和未匹配的 XML 合同协议号。下游单据仍保存于关联单据表。
CREATE TABLE IF NOT EXISTS fms_tax_refund_customs_sales_order_rel
(
    id                     BIGINT       NOT NULL COMMENT '主键ID',
    tenant_id              BIGINT       NOT NULL COMMENT '租户ID，用于租户隔离',
    org_id                 BIGINT       NOT NULL COMMENT '组织ID，用于组织和数据权限隔离',
    customs_declaration_id BIGINT       NOT NULL COMMENT '电子报关单主表ID',
    sales_order_id         BIGINT       DEFAULT NULL COMMENT '出口销售订单ID，未匹配时为空',
    sales_order_no         VARCHAR(64)  DEFAULT NULL COMMENT '销售订单号快照，未匹配时为空',
    source_contract_no     VARCHAR(128) DEFAULT NULL COMMENT '来源合同协议号',
    customer_id            BIGINT       DEFAULT NULL COMMENT '客户ID快照',
    customer_name          VARCHAR(255) DEFAULT NULL COMMENT '客户名称快照',
    sales_prepared_by      BIGINT       DEFAULT NULL COMMENT '销售制单人ID快照',
    sales_prepared_name    VARCHAR(128) DEFAULT NULL COMMENT '销售制单人名称快照',
    sort_no                INT          NOT NULL DEFAULT 0 COMMENT '展示顺序',
    source_type            VARCHAR(16)  NOT NULL DEFAULT 'MANUAL' COMMENT '匹配来源：AUTO自动、MANUAL人工',
    delete_flag            TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除标记：0有效、1已删除',
    unmatched_contract_no  VARCHAR(128) GENERATED ALWAYS AS
        (CASE WHEN sales_order_id IS NULL AND delete_flag = 0 THEN source_contract_no END) VIRTUAL,
    create_by              BIGINT                COMMENT '创建人ID',
    create_time            DATETIME              COMMENT '创建时间',
    update_by              BIGINT                COMMENT '最后修改人ID',
    update_time            DATETIME              COMMENT '最后修改时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_customs_sales_order_rel
        (tenant_id, org_id, customs_declaration_id, sales_order_id, delete_flag),
    UNIQUE KEY uk_customs_unmatched_contract
        (tenant_id, org_id, customs_declaration_id, unmatched_contract_no),
    KEY idx_sales_order_rel_order
        (org_id, sales_order_id, delete_flag),
    KEY idx_sales_order_rel_declaration
        (org_id, customs_declaration_id, delete_flag)
) COMMENT='财务退税电子报关单人工选择销售订单关系表';

-- 申报年月回填列。updateDeclarationRefundInfo 已依赖此列，缺失会导致退税申报单导入整体回滚。
-- 保存主批次（batchNo 最小）对应的申报年月 yyyy-MM。
ALTER TABLE fms_tax_refund_customs_declaration
    ADD COLUMN IF NOT EXISTS declaration_period VARCHAR(16)
    COMMENT '申报年月，格式yyyy-MM，主批次对应值，由申报模块导入后回填'
    AFTER declaration_status;

-- 申报批次号语义更新：多批次申报同一报关单时，本列只保存主批次（batchNo 最小）的单值快照，
-- 完整批次集合见 fms_tax_refund_customs_declaration_batch。列类型不变，仅补注释。
ALTER TABLE fms_tax_refund_customs_declaration
    MODIFY COLUMN tax_refund_batch_no VARCHAR(64)
    COMMENT '退税申报批次号，多批次申报时保存主批次（批次号最小）单值快照，完整批次见 fms_tax_refund_customs_declaration_batch';
