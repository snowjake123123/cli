package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.List;

/**
 * 财务-开票信息-返回内销订单数据
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Getter
@Setter
@ToString
@ApiModel("销售订单-产品信息及费用信息")
public class BizSaleOrderProductAndCostRespVo {

    @ApiModelProperty(value = "产品信息")
    private List<ProductRespVo> productList;

    @ApiModelProperty(value = "费用信息")
    private List<CostRespVo> costList;


    @Getter
    @Setter
    public static class ProductRespVo {
        @ApiModelProperty("销售订单id")
        private Long orderId;

        @ApiModelProperty(value = "产品id")
        private Long pdId;

        @ApiModelProperty(value = "产品编码")
        private String  pdCode;

        @ApiModelProperty(value = "产品名称")
        private String pdCnName;

        @ApiModelProperty(value = "产品名称")
        private String pdEnName;

        @ApiModelProperty(value = "产品型号")
        private String pdCnModel;

        @ApiModelProperty(value = "产品型号")
        private String pdEnModel;

        @ApiModelProperty(value = "产品规格")
        private String specsCnName;

        @ApiModelProperty(value = "产品规格")
        private String specsEnName;

        @ApiModelProperty(value = "产品单位")
        private String meterUnitName;

        @ApiModelProperty(value = "产品单位")
        private String meterUnitSymbol;

        @ApiModelProperty(value = "标品数量")
        private BigDecimal standardCount;

        @ApiModelProperty(value = "赠品数量")
        private BigDecimal giveawayCount;

        @ApiModelProperty(value = "产品单价")
        private BigDecimal pdUnitPrice;

        @ApiModelProperty(value = "产品本位币单价")
        private BigDecimal baseCurrencyPdUnitPrice;

        @ApiModelProperty(value = "产品金额")
        private BigDecimal pdAmount;

        @ApiModelProperty(value = "产品本位币金额")
        private BigDecimal baseCurrencyProductAmount;

        @ApiModelProperty(value = "出库数量")
        private BigDecimal outboundQuantity;

        @ApiModelProperty(value = "默认税率id")
        private Long defaultBaseDataId;

        @ApiModelProperty(value = "默认税率")
        private BigDecimal defaultTaxRate;

        @ApiModelProperty(value = "默认税率")
        private String defaultTaxRateCnName;
    }


    @Getter
    @Setter
    public static class CostRespVo {

        @ApiModelProperty(value = "费用id")
        private Long costId;

        @ApiModelProperty(value = "费用名称")
        private String costName;

        @ApiModelProperty("基础资料费用英文名称")
        private String costEnName;

        @ApiModelProperty(value = "费用金额")
        private BigDecimal costAmount;

        @ApiModelProperty("币别名称")
        private Long currencyId;

        @ApiModelProperty("币别名称")
        private String currencyName;

        @ApiModelProperty("本位币费用金额")
        private BigDecimal baseCurrencyCostAmount;
    }
}
