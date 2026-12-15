package com.huake.erp.asset.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 资产档案财务信息入参（asset_info_finance）
 *
 * @author heyangyang
 * @since 2026-10-15
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoFinanceVo", description = "资产档案财务信息入参")
public class AssetInfoFinanceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("原值")
    private BigDecimal originalValue;

    @ApiModelProperty("折旧（累计）")
    private BigDecimal depreciation;

    @ApiModelProperty("净值")
    private BigDecimal netValue;

    @ApiModelProperty("残值")
    private BigDecimal residualValue;
}
