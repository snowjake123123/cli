package com.huake.erp.wms.migration.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * ERP 历史迁移问题及 WMS 对账差异落库实体。
 */
@Getter
@Setter
@TableName("wms_migration_issue")
public class WmsMigrationIssue implements Serializable {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long migrationBatchId;
    private String stageCode;
    private String issueCode;
    private Integer issueSource;
    private Long remoteIssueId;
    private Integer severity;
    private Integer issueStatus;
    private String issueKeyDigest;
    private String sourceTable;
    private Long sourceRecordId;
    private String sourceSubKey;
    private String issueMessage;
    private String evidencePayload;
    private String evidenceDigest;
    private Long resolvedBy;
    private LocalDateTime resolvedAt;
    private String resolutionTicketNo;
    private String resolutionRemark;
    private Long version;
    private Integer deleteFlag;
    private LocalDateTime createTime;
    private Long updateBy;
    private Long createBy;
    private LocalDateTime updateTime;
    private Long orgId;
    private Long tenantId;
}

