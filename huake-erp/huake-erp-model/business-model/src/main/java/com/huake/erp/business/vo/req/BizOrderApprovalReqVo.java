package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;
import javax.validation.constraints.NotNull;

/**
 * 提交审核入参对象
 *
 * @author jiangzc
 * @since 2023-03-10
 */

@Getter
@Setter
@ToString
@ApiModel("提交审核入参对象")
public class BizOrderApprovalReqVo {


    @ApiModelProperty(value = "流程id")
    @NotNull(message = "{NotNull.BizOrderApprovalReqVo.instanceId}")
    private Long instanceId;

    @ApiModelProperty(value = "审核内销订单对象列表哦")
    @Valid
    private BizDomesticOrderApprovalReqVo orderInfo;

}
