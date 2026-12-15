package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 出库对账统计
 *
 * @author kimi
 * @since 2024-04-16
 **/
@Data
@ApiModel(value = "FmsOutboundReconciliationStatisticsPageVo", description = "出库对账统计")
public class FmsOutboundReconciliationStatisticsPageVo {
    private Integer rowIndex;

    @ApiModelProperty(value = "销售单id")
    private Long saleId;

    @ApiModelProperty(value = "销售单号")
    private String saleCode;

    @ApiModelProperty(value = "销售订单类型")
    private String saleTypeStr;

    @ApiModelProperty
    private Integer saleType;

    @ApiModelProperty(value = "销售订单（外币）")
    private BigDecimal saleForeignAmount;
    private String saleForeignAmountStr;

    @ApiModelProperty(value = "销售订单（人民币）")
    private BigDecimal saleRmbAmount;

    @ApiModelProperty("币别")
    private String currencyName;

    @ApiModelProperty("销售负责人")
    private String saleManager;

    @ApiModelProperty("产品信息")
    private List<FmsSalePdListVo> pdInfos;

    @Getter
    @Setter
    public static class FmsSalePdListVo {
        private String groupSalePd;
        @ApiModelProperty(value = "销售单id")
        private Long saleId;
        private Long pdId;
        private Long skuPdId;
        private String pdCode;
        @ApiModelProperty(value = "中文名称")
        private String pdCnName;
        @ApiModelProperty(value = "产品数量")
        private BigDecimal pdCount;
        @ApiModelProperty(value = "产品单价")
        private BigDecimal pdUnitPrice;
        @ApiModelProperty("供货信息")
        private List<FmsSupplyInfoVo> supplyInfos;
        @ApiModelProperty(value = "出库信息")
        private List<FmsOutboundOrderInfoVo> outboundInfos;

        public String getGroupSalePd() {
            return "" + saleId + pdId;
        }
    }

    @Getter
    @Setter
    public static class FmsSupplyInfoVo {
        private Long pdId;
        @ApiModelProperty(value = "销售单id")
        private Long saleId;
        @ApiModelProperty(value = "供货单id")
        private Long supplyId;
        @ApiModelProperty(value = "供货单号")
        private String supplyCode;
        @ApiModelProperty(value = "供货单类型")
        private String supplyTypeStr;
        @ApiModelProperty(value = "供货单类型")
        private Integer supplyType;
        @ApiModelProperty(value = "供货单价")
        private BigDecimal supplyUnitPrice;
        @ApiModelProperty(value = "供货数量")
        private BigDecimal supplyCount;
        @ApiModelProperty(value = "供货金额成本")
        private BigDecimal supplyAmount;

        public String groupSupplyPd() {
            return "" + pdId + supplyId;
        }
    }

    @Getter
    @Setter
    public static class FmsOutboundOrderInfoVo {
        private Long pdId;
        @ApiModelProperty(value = "销售单id")
        private Long saleId;
        @ApiModelProperty(value = "出库单id")
        private Long outboundId;
        @ApiModelProperty(value = "出库单编号")
        private String outboundCode;
        @ApiModelProperty(value = "出库单价")
        private BigDecimal outboundUnitPrice;
        @ApiModelProperty(value = "出库数量")
        private BigDecimal outboundCount;
        @ApiModelProperty(value = "出库成本")
        private BigDecimal outboundCost;
        private Date shippingDate;
    }
}


