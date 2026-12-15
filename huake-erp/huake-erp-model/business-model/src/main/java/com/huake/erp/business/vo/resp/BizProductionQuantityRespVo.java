package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 生产任务单生产数量
 *
 * @author heyangyang
 * @since 2025-07-18
 */

@Getter
@Setter
public class BizProductionQuantityRespVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("销售订单id")
    private Long saleId;

    @ApiModelProperty("产品skuId")
    private Long skuPdId;

    @ApiModelProperty("生产数量")
    private BigDecimal quantity;

    @ApiModelProperty("产品信息(分组后组装的)")
    List<BizProductionQuantityProductRespVo> productList;

    @Getter
    @Setter
    public static class BizProductionQuantityProductRespVo implements Serializable {

        @ApiModelProperty("产品skuId")
        private Long skuPdId;

        @ApiModelProperty("生产数量")
        private BigDecimal quantity;
    }

}


