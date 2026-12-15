package com.huake.erp.model.workflow.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 审批链路最新记录
 *
 * @author lwk
 * @since 2026-05-20
 */
@Data
@ToString
@ApiModel(value = "PcsLatestApprovalChainRecordResp", description = "审批链路最新记录")
public class PcsLatestApprovalChainRecordResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -4543029170418769491L;

    @ApiModelProperty(value = "审批人ID")
    private Long appUserId;

    @ApiModelProperty(value = "审批人")
    private String appUser;

    @ApiModelProperty(value = "审批结果")
    private String appResult;

    @ApiModelProperty(value = "审批结果编码")
    private Integer appResultCode;

    @ApiModelProperty(value = "审批时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date appTime;

    @ApiModelProperty(value = "审批意见")
    private String comment;

    @ApiModelProperty(value = "是否被系统自动异常转交")
    private Boolean isAutoTransfer;

    @ApiModelProperty(value = "转交对象")
    private PcsLatestApprovalChainUserResp transferUserInfo;

    @ApiModelProperty(value = "电子签名路径")
    private String electronicSignaturePath;
}
