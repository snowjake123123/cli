package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 手机端-库存余额批次卡片内的仓位库存行。
 *
 * @author 杨海生
 * @since 2026-08-28
 */
@Getter
@Setter
@ApiModel("手机端-库存余额批次卡片内的仓位库存行")
public class WmsMobileInvBatchPositionRespVo {

    /**
     * 仓位id
     */
    @ApiModelProperty(value = "仓位id")
    private Long positionId;

    /**
     * 仓位编码
     */
    @ApiModelProperty(value = "仓位编码")
    private String positionCode;

    /**
     * 库存数量
     */
    @ApiModelProperty(value = "库存数量")
    private BigDecimal inventoryQty;
}
