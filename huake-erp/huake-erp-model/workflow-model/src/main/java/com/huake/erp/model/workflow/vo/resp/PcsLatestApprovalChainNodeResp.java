package com.huake.erp.model.workflow.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 审批链路节点
 *
 * @author lwk
 * @since 2026-05-20
 */
@Data
@ToString
@ApiModel(value = "PcsLatestApprovalChainNodeResp", description = "审批链路节点")
public class PcsLatestApprovalChainNodeResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 870742788970484221L;

    @ApiModelProperty(value = "节点类型 INITIATOR-发起人 APPROVER-审批人 CC-抄送人")
    private String nodeType;

    @ApiModelProperty(value = "节点ID")
    private Long taskId;

    @ApiModelProperty(value = "节点名称")
    private String displayName;

    @ApiModelProperty(value = "提示信息")
    private String prompt;

    @ApiModelProperty(value = "审批方式 0-串签 1-会签 2-或签 3-比例签")
    private Integer assigneeType;

    @ApiModelProperty(value = "参与人名称，多个用逗号分隔")
    private String assigneeNames;

    @ApiModelProperty(value = "参与人列表")
    private List<PcsLatestApprovalChainUserResp> participants;

    @ApiModelProperty(value = "节点最新审批记录")
    private PcsLatestApprovalChainRecordResp latestRecord;
}
