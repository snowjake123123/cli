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

import javax.validation.constraints.Size;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 出口订单产品信息
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@TableName("biz_export_order_product")
@ApiModel(value = "BizExportOrderProduct对象", description = "出口订单产品信息")
public class BizExportOrderProduct extends BizCommonSpuSnapshotVo {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "sku快照ID")
    private Long spuSnapshotId;

    /**
     * 订单id
     */
    @ApiModelProperty(value = "订单id")
    private Long exportOdId;

    /**
     * 单价
     */
    @ApiModelProperty(value = "单价")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal unitPrice;

    /**
     * 数量
     */
    @ApiModelProperty(value = "数量")
    @TableField(value = "quantity", updateStrategy = FieldStrategy.ALWAYS)
    @NoFormatBigDecimal
    private BigDecimal quantity;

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
     * 标品出库数量
     */
    @ApiModelProperty(value = "标品出库数量")
    @TableField("normal_outbound_quantity")
    private BigDecimal normalOutboundQuantity;

    /**
     * 赠品出库数量
     */
    @ApiModelProperty(value = "赠品出库数量")
    @TableField("giveaway_outbound_quantity")
    private BigDecimal giveawayOutboundQuantity;

    /**
     * 订单金额
     */
    @ApiModelProperty(value = "订单金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal orderAmount;

    @ApiModelProperty(value = "增值税率")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    @BigDecimalCustomize(scale = 2)
    private BigDecimal valueAddedTax;

    @ApiModelProperty(value = "税额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyTaxAmount;

    /**
     * 本字段目前未使用 是个坑 需注意！！！
     */
    @ApiModelProperty(value = "本位币金额")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyProductAmount;

    /**
     * 本位币订单金额
     */
    @ApiModelProperty(value = "本位币订单金额")
    @TableField(value = "base_currency_order_amount", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal baseCurrencyOrderAmount;

    /**
     * 币别名称
     */
    @ApiModelProperty(value = "币别名称")
    @Size(max = 100, message = "{Size.BizExportOrderProduct.currencyName}")
    private String currencyName;

    /**
     * 赠品数量
     */
    @ApiModelProperty(value = "赠品数量")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal giveawayCount;

    /**
     * 溢短比例
     */
    @ApiModelProperty(value = "溢短比例")
    @BigDecimalCustomize(scale = 2)
    private Integer overshortRatio;

    /**
     * 备货方式 0-库存 1-采购 2-生产
     */
    @ApiModelProperty(value = "备货方式 0-库存 1-采购 2-生产 3-库存+采购 4-库存+生产")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer stockUp;

    /**
     * 备注
     */
    @ApiModelProperty(value = "备注")
    @Size(max = 500, message = "{Size.BizExportOrderProduct.remark}")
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
     * 报价单失效日期
     */
    @ApiModelProperty(value = "报价单有效期")
    @TableField("quotation_validity")
    private Date quotationValidity;

    /**
     * 租户id
     */
    @ApiModelProperty(value = "租户id")
    private Long tenantId;
    /**
     * 供货商类型 0 :主供货商 1：相关供应商 2：生产厂家
     */
    @ApiModelProperty("供货商类型 0 :采购单位 1：生产单位 2:委外单位")
    private Integer supplierType;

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

    // ######################## 数据库不存在的字段  ########################

    /**
     * 可用库存
     */
    @ApiModelProperty(value = "可用库存")
    @TableField(exist = false)
    private BigDecimal availableStock;

    /**
     * 序号
     */
    @TableField(exist = false)
    private Integer number;

    @ApiModelProperty(name = "产品包装快照id")
    @TableField(value = "package_snapshot_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long packageSnapshotId;

    @ApiModelProperty("历史产品快照id")
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long historySpuSnapshotId;

    @ApiModelProperty("产品包装id")
    @TableField(exist = false)
    private Long pdPackageId;

    @ApiModelProperty(value = "包装方式")
    @TableField(exist = false)
    private String packageModes;

    @ApiModelProperty(value = "包装数量")
    @TableField(exist = false)
    private BigDecimal packageCount;

    @ApiModelProperty(value = "包装单位")
    @TableField(exist = false)
    private String packageUnit;

    @ApiModelProperty(value = "计量单位")
    @TableField(exist = false)
    private String meterUnitName;

    @ApiModelProperty(value = "净重")
    @TableField(exist = false)
    private BigDecimal netWeight;

    @ApiModelProperty(value = "净重单位")
    @TableField(exist = false)
    private String netWeightUnit;

    @ApiModelProperty(value = "毛重")
    @TableField(exist = false)
    private BigDecimal grossWeight;

    @ApiModelProperty(value = "毛重单位")
    @TableField(exist = false)
    private String grossWeightUnit;

    @ApiModelProperty(value = "包装净重")
    @TableField(exist = false)
    private BigDecimal packageNetWeight;

    @ApiModelProperty(value = "包装净重单位")
    @TableField(exist = false)
    private String packageNetWeightUnit;

    @ApiModelProperty(value = "包装毛重")
    @TableField(exist = false)
    private BigDecimal packageGrossWeight;
    /**
     * 海关编码
     */
    @ApiModelProperty(value = "海关编码")
    @TableField(exist = false)
    private String customsCode;

    @ApiModelProperty(value = "包装毛重单位")
    @TableField(exist = false)
    private String packageGrossWeightUnit;

    @ApiModelProperty(value = "长")
    @TableField(exist = false)
    private BigDecimal length;

    @ApiModelProperty(value = "宽")
    @TableField(exist = false)
    private BigDecimal width;

    @ApiModelProperty(value = "高")
    @TableField(exist = false)
    private BigDecimal height;

    @ApiModelProperty(value = "体积")
    @TableField(exist = false)
    private BigDecimal volume;

    @ApiModelProperty(value = "长度单位")
    @TableField(exist = false)
    private String lengthUnitName;

    @ApiModelProperty(value = "体积单位")
    @TableField(exist = false)
    private String volumeUnitName;
}
