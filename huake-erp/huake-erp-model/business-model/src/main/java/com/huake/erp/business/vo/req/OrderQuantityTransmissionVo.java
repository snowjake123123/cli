package com.huake.erp.business.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;

/**
 * 订单数量传递
 *
 * @author heyangyang
 * @since 2023-05-12
 */
@Setter
@Getter
@ToString
@ApiModel("订单数量传递")
public class OrderQuantityTransmissionVo {

    @ApiModelProperty("对应数据的主键id")
    private Long id;

    @ApiModelProperty("产品信息")
    private List<PdNum> pdNums;

    /**
     * 产品信息
     *
     * @since 2023-05-12
     */
    @Setter
    @Getter
    @ToString
    public static class PdNum {
        @ApiModelProperty("产品id")
        private Long pdId;

        @ApiModelProperty("产品skuId")
        private Long skuPdId;

        @ApiModelProperty("标品数量")
        private BigDecimal normalQuantity;

        @ApiModelProperty("赠品数量")
        private BigDecimal giveawayQuantity;

        @ApiModelProperty(name = "备货方式", notes = "备货方式 0-库存 1-采购 2-生产 3-库存+采购 4-库存+生产")
        private Integer stockUp;
    }
}
