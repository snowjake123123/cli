package com.huake.erp.wecom.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;

/**
 * 企微离职交接任务中的ERP客户子项。
 *
 * @author sunxk
 * @since 2026-08-18
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("wecom_resignation_handover_archive")
public class WecomResignationHandoverArchive extends BaseModel {
    @Serial
    private static final long serialVersionUID = 1L;
    @TableId(value = "handover_archive_id", type = IdType.ASSIGN_ID)
    private Long handoverArchiveId;
    private Long handoverDetailId;
    private Long relationId;
    private Long archiveId;
    private String archiveCode;
    private String archiveName;
    private Boolean sourceOwnerPresent;
    private Integer erpOwnerStatus;
    private String errorCode;
    private String errorMessage;
}
