package com.huake.erp.business.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 采购分析报表返回vo
 *
 * @author lwk
 * @date 2024/10/15
 */
@Data
@ApiModel(value = "BizPurchaseReportBaseResp", description = "采购分析报表返回vo")
public class BizPurchaseReportBaseResp implements Serializable {
    @Serial
    private static final long serialVersionUID = -6224158386651139469L;

    @ApiModelProperty("产品id")
    private Long pdId;

    @ApiModelProperty("供货商")
    private Long supplierId;

    @ApiModelProperty("供货商")
    private String supplierName;

    @ApiModelProperty("最高价")
    private BigDecimal maxPrice;

    @ApiModelProperty("最低价")
    private BigDecimal minPrice;

    @ApiModelProperty("采购数量")
    private BigDecimal purchaseNum;

    @ApiModelProperty(value = "采购金额")
    private BigDecimal purchaseAmount;

    @ApiModelProperty("采购次数")
    private Long purchaseCount;

    @ApiModelProperty("平均采购单价")
    @BigDecimalCustomize(scale = 6)
    private BigDecimal avgPrice;

    @ApiModelProperty("平均采购数量")
    @BigDecimalCustomize(scale = 6)
    private BigDecimal avgPurchaseNum;

    @ApiModelProperty("采购退货数量")
    private BigDecimal returnNum;

    @ApiModelProperty("采购退货率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal returnRate;
}
