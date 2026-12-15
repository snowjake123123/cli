package com.huake.erp.fms.customs.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * 电子报关单商品明细响应。
 */
@Getter
@Setter
@ApiModel(value = "CustomsItemRespVo", description = "电子报关单商品明细响应")
public class CustomsItemRespVo {
    @ApiModelProperty("报关商品明细 ID")
    private Long id;

    @ApiModelProperty("报关单主表 ID")
    private Long customsDeclarationId;

    @ApiModelProperty("商品序号")
    private String itemNo;

    @ApiModelProperty("HS 商品编码")
    private String hsCode;

    @ApiModelProperty("商品名称")
    private String productName;

    @ApiModelProperty("币种")
    private String currency;

    @ApiModelProperty("商品金额")
    private BigDecimal amount;

    @ApiModelProperty("成交数量")
    private BigDecimal declaredQuantity;

    @ApiModelProperty("成交单位")
    private String declaredUnit;

    @ApiModelProperty("第一法定数量")
    private BigDecimal firstQuantity;

    @ApiModelProperty("第一法定单位")
    private String firstUnit;

    @ApiModelProperty("第二法定数量")
    private BigDecimal secondQuantity;

    @ApiModelProperty("第二法定单位")
    private String secondUnit;

    @ApiModelProperty("单位价格")
    private BigDecimal unitPrice;

    @ApiModelProperty("退税率，单位：百分比")
    private BigDecimal taxRebateRate;

    @ApiModelProperty("乐观锁版本号")
    private Integer version;
}
