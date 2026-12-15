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
 * 供货商产品明细响应实体类（子级）
 *
 * @author 杨海生
 * @since 2026-01-05
 */
@Getter
@Setter
@ToString
@ApiModel("供货商产品明细响应实体类")
public class SupplierProductDetailRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 供货商id。
     */
    @ApiModelProperty("供货商id")
    private Long supplierId;

    /**
     * 归并编码对应的当前产品档案ID，档案缺失为空。
     */
    @ApiModelProperty("归并编码对应的当前产品档案ID，档案缺失为空")
    private Long pdId;

    /**
     * 产品编码。
     */
    @ApiModelProperty("产品编码")
    private String pdCode;

    /**
     * 产品名称。
     */
    @ApiModelProperty("产品名称")
    private String pdName;

    /**
     * 产品型号。
     */
    @ApiModelProperty("产品型号")
    private String pdModel;

    /**
     * 采购产品总数量。
     */
    @ApiModelProperty("采购产品总数量")
    private BigDecimal purchasePdNum = BigDecimal.ZERO;

    /**
     * 采购产品总数量占比（相对当前供货商）。
     */
    @ApiModelProperty("采购产品总数量占比（相对当前供货商）")
    private BigDecimal pdNumProportion = BigDecimal.ZERO;

    /**
     * 采购产品总金额。
     */
    @ApiModelProperty("采购产品总金额")
    private BigDecimal purchasePdAmount = BigDecimal.ZERO;

    /**
     * 采购产品总金额占比（相对当前供货商）。
     */
    @ApiModelProperty("采购产品总金额占比（相对当前供货商）")
    private BigDecimal pdAmountProportion = BigDecimal.ZERO;

    /**
     * 平均采购单价。
     */
    @ApiModelProperty("平均采购单价")
    private BigDecimal averagePurchasePrice = BigDecimal.ZERO;


    /**
     * 当前产品档案规格，不使用型号替代。
     */
    @ApiModelProperty("当前产品档案规格，不使用型号替代")
    private String specsCnName;
}
