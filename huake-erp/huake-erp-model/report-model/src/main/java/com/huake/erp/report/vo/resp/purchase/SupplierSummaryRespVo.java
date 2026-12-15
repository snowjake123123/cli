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
 * 供货商汇总响应实体类（父级）
 *
 * @author 杨海生
 * @since 2026-01-05
 */
@Getter
@Setter
@ToString
@ApiModel("供货商汇总响应实体类")
public class SupplierSummaryRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 供货商id。
     */
    @ApiModelProperty("供货商id")
    private Long supplierId;

    /**
     * 供货商编号。
     */
    @ApiModelProperty("供货商编号")
    private String supplierCode;

    /**
     * 供货商名称。
     */
    @ApiModelProperty("供货商名称")
    private String supplierName;

    /**
     * 采购产品总数量。
     */
    @ApiModelProperty("采购产品总数量")
    private BigDecimal purchasePdNum = BigDecimal.ZERO;

    /**
     * 采购产品总数量占比（相对全部供货商）。
     */
    @ApiModelProperty("采购产品总数量占比（相对全部供货商）")
    private BigDecimal pdNumProportion = BigDecimal.ZERO;

    /**
     * 采购产品总金额。
     */
    @ApiModelProperty("采购产品总金额")
    private BigDecimal purchasePdAmount = BigDecimal.ZERO;

    /**
     * 采购产品总金额占比（相对全部供货商）。
     */
    @ApiModelProperty("采购产品总金额占比（相对全部供货商）")
    private BigDecimal pdAmountProportion = BigDecimal.ZERO;

    /**
     * 平均采购单价。
     */
    @ApiModelProperty("平均采购单价")
    private BigDecimal averagePurchasePrice = BigDecimal.ZERO;


    /**
     * 采购订单本位币总额，主单金额仅累计一次。
     */
    @ApiModelProperty("采购订单本位币总额，主单金额仅累计一次")
    private BigDecimal purchaseOrderTotal;

    /**
     * 有效采购订单去重数量。
     */
    @ApiModelProperty("有效采购订单去重数量")
    private Long purchaseOrderCount;

    /**
     * 平均订单本位币金额，保留两位小数，无订单为 null。
     */
    @ApiModelProperty("平均订单本位币金额，保留两位小数，无订单为 null")
    private BigDecimal averageOrderAmount;

    /**
     * 销售售后服务单去重数量。
     */
    @ApiModelProperty("销售售后服务单去重数量")
    private Long salesAfterSalesOrderCount;

    /**
     * 采购产品编码归并后的种类数。
     */
    @ApiModelProperty("采购产品编码归并后的种类数")
    private Long purchaseProductKinds;

    /**
     * 采购询价单去重数量，不是报价产品行数。
     */
    @ApiModelProperty("采购询价单去重数量，不是报价产品行数")
    private Long inquiryProductFrequency;

    /**
     * 询价销售指导价合计，不乘产品数量。
     */
    @ApiModelProperty("询价销售指导价合计，不乘产品数量")
    private BigDecimal inquiryProductTotal;

    /**
     * 关联销售订单去重数量除以询价单数的百分数，允许超过100。
     */
    @ApiModelProperty("关联销售订单去重数量除以询价单数的百分数，允许超过100")
    private BigDecimal conversionRate;

    /**
     * 询价产品编码归并后的种类数。
     */
    @ApiModelProperty("询价产品编码归并后的种类数")
    private Long inquiryProductKinds;

    /**
     * 供应商售后单数占全部有权限售后单数的百分数。
     */
    @ApiModelProperty("供应商售后单数占全部有权限售后单数的百分数")
    private BigDecimal salesAfterSalesIssueRate;
}
