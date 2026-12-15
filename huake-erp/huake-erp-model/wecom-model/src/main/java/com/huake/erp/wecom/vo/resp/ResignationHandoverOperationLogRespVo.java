package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 企业微信ResignationHandoverOperationLogRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ResignationHandoverOperationLogRespVo {
    @ApiModelProperty("操作日志ID")
    private Long operationLogId;

    @ApiModelProperty("离职继承任务ID")
    private Long handoverTaskId;

    @ApiModelProperty("操作类型")
    private Integer operationType;

    @ApiModelProperty("操作主体")
    private Integer operatorType;

    @ApiModelProperty("操作人")
    private String operatorUserName;

    @ApiModelProperty("离职员工")
    private String handoverUserName;

    @ApiModelProperty("接替人摘要")
    private String takeoverUserSummary;

    @ApiModelProperty("操作前状态")
    private Integer beforeStatus;

    @ApiModelProperty("操作后状态")
    private Integer afterStatus;

    @ApiModelProperty("客户总数")
    private Integer totalCount;

    @ApiModelProperty("成功数")
    private Integer successCount;

    @ApiModelProperty("失败数")
    private Integer failCount;

    @ApiModelProperty("待处理数")
    private Integer pendingCount;

    @ApiModelProperty("操作摘要")
    private String operationMessage;

    @ApiModelProperty("操作时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date operationTime;
}
