package com.huake.erp.common.vo.req;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 跟进记录迁移请求参数实体类
 * 接收前端传入的来源和目标实体标识，以及需要迁移的时间范围
 */
@Data
public class RecordMigrationReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "档案类型，对应 BizSourceBillTypeEnum (例如 58:客户，59:供货商，60:承运商，61:服务商)", required = true)
    @NotNull(message = "{NotNull.RecordMigrationReqVo.archiveType}")
    private Integer archiveType;

    @ApiModelProperty(value = "记录类型 (1: 沟通记录, 2: 联系记录, 3: 指导建议)", required = true)
    @NotNull(message = "{NotNull.RecordMigrationReqVo.recordType}")
    private Integer recordType;

    @ApiModelProperty(value = "原对象ID (如客户/供货商ID)", required = true)
    @NotNull(message = "{NotNull.RecordMigrationReqVo.sourceId}")
    private Long sourceObjId;

    @ApiModelProperty(value = "原联系人ID")
    private Long sourceContactId;

    @ApiModelProperty(value = "目标对象ID (如客户/供货商ID)", required = true)
    @NotNull(message = "{NotNull.RecordMigrationReqVo.targetId}")
    private Long targetObjId;

    @ApiModelProperty(value = "目标联系人ID")
    private Long targetContactId;

    @ApiModelProperty(value = "迁移范围开始时间", required = true)
    @NotNull(message = "{NotNull.RecordMigrationReqVo.timeRange.start}")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty(value = "迁移范围结束时间", required = true)
    @NotNull(message = "{NotNull.RecordMigrationReqVo.timeRange.end}")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("审核流程id")
    private Long instanceId;
}
