package com.huake.erp.fms.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-08-05
 */
@Getter
@Setter
public class FmsInvoiceApplicationSourceProductPrintVo implements Serializable {

    @ApiModelProperty(value = "源单据编号（销售订单号），冗余自所属开票内容卡片，供打印模板逐行展示")
    private String sourceOrderNo;

    @ApiModelProperty(value = "源单据本位币金额，冗余自所属开票内容卡片，供打印模板逐行展示")
    private BigDecimal sourceOrderBaseAmount;

    @ApiModelProperty(value = "源单据申请开票金额，冗余自所属开票内容卡片，供打印模板逐行展示")
    private BigDecimal sourceOrderApplyAmount;

    @ApiModelProperty(value = "产品编号")
    private String pdCode;

    @ApiModelProperty(value = "产品名称")
    private String pdCnName;

    @ApiModelProperty(value = "产品名称")
    private String pdEnName;

    @ApiModelProperty(value = "产品型号")
    private String pdCnModel;

    @ApiModelProperty(value = "产品型号")
    private String pdEnModel;

    @ApiModelProperty(value = "产品规格")
    private String specsCnName;

    @ApiModelProperty(value = "产品规格")
    private String specsEnName;

    @ApiModelProperty(value = "单位名称")
    private String meterUnitName;

    @ApiModelProperty(value = "单位符号")
    private String meterUnitSymbol;

    @ApiModelProperty(value = "标品数量")
    private BigDecimal standardCount;

    @ApiModelProperty(value = "赠品数量")
    private BigDecimal giveawayCount;

    @ApiModelProperty(value = "产品数量")
    private BigDecimal pdCount;

    @ApiModelProperty(value = "产品单价")
    private BigDecimal pdUnitPrice;

    @ApiModelProperty(value = "产品金额")
    private BigDecimal pdAmount;

    @ApiModelProperty(value = "本位币金额")
    private BigDecimal pdBaseCurrencyAmount;
}
