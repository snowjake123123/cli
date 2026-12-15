package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 企业微信ResignationHandoverTaskRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class ResignationHandoverTaskRespVo {
    @ApiModelProperty("离职继承任务ID")
    private Long handoverTaskId;

    @ApiModelProperty("ERP组织企微绑定ID")
    private Long orgBindId;

    @ApiModelProperty("离职企微员工ID")
    private Long handoverInternalUserId;

    @ApiModelProperty("离职员工名称")
    private String handoverUserName;

    @ApiModelProperty("任务状态")
    private Integer taskStatus;

    @ApiModelProperty("客户总数")
    private Integer totalCount;

    @ApiModelProperty("成功数")
    private Integer successCount;

    @ApiModelProperty("失败数")
    private Integer failCount;

    @ApiModelProperty("待处理数")
    private Integer pendingCount;

    @ApiModelProperty("任务重试次数")
    private Integer retryCount;

    @ApiModelProperty("最近错误码")
    private String lastErrorCode;

    @ApiModelProperty("最近错误说明")
    private String lastErrorMessage;

    @ApiModelProperty("任务开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date startTime;

    @ApiModelProperty("任务完成时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date finishTime;

    @ApiModelProperty("任务创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty("接替人快照")
    private List<ResignationHandoverUserRespVo> takeoverUsers = new ArrayList<>();

    @ApiModelProperty("客户处理明细")
    private List<ResignationHandoverCustomerRespVo> details = new ArrayList<>();
}
