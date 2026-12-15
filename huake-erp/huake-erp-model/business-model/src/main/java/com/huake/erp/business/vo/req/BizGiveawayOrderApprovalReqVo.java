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
 * @since 2023-09-19
 */

@Getter
@Setter
@ToString
@ApiModel("提交审核入参对象")
public class BizGiveawayOrderApprovalReqVo {


    @ApiModelProperty(value = "流程id")
    @NotNull(message = "{NotNull.BizGiveawayOrderApprovalReqVo.instanceId}")
    private Long instanceId;

    @ApiModelProperty(value = "审核赠品单对象列表")
    @Valid
    private BizGiveawayOrderAddReqVo orderInfo;

}
