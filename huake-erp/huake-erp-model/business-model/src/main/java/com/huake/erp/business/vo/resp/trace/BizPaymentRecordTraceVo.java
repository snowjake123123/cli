package com.huake.erp.business.vo.resp.trace;


import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.fms.vo.resp.FmsOutputInvoiceStubViewVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 销售订单开票跟踪VO
 *
 * @author jiangzc
 * @since 2025-03-10
 */
@Setter
@Getter
@ToString
@ApiModel(value = "BizPaymentRecordTraceVo", description = "销售订单开票跟踪VO")
public class BizPaymentRecordTraceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1568334994373681296L;

    /**
     * 订单总额，组织本位币口径。
     */
    @ApiModelProperty(value = "订单总额（组织本位币）")
    private BigDecimal orderAmount;

    /**
     * 订单总额对应的组织本位币代码。
     */
    @ApiModelProperty("订单总额币别名称（组织本位币）")
    private String orderAmountCurrencyName;

    /**
     * 待开票金额，组织本位币口径。
     */
    @ApiModelProperty(value = "待开票金额（组织本位币）")
    private BigDecimal unInvoicedAmount;

    @ApiModelProperty("待开票金额币别名称")
    private String unInvoicedAmountCurrencyName;

    /**
     * 已开票金额，组织本位币口径。
     */
    @ApiModelProperty(value = "已开票金额（组织本位币）")
    private BigDecimal invoicedAmount = BigDecimal.ZERO;

    @ApiModelProperty("已开票金额币别名称")
    private String invoicedAmountCurrencyName;

    @ApiModelProperty(value = "开票申请单列表")
    private List<InvoicingApplicationTraceVo> invoicingApplicationList;

    @ApiModelProperty(value = "发票存根")
    private List<FmsOutputInvoiceStubViewVo> invoiceStubList;

    @Setter
    @Getter
    public static class InvoicingApplicationTraceVo implements Serializable {

        @Serial
        private static final long serialVersionUID = -3474386841783207685L;

        @ApiModelProperty(value = "主键id")
        private Long applicationId;

        @ApiModelProperty(value = "单据编号")
        private String code;

        @ApiModelProperty(value = "单据日期")
        @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
        private Date documentDate;

        @ApiModelProperty(value = "审核状态")
        private Integer flowStatus;

        @ApiModelProperty(value = "发票类型 FmsInvoiceTypeEnum:  1-数电发票，2-数电纸质发票, 3-增值税电子专用发票, 4-增值税电子普通发票, 5-增值税专用发票, 6-增值税普通发票, 7-其他票据")
        private Integer invoiceType;

        @ApiModelProperty(value = "创建人名称")
        private String createName;

        @ApiModelProperty(value = "申请开票金额")
        private String invoicingAmount;

        @ApiModelProperty("申请开票金额币别名称")
        private String invoicedAmountCurrencyName;

    }

}

