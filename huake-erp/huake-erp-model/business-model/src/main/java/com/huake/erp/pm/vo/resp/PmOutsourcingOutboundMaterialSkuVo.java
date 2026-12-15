package com.huake.erp.pm.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 产品sku信息
 *
 * @author heyangyang
 * @since 2025-08-26
 */

@Getter
@Setter
@ToString(callSuper = true)
@ApiModel(value = "PmOutsourcingOutboundMaterialSkuVo对象", description = "委外出库抽屉sku信息")
public class PmOutsourcingOutboundMaterialSkuVo implements Serializable {

    @ApiModelProperty(value = "sku编码")
    private String skuPdCode;

    @ApiModelProperty(value = "补充规格")
    private String replenishSpecs;

    @ApiModelProperty(value = "出库单价")
    private BigDecimal outboundUnitPrice;

    @ApiModelProperty(value = "出库成本")
    private BigDecimal outboundCost;

    @ApiModelProperty("销售、采购、生产订单信息")
    private List<PmOutsourcingOutboundMaterialTraceSourceVo> traceSourceList;

    @ApiModelProperty("来源追溯状态")
    private String sourceTraceStatus;

    @ApiModelProperty("来源追溯提示")
    private String sourceTraceMessage;

}
