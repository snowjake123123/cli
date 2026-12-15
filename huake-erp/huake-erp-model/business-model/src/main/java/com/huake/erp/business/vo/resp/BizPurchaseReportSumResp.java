package com.huake.erp.business.vo.resp;

import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 采购分析报表汇总返回vo
 *
 * @author lwk
 * @date 2024/10/15
 */
@Data
@ApiModel(value = "BizPurchaseReportSumResp", description = "采购分析报表汇总返回vo")
public class BizPurchaseReportSumResp implements Serializable {
    @Serial
    private static final long serialVersionUID = 4199690782625665070L;

    @ApiModelProperty("采购总额")
    private BigDecimal purchaseAmount;

    @ApiModelProperty("采购总额环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal purchaseAmountChain;

    @ApiModelProperty("采购总额同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal purchaseAmountYear;

    @ApiModelProperty("采购总数")
    private BigDecimal purchaseNum;

    @ApiModelProperty("采购总数环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal purchaseNumChain;

    @ApiModelProperty("采购总数同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal purchaseNumYear;

    @ApiModelProperty("退货数量合计")
    private BigDecimal returnNum;

    @ApiModelProperty("退货数量合计环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal returnNumChain;

    @ApiModelProperty("退货数量合计同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal returnNumYear;

    @ApiModelProperty("采购次数累计")
    private Integer purchaseCount;

    @ApiModelProperty("采购次数累计环比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal purchaseCountChain;

    @ApiModelProperty("采购次数累计同比")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal purchaseCountYear;

}
