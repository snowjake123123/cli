package com.huake.erp.wms.vo.resp.cal;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 库存单价返参
 *
 * @author kimi
 * @since 2025-11-12
 **/
@Data
@ApiModel(value = "WmsInvCalVo", description = "库存单价返参")
@NoArgsConstructor
public class WmsInvCalVo {

    @Serial
    private static final long serialVersionUID = 7541366783707854750L;
    
    @ApiModelProperty(value = "目标订单ID")
    private Long orderId;
    private Long pdId;
    private Long skuPdId;
    
    @ApiModelProperty(value = "统计数量：这次入库中该目标订单的冻结数量")
    private BigDecimal calCount;
    private Long ibdId;
    private Long frzId;

    @ApiModelProperty("入库单价单价")
    private BigDecimal unitPrice;

}

