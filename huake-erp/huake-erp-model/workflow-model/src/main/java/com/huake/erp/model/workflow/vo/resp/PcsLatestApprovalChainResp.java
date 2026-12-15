package com.huake.erp.model.workflow.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 最新审批链路
 *
 * @author lwk
 * @since 2026-05-20
 */
@Data
@ToString
@ApiModel(value = "PcsLatestApprovalChainResp", description = "最新审批链路")
public class PcsLatestApprovalChainResp implements Serializable {

    @Serial
    private static final long serialVersionUID = -6322891241249642299L;

    @ApiModelProperty(value = "流程执行ID")
    private Long executionId;

    @ApiModelProperty(value = "流程实例ID")
    private Long instId;

    @ApiModelProperty(value = "单据ID")
    private Long formId;

    @ApiModelProperty(value = "单据类型")
    private Integer billType;

    @ApiModelProperty(value = "审批链路节点")
    private List<PcsLatestApprovalChainNodeResp> nodeList;
}
