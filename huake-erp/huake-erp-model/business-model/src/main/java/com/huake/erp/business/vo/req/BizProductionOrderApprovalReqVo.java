package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;

/**
 * 生产任务单提交审核入参对象
 *
 * @author jiangzc
 * @since 2023-04-07
 */
@Getter
@Setter
@ToString
@ApiModel("生产任务单提交审核入参对象")
public class BizProductionOrderApprovalReqVo {
    @ApiModelProperty(value = "流程id")
    @NotNull(message = "{NotNull.BizProductionOrderApprovalReqVo.instanceId}")
    private Long instanceId;

    @ApiModelProperty(value = "生产任务单对象")
    @Valid
    private BizProductionOrderUpdateVo orderInfo;

}
