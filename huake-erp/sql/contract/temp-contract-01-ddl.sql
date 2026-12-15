-- 主服务 Flyway 候选脚本；合并 UAT 后正式编号。先备份、停写，按 01/02/03 顺序执行。
-- DDL 在 MySQL 中隐式提交，不能依赖事务回滚；异常时停止，禁止直接重跑。
ALTER TABLE sys_contract
    MODIFY contract_code VARCHAR(255) NULL COMMENT '合同编号',
    MODIFY bill_code VARCHAR(255) NULL COMMENT '来源单据编号',
    MODIFY contract_name VARCHAR(512) NULL COMMENT '合同名称',
    MODIFY contract_entity VARCHAR(256) NULL COMMENT '合同主体',
    ADD COLUMN bill_date DATE NULL COMMENT '单据日期',
    ADD COLUMN signing_entity VARCHAR(255) NULL COMMENT '签约主体',
    ADD COLUMN prepared_by BIGINT NULL COMMENT '合同制单人',
    ADD COLUMN submit_by BIGINT NULL COMMENT '来源提交人',
    ADD COLUMN contract_start_date DATE NULL COMMENT '合同开始日期',
    ADD COLUMN contract_end_date DATE NULL COMMENT '合同结束日期',
    ADD COLUMN archive_status TINYINT NOT NULL DEFAULT 0 COMMENT '归档状态0未归档1已归档',
    ADD COLUMN archived_by BIGINT NULL COMMENT '归档人',
    ADD COLUMN archived_time DATETIME NULL COMMENT '归档时间',
    ADD COLUMN deleted_by BIGINT NULL COMMENT '删除人',
    ADD COLUMN deleted_time DATETIME NULL COMMENT '删除时间',
    ADD COLUMN record_source TINYINT NOT NULL DEFAULT 0 COMMENT '0新建1生成，迁移完成后默认0',
    ADD COLUMN active_contract_code VARCHAR(255) GENERATED ALWAYS AS
        (CASE WHEN delete_flag = 0 THEN contract_code ELSE NULL END) VIRTUAL,
    ADD COLUMN unique_bill_id BIGINT GENERATED ALWAYS AS
        (CASE WHEN delete_flag = 0 AND contract_type = 2 AND record_source IN (1,2)
              THEN NULLIF(bill_id,0) ELSE NULL END) VIRTUAL,
    DROP INDEX uk_ten_org_code,
    ADD UNIQUE INDEX uk_ten_org_code (tenant_id,org_id,active_contract_code,contract_type),
    ADD UNIQUE INDEX uk_ten_org_bill (tenant_id,org_id,bill_type,unique_bill_id),
    ADD INDEX idx_ten_org_type_state (tenant_id,org_id,contract_type,delete_flag,archive_status,create_time);

update sys_contract set record_source = 0 where record_source is null;

ALTER TABLE sys_contract_category
    ADD COLUMN is_enabled TINYINT NOT NULL DEFAULT 1 COMMENT '1启用0停用';
