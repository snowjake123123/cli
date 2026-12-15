package com.huake.erp.business.vo.resp.sale;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * 销售订单版本信息（出口/内销通用）
 *
 * @author xiaokang
 * @since 2026-03-11
 */
@Getter
@Setter
@ApiModel("销售订单版本对比-版本信息")
public class BizSaleChangeVersionInfoVo implements Serializable {

    @ApiModelProperty("变更前的版本")
    private String versionBase;

    @ApiModelProperty("变更后的版本")
    private String versionTarget;

    @ApiModelProperty("变更前的变更日期")
    private String baseChangeDate;

    @ApiModelProperty("变更后的变更日期")
    private String targetChangeDate;

    @ApiModelProperty("变更单子项信息")
    private List<BizSaleChangeVersionItemInfoVo> versionItems;
}
