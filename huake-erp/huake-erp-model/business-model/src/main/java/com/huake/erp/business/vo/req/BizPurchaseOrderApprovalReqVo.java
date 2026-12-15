package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.Valid;

/**
 * 采购订单提交实体类
 *
 * @author jiangzc
 * @since 2023-03-15
 */
@Getter
@Setter
@ToString
@ApiModel("采购订单提交实体类")
public class BizPurchaseOrderApprovalReqVo {

    @ApiModelProperty("流程id")
    private Long instanceId;

    @ApiModelProperty("采购订单id")
    private Long purchaseId;

    @Valid
    @ApiModelProperty("采购订单实体对象")
    private BizPurchaseOrderVo baseAdd;
}
