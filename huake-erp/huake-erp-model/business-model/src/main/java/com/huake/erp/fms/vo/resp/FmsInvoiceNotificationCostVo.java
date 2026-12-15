package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 开票通知单-费用信息
 *
 * @author jiangzc
 * @since 2026-09-05
 */
@Data
@ApiModel(value = "FmsInvoiceNotificationCostVo", description = "开票通知单-费用信息")
public class FmsInvoiceNotificationCostVo implements Serializable {

    private static final long serialVersionUID = -20484939104278656L;

    @ApiModelProperty("id")
    private Long id;

    @ApiModelProperty("开票通知单id")
    private Long invoiceNotificationId;

    @ApiModelProperty("费用id")
    private Long costId;

    @ApiModelProperty("费用名称")
    private String costName;

    @ApiModelProperty("费用英文名称")
    private String costEnName;

    @ApiModelProperty("费用金额")
    private BigDecimal costAmount;

    @ApiModelProperty("币种id")
    private Long currencyId;

    @ApiModelProperty("币种名称")
    private String currencyName;

    @ApiModelProperty("费用本位币金额")
    private BigDecimal costBaseCurrencyAmount;

    @ApiModelProperty("排序")
    private Integer sort;
}
