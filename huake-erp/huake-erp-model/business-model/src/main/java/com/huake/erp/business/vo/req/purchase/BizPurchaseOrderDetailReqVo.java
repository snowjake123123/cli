package com.huake.erp.business.vo.req.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 采购订单详情查询请求VO
 *
 * @author 杨海生
 * @since 2026-3-3
 */
@Getter
@Setter
@ApiModel("采购订单详情查询请求VO")
public class BizPurchaseOrderDetailReqVo implements Serializable {

    @NotNull(message = "{NotNull.BizPurchaseOrderBaseAddVo.purchaseId}")
    @ApiModelProperty("采购订单ID")
    private Long id;

    @ApiModelProperty("版本号，如：V1、V2，不传则查询原始数据")
    private String version;
}
