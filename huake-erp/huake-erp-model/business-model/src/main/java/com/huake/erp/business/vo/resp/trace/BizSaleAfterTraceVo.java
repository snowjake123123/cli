package com.huake.erp.business.vo.resp.trace;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * @author jiangzc
 * @since 2025-03-06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizSaleOrderTraceProductVo", description = "销售订单跟踪vo")
public class BizSaleAfterTraceVo {

    private List<ProductCard> productCardList;

    @Getter
    @Setter
    public static class ProductCard {

        @ApiModelProperty(value = "产品id")
        private Long pdId;

        @ApiModelProperty(value = "产品编码")
        private String pdCode;

        @ApiModelProperty(value = "产品主图")
        @TableField(exist = false)
        private String pdMainPath;

        @ApiModelProperty("skuPdId")
        private Long skuPdId;

        @ApiModelProperty("产品sku编码")
        private String skuPdCode;

        @ApiModelProperty(value = "产品中文名称")
        private String pdCnName;

        @ApiModelProperty(value = "产品英文名称")
        private String pdEnName;

        @ApiModelProperty(value = "产品中文型号")
        private String pdCnModel;

        @ApiModelProperty(value = "产品英文型号")
        private String pdEnModel;

        @ApiModelProperty(value = "产品中文规格")
        private String specsCnName;

        @ApiModelProperty(value = "产品英文规格")
        private String specsEnName;

        @ApiModelProperty(value = "计量单位名称")
        private String meterUnitName;

        @ApiModelProperty(value = "订单数量")
        private BigDecimal orderNum;

        @ApiModelProperty(value = "赠品数量")
        private BigDecimal giveawayCount;

        @ApiModelProperty(value = "保质期")
        private Integer sellByDate;

        @ApiModelProperty(value = "保质期单位名称")
        private String sellDateUnitName;

        @ApiModelProperty(value = "质保截止日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date warrantyDeadline;

        @ApiModelProperty("退货数量")
        private BigDecimal returnQuantity;

        @ApiModelProperty("补发数量")
        private BigDecimal reissueQuantity;

        @ApiModelProperty("退款金额")
        private String refundAmountStr;

        @ApiModelProperty("退款金额")
        private BigDecimal refundAmount;

        @ApiModelProperty("退款金额单位")
        private String refundAmountUnit;

        private List<ExcelInfo> excelInfos;
    }

    @Getter
    @Setter
    public static class ExcelInfo {

        @ApiModelProperty("售后服务单id")
        private Long saleAfterOrderId;

        @ApiModelProperty("售后服务单code")
        private String saleAfterOrderCode;

        @ApiModelProperty("售后服务单日期")
        private Date saleAfterOrderDate;

        @ApiModelProperty("售后服务单状态")
        private Integer saleAfterOrderStatus;

        @ApiModelProperty("售后工程师")
        private String saleAfterOrderEngineers;

        @ApiModelProperty("售后类型")
        private String saleAfterOrderType;

        @ApiModelProperty("产品id")
        private Long pdId;

        @ApiModelProperty("产品skuId")
        private Long skuPdId;

        @ApiModelProperty("产品skuCode")
        private String skuPdCode;

        @ApiModelProperty("售后单据类型名称")
        private String afterDocumentsTypeStr;

        @ApiModelProperty("售后单据类型")
        private Long afterDocumentsType;

        @ApiModelProperty("售后单据id")
        private Long afterDocumentsId;

        @ApiModelProperty("售后单据编号")
        private String afterDocumentsCode;

        @ApiModelProperty("售后单据状态")
        private String afterDocumentsStatus;

        @ApiModelProperty("售后单据日期")
        private Date afterDocumentsDate;

        @ApiModelProperty("售后单据日期时间戳")
        private Long afterDocumentsDateUnix;

        @ApiModelProperty("申请退货数量")
        private BigDecimal applyReturnsNum;

        @ApiModelProperty("实际退货数量")
        private BigDecimal actualReturnsNum;

        @ApiModelProperty("申请补发数量")
        private BigDecimal applyReissueNum;

        @ApiModelProperty("实际补发数量")
        private BigDecimal actualReissueNum;

        @ApiModelProperty("申请退款金额")
        private BigDecimal applyRefundAmount;

        @ApiModelProperty("申请退款金额币别名称")
        private String applyRefundCurrencyName;

        @ApiModelProperty("实际退款金额")
        private BigDecimal actualRefundAmount;

        @ApiModelProperty("实际退款金额币别名称")
        private String actualRefundCurrencyName;

    }
}
