package com.huake.erp.business.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * @author jiangzc
 * @since 2026-06-08
 */
@Getter
@Setter
@ApiModel("售后单产品SKU参数")
public class BizAfterSalesOrderProductSkuRespVo {

    @ApiModelProperty(value = "主键ID")
    private Long id;

    @ApiModelProperty(value = "售后单ID")
    private Long billId;

    @ApiModelProperty(value = "售后SPU产品行ID")
    private Long billProductSpuId;

    @ApiModelProperty(value = "SKU快照ID")
    private Long skuSnapshotId;

    @ApiModelProperty(value = "出运数量")
    private BigDecimal outSendNum;

    @ApiModelProperty(value = "待收款金额")
    private BigDecimal waitReceiveAmount;

    @ApiModelProperty(value = "售后类型ID")
    private Long afterSalesTypeId;

    @ApiModelProperty(value = "售后类型名称")
    private String afterSalesType;

    @ApiModelProperty(value = "售后类型编码")
    private String afterSalesCode;

    @ApiModelProperty(value = "售后原因ID")
    private Long afterSalesReasonId;

    @ApiModelProperty(value = "售后原因")
    private String afterSalesReason;

    @ApiModelProperty(value = "退货数量")
    private BigDecimal returnQuantity;

    @ApiModelProperty(value = "补发数量")
    private BigDecimal reissueQuantity;

    @ApiModelProperty(value = "排序")
    private Integer sort;

    // ===================== 以下是快照表字段 =====================
    @ApiModelProperty(value = "SKU产品ID")
    private Long skuPdId;

    @ApiModelProperty(value = "SKU编码")
    private String skuPdCode;

    @ApiModelProperty(value = "供应商ID")
    private Long supplierId;

    @ApiModelProperty(value = "供应商编码")
    private String supplierCode;

    @ApiModelProperty(value = "供应商名称")
    private String supplierName;

    @ApiModelProperty(value = "供应商类型")
    private Integer supplierType;

    @ApiModelProperty(value = "供应等级")
    private String supplyGrade;

    @ApiModelProperty(value = "补货规格")
    private String replenishSpecs;

    @ApiModelProperty(value = "制造商编号")
    private String manufacturerNo;

    @ApiModelProperty(value = "生产周期")
    private String productionCycle;

    @ApiModelProperty(value = "SKU备注")
    private String skuPdRemark;

}
