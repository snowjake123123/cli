package com.huake.erp.report.vo.resp.purchase;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 采购对账报表总计数据响应实体类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-04-21
 */
@Getter
@Setter
@ToString
@ApiModel("采购对账报表总计数据响应实体类")
public class PurchaseReconciliationReportRespVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 645451818903561238L;

    @ApiModelProperty("采购对账采购总额")
    private BigDecimal totalPurchaseAmount = BigDecimal.ZERO;

    @ApiModelProperty("采购对账已付款总额")
    private BigDecimal totalPaidAmount = BigDecimal.ZERO;

    @ApiModelProperty("采购对账待付款总额")
    private BigDecimal totalUnpaidAmount = BigDecimal.ZERO;

    @ApiModelProperty("采购对账已收票总额")
    private BigDecimal totalReceivedInvoiceAmount = BigDecimal.ZERO;

    @ApiModelProperty("采购对账待收票总额")
    private BigDecimal totalUnreceivedInvoiceAmount = BigDecimal.ZERO;

}
