package com.huake.erp.fms.vo.redflush;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 付款单红冲弹窗详情VO
 *
 * @author kimi
 * @since 2026-06-03
 **/
@Data
@ApiModel(value = "FmsPaymentRedFlushPopDetailVO", description = "付款单红冲弹窗详情VO")
public class FmsPaymentRedFlushPopDetailVO {
    @ApiModelProperty(value = "原付款单ID")
    private Long paymentBillId;

    @ApiModelProperty(value = "付款单的源单ID")
    private Long sourceOrderId;

    @ApiModelProperty(value = "付款单的源单编码")
    private String sourceOrderCode;

    @ApiModelProperty(value = "付款单的源单类型")
    private Integer sourceOrderType;

    @ApiModelProperty(value = "付款单的源单类型名称")
    private String sourceOrderTypeName;

    @ApiModelProperty(value = "付款单的源制单人")
    private String sourceOrderPreparedName;

    @ApiModelProperty(value = "应付金额")
    private BigDecimal payableAmount;

    @ApiModelProperty(value = "实付金额")
    private BigDecimal actuallyAmount;

    @ApiModelProperty(value = "当前源单累计已红冲金额")
    private BigDecimal totalRedFlushedAmount;

    @ApiModelProperty(value = "明细行列表")
    private List<PaymentOrderItemVO> orderInfo;

    /**
     * 付款单明细行VO
     *
     * @author kimi
     * @since 2026-06-03
     **/
    @Data
    public static class PaymentOrderItemVO {
        @ApiModelProperty(value = "明细行源单ID")
        private Long sourceOrderId;
        @ApiModelProperty(value = "明细行源单编码")
        private String sourceOrderCode;
        @ApiModelProperty(value = "明细行源单类型")
        private Integer sourceOrderType;
        @ApiModelProperty(value = "明细行源单类型名称")
        private String sourceOrderTypeName;
        @ApiModelProperty(value = "明细行源制单人")
        private String sourceOrderPreparedName;
        @ApiModelProperty(value = "明细行应付金额")
        private BigDecimal payableAmount;
        @ApiModelProperty(value = "明细行应付币种名称")
        private String payableCurrencyName;
        @ApiModelProperty(value = "明细行实付金额")
        private BigDecimal actuallyAmount;
        @ApiModelProperty(value = "明细行实付币种名称")
        private String actuallyCurrencyName;
        @ApiModelProperty(value = "单行可红冲金额")
        private BigDecimal redFlushAmount;
        @ApiModelProperty(value = "是否可红冲")
        private Boolean canFlush;
    }
}
