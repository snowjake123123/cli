package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 开票通知单-开票明细卡片
 *
 * @author jiangzc
 * @since 2026-09-05
 */
@Data
@ApiModel(value = "FmsInvoiceNotificationInvoiceCardVo", description = "开票通知单-开票明细卡片")
public class FmsInvoiceNotificationInvoiceCardVo implements Serializable {

    private static final long serialVersionUID = -20484939104278656L;

    @ApiModelProperty("id")
    private Long id;

    @ApiModelProperty("开票通知单id")
    private Long invoiceNotificationId;

    @ApiModelProperty("空行数量")
    private Integer emptySize;

    @ApiModelProperty("金额合计")
    private BigDecimal totalAmount;

    @ApiModelProperty("税额合计")
    private BigDecimal totalTaxAmount;

    @ApiModelProperty("价税合计")
    private BigDecimal totalPriceTaxAmount;

    @ApiModelProperty("排序")
    private Integer sort;

    @ApiModelProperty(value = "开票明细细节列表")
    private List<FmsInvoiceNotificationItemVo> invoiceItemDetailList = new ArrayList<>();
}
