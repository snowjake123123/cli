package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 一货多供迁移数据
 *
 * @author heyangyang
 * @since 2026-04-22
 */

@Getter
@Setter
public class BizSupplierProductMigrationQuantityVo implements Serializable {

    @ApiModelProperty("销售订单Id")
    private Long orderId;

    @ApiModelProperty("关联Id")
    private Long relationId;

    @ApiModelProperty("产品sku信息")
    private Long pdId;

//    @ApiModelProperty("产品sku信息")
//    private Long skuPdId;

    @ApiModelProperty("操作数量")
    private BigDecimal operateCount;

    @ApiModelProperty("单据单号，'—' 表示是库存数量 其余的表示是采购、生产、委外的数量")
    private String saleOrderCode;

}
