package com.huake.erp.business.vo.resp.trace;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/**
 * 采购订单收票跟踪vo
 *
 * @author lwk
 */
@Getter
@Setter
public class BizPurchaseInvoiceVo {

    /**
     * 订单总额，组织本位币口径。
     */
    @ApiModelProperty("订单总额（组织本位币）")
    private BigDecimal orderAmount;

    /**
     * 待收票金额，订单本位币总额减去已收票本位币金额。
     */
    @ApiModelProperty("待收票金额（组织本位币）")
    private BigDecimal unInputAmount;

    /**
     * 已收票金额，取关联进项发票本位币金额，不取人民币存根核销金额。
     */
    @ApiModelProperty("已收票金额（组织本位币）")
    private BigDecimal inputAmount;

    /**
     * 顶部订单总额、待收票和已收票统计共用的组织本位币代码。
     */
    @ApiModelProperty("组织本位币代码")
    private String currencyName;

    @ApiModelProperty("开票通知单")
    List<BizPurchaseTraceInvoiceNotificationVo> invoiceNotifications;

    @ApiModelProperty("发票存根")
    List<BizPurchaseTraceInvoiceStubVo> invoiceStubList;
}
