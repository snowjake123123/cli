package com.huake.erp.model.workflow.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 单据关联的一个审批阶段及其流程链。
 *
 * @author xiaokang
 * @since 2026-10-20
 */
@Data
@ApiModel("单据审批阶段")
public class PcsApprovalStageResp implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("阶段编码：SUBMIT提交、EDIT修改、CANCEL取消")
    private String stageCode;

    @ApiModelProperty("阶段名称")
    private String stageName;

    @ApiModelProperty("审批流程及节点")
    private PcsLatestApprovalChainResp approvalChain;
}
