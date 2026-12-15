package com.huake.erp.asset.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 资产档案统计卡（与分页同一套筛选条件）
 *
 * @author heyangyang
 * @since 2026-10-14
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AssetInfoStatisticsResp", description = "资产档案统计卡")
public class AssetInfoStatisticsResp implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("原值合计")
    private BigDecimal totalValue;

    @ApiModelProperty("资产总数")
    private Integer totalNum;

    @ApiModelProperty("在用数量")
    private Integer inUseNum;

    @ApiModelProperty("在库数量")
    private Integer inStockNum;

    @ApiModelProperty("维修中数量")
    private Integer repairNum;

    @ApiModelProperty("已处置数量")
    private Integer disposedNum;
}
