package com.huake.erp.business.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import com.huake.erp.model.base.annotation.BigDecimalCustomize;
import com.huake.erp.print.annotation.NoFormatBigDecimal;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 内销订单产品信息实体类
 *
 * @author jiangzc
 * @since 2023-03-03
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("内销订单产品信息实体类")
@TableName("biz_domestic_order_product")
public class BizDomesticOrderProduct extends BizCommonSpuSnapshotVo {

    @Serial
    private static final long serialVersionUID = -4440584888810642134L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty(name = "主键id")
    private Long id;
    /**
     * 出口订单id
     */
    @ApiModelProperty(name = "订单id")
    private Long orderId;

    /**
     * 单价
     */
    @ApiModelProperty(name = "单价")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal unitPrice;
    /**
     * 数量
     */
    @ApiModelProperty(name = "数量")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private BigDecimal count;

    /**
     * 库存数量
     */
    @ApiModelProperty(value = "库存数量")
    @TableField("inventory_quantity")
    private BigDecimal inventoryQuantity;

    /**
     * 待补充数量(待采购/待生产)
     */
    @ApiModelProperty(value = "待补充数量(待采购/待生产)")
    @TableField("replenishment_quantity")
    private BigDecimal replenishmentQuantity;

    /**
     * 入库数量
     */
    @ApiModelProperty(value = "入库数量")
    @TableField("receipt_quantity")
    private BigDecimal receiptQuantity;
    /**
     * 订单金额
     */
    @ApiModelProperty(name = "订单金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "增值税率")
    @BigDecimalCustomize(scale = 2)
    private BigDecimal valueAddedTax;

    @ApiModelProperty(value = "税额")
    private BigDecimal baseCurrencyTaxAmount;

    @ApiModelProperty(value = "产品本位币金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyProductAmount;

    /**
     * 溢短比例
     */
    @ApiModelProperty(name = "溢短比例")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer overShortRatio;
    /**
     * 可用库存
     */
    @ApiModelProperty(name = "可用库存")
    private BigDecimal availableStock;
    /**
     * 备货方式;0-库存 1-采购 2-生产
     */
    @ApiModelProperty(name = "备货方式", notes = "0-库存 1-采购 2-生产")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer stockUp;
    /**
     * 标品出库数量
     */
    @ApiModelProperty(name = "标品出库数量")
    private BigDecimal normalOutboundQuantity;

    /**
     * 赠品出库数量
     */
    @ApiModelProperty(name = "赠品出库数量")
    private BigDecimal giveawayOutboundQuantity;

    /**
     * 赠品数量
     */
    @ApiModelProperty(value = "赠品数量")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private BigDecimal giveawayCount;
    /**
     * 备注
     */
    @ApiModelProperty(name = "备注")
    private String remark;

    /**
     * 报价单id
     */
    @ApiModelProperty(value = "报价单id")
    @TableField("quotation_id")
    private Long quotationId;

    /**
     * 报价单编号
     */
    @ApiModelProperty(value = "报价单编号")
    @TableField("quotation_code")
    private String quotationCode;
    /**
     * 租户id
     */
    @ApiModelProperty(name = "租户id")
    private Long tenantId;
    /**
     * 供货商类型 0 :主供货商 1：相关供应商 2：生产厂家
     */
    @ApiModelProperty("供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer supplierType;

    /**
     * 赠品数量
     */
    @ApiModelProperty(value = "开票数量")
    private BigDecimal invoicingNum;

    /**
     * 赠品数量
     */
    @ApiModelProperty(value = "赠品开票数量")
    private BigDecimal giveawayInvoicingNum;

    /**
     * 新续类型(1：新客新签  2：老客新签  3.老客复购)
     */
    @ApiModelProperty(name = "新续类型", notes = "新续类型(1：新客新签  2：老客新签  3.老客复购)")
    private Integer continuationType;

    /**
     * 产品类型
     *
     * @see SalesOrderProductTypeEnum
     */
    @ApiModelProperty("产品类型：0-标准品、1-赠品")
    private Integer productType;

    @ApiModelProperty(value = "币别名称")
    @TableField(exist = false)
    private String currencyType;

    @ApiModelProperty(name = "产品包装快照id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long packageSnapshotId;

    @ApiModelProperty("历史产品快照id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long historySpuSnapshotId;
}
