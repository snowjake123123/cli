package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * 出运计划单-产品关联表(WmsInvoiceProduct)
 *
 * @author wangkai
 * @since 2023-04-26
 */

@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName(value = "wms_invoice_product")
@ApiModel(value = "WmsInvoiceProduct", description = "出运计划单-产品关联表")
public class WmsInvoiceProduct extends BizCommonSpuSnapshotVo implements Serializable {
    @Serial
    private static final long serialVersionUID = 780519292076599725L;

    @TableId(value = "invoice_product_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(value = "id")
    private Long invoiceProductId;

    @ApiModelProperty(value = "发货单id")
    private Long invoiceId;

    @ApiModelProperty(value = "原发货单id")
    private Long sourceInvoiceId;

    @ApiModelProperty(value = "销售订单id")
    private Long saleId;

    @ApiModelProperty(value = "销售订单编号")
    private String saleCode;

    @ApiModelProperty(value = "销售订单类型")
    private Integer saleType;

    @ApiModelProperty("销售订单制单人")
    private Long salePreparedBy;

    /**
     * 源制单人名称
     */
    @ApiModelProperty("销售订单制单人")
    private String salePreparedName;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "单价")
    private BigDecimal price;

    @ApiModelProperty(value = "金额：单价 * 应发数量")
    private BigDecimal amount;

    @ApiModelProperty("金额-本位币")
    private BigDecimal bcAmount;

    @ApiModelProperty(value = "组织id")
    private Long orgId;


    @ApiModelProperty(value = "计划发货数量(spu) 勿去掉 提交成功之后往下游流转以及打印模板时需要")
    @TableField(exist = false)
    private BigDecimal plannedShipmentCount;

    @ApiModelProperty(value = "应发货数量(spu) 勿去掉 打印模板时需要")
    @TableField(exist = false)
    private BigDecimal shouldBeCount;

    @ApiModelProperty(name = "产品包装快照id")
    @TableField(exist = false)
    private Long packageSnapshotId;

    @ApiModelProperty(value = "产品包装主键id")
    @TableField(exist = false)
    private Long pdPackageId;

    @ApiModelProperty(value = "包装方式")
    @TableField(exist = false)
    private String packageModes;

    @ApiModelProperty(value = "包装方式英文")
    @TableField(exist = false)
    private String packageEnModes;

    @ApiModelProperty(value = "备货状态 0-未备货 1-部分备货 2-备货完成")
    @TableField(exist = false)
    private Integer stockStatus;

    @ApiModelProperty(value = "产品sku列表")
    @TableField(exist = false)
    private List<WmsInvoiceProductSku> skuList;

    public String sourceInvoiceIdPdId() {
        return sourceInvoiceId + "_" + super.getPdId();
    }

    public String saleIdsourceInvoiceId() {
        return saleId + "_" + sourceInvoiceId;
    }

}
