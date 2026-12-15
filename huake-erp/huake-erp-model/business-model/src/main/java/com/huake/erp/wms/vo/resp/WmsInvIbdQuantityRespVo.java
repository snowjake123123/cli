package com.huake.erp.wms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 销售订单的入库数量以及入库时间信息
 *
 * @author heyangyang
 * @since 2026-05-07
 */

@Getter
@Setter
public class WmsInvIbdQuantityRespVo implements Serializable {

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("sku Id")
    private Long skuPdId;

    @ApiModelProperty("销售订单id")
    private String saleOrderCode;

    @ApiModelProperty("仓库id")
    private Long warehouseId;

    @ApiModelProperty("仓位id")
    private Long positionId;

    @ApiModelProperty("入库单id")
    private Long ibdId;

    @ApiModelProperty("入库数量")
    private BigDecimal operateCount;

    @ApiModelProperty("入库时间")
    private Date operateTime;

}
