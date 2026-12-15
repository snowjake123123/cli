package com.huake.erp.model.workflow.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 审批链路查询入参
 *
 * @author lwk
 * @since 2026-05-20
 */
@Data
@ApiModel(value = "PcsLatestApprovalChainReq", description = "审批链路查询入参")
public class PcsLatestApprovalChainReq implements Serializable {

    @Serial
    private static final long serialVersionUID = -4893456834493704534L;

    @ApiModelProperty(value = "单据ID", required = true)
    private Long formId;

    @ApiModelProperty(value = "单据类型", required = true)
    private Integer billType;
}
