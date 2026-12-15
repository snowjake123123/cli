package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 开票通知单-开票明细细节
 *
 * @author jiangzc
 * @since 2026-09-05
 */
@Data
@ApiModel(value = "FmsInvoiceNotificationItemVo", description = "开票通知单-开票明细细节")
public class FmsInvoiceNotificationItemVo implements Serializable {

    private static final long serialVersionUID = -20484939104278656L;

    @ApiModelProperty("id")
    private Long id;

    @ApiModelProperty("开票通知单id")
    private Long invoiceNotificationId;

    @ApiModelProperty("开票明细卡片id")
    private String invoiceCardId;

    @ApiModelProperty("开票项目名称")
    private String invoiceItemName;

    @ApiModelProperty("开票单位")
    private String invoiceUnit;

    @ApiModelProperty("开票数量")
    private BigDecimal invoiceCount;

    @ApiModelProperty("开票单价")
    private BigDecimal invoiceUnitPrice;

    @ApiModelProperty("单价是否手动修改")
    private Integer isManualPrice;

    @ApiModelProperty("开票单价(两位小数)")
    private BigDecimal invoiceUnitPricePointTwo;

    @ApiModelProperty("税率id")
    private Long baseDataId;

    @ApiModelProperty("税率")
    private BigDecimal taxRate;

    @ApiModelProperty("税率名称")
    private String taxRateCnName;

    @ApiModelProperty("税额")
    private BigDecimal taxAmount;

    @ApiModelProperty("价税合计")
    private BigDecimal totalPriceTax;

    @ApiModelProperty("不含税金额")
    private BigDecimal totalAmount;

    @ApiModelProperty("排序")
    private Integer sort;
}
