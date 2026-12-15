package com.huake.erp.business.vo.req.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;

/**
 * 采购变更单版本信息
 * @author 杨海生
 * @since 2026-3-2
 */
@Getter
@Setter
@ApiModel("采购变更单版本对比-版本信息")
public class BizPurchaseChangeVersionInfoReqVo implements Serializable {

    @ApiModelProperty("变更单id")
    private Long changeId;

    @ApiModelProperty("采购订单id")
    private Long orderId;

    @ApiModelProperty("版本前的版本")
    private String versionBase;

    @ApiModelProperty("变更后的版本")
    private String versionTarget;
}
