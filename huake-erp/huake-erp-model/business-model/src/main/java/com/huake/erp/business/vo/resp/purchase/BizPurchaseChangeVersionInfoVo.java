package com.huake.erp.business.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 采购订单版本信息
 * @author 杨海生
 * @since 2026-3-2
 */
@Getter
@Setter
@ApiModel("采购订单版本对比-版本信息")
public class BizPurchaseChangeVersionInfoVo implements Serializable {

    @ApiModelProperty("版本前的版本")
    private String versionBase;

    @ApiModelProperty("变更后的版本")
    private String versionTarget;

    @ApiModelProperty("变更前的变更日期")
    private String baseChangeDate;

    @ApiModelProperty("变更后的变更日期")
    private String targetChangeDate;

    @ApiModelProperty("变更单子项信息")
    private List<BizPurchaseChangeVersionItemInfoVo> versionItems;

}
