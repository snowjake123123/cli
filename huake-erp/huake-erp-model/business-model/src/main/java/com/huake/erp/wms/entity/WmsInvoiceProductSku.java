package com.huake.erp.wms.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 物流发货单-产品关联表
 *
 * @author heyangyang
 * @since 2026-04-21
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = false)
@TableName("wms_invoice_product_sku")
@ApiModel(value = "WmsInvoiceProductSku对象", description = "物流发货单-产品关联表")
public class WmsInvoiceProductSku extends BizCommonSkuSnapshotVo {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "invoice_product_sku_id", type = IdType.ASSIGN_ID)
    private Long invoiceProductSkuId;

    /**
     * 物流发货单产品id
     */
    @ApiModelProperty(value = "物流发货单产品id")
    private Long invoiceProductId;

    /**
     * 产品快照id
     */
    @ApiModelProperty(value = "产品快照id")
    private Long skuSnapshotId;

    /**
     * 备货方式 0-库存 1-采购 2-生产 5-委外
     */
    @ApiModelProperty(value = "备货方式 0-库存 1-采购 2-生产 5-委外")
    private Integer stockUp;

    /**
     * 订单数量
     */
    @ApiModelProperty(value = "订单数量")
    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private BigDecimal skuOrderNum;

    /**
     * 标品出库数量
     */
    @ApiModelProperty(value = "标品数量")
    private BigDecimal skuNormalQuantity;

    /**
     * 赠品出库数量
     */
    @ApiModelProperty(value = "赠品数量")
    private BigDecimal skuGiveawayQuantity;

    /**
     * 备货数量
     */
    @ApiModelProperty(value = "备货数量")
    private BigDecimal skuFreezeCount;

    @ApiModelProperty(value = "备货直发数量/冻结直发数量")
    private BigDecimal skuFreezeDirectDeliveryNum;

    @ApiModelProperty(value = "备货非直发数量/冻结非直发数量")
    private BigDecimal skuFreezeNonDirectDeliveryNum;

    /**
     * 已发数量
     */
    @ApiModelProperty(value = "已发数量")
    private BigDecimal skuSentCount;

    /**
     * 已发标品数量
     */
    @ApiModelProperty(value = "已发标品数量")
    private BigDecimal skuSentNormalQuantity;

    /**
     * 已发赠品数量
     */
    @ApiModelProperty(value = "已发赠品数量")
    private BigDecimal skuSentGiveawayQuantity;

    /**
     * 应发数量
     */
    @ApiModelProperty(value = "应发数量")
    private BigDecimal skuShouldBeCount;

    /**
     * 计划发货数量
     */
    @ApiModelProperty(value = "计划发货数量")
    private BigDecimal skuPlannedShipmentCount;

    /**
     * 工厂直发数量
     */
    @ApiModelProperty(value = "工厂直发数量")
    private BigDecimal directDeliveryNum;

    /**
     * 非工厂发货数量
     */
    @ApiModelProperty(value = "非工厂发货数量")
    private BigDecimal nonDirectDeliveryNum;

    /**
     * 本次发送标品数量
     */
    @ApiModelProperty(value = "本次发送标品数量")
    private BigDecimal normalQuantity;

    /**
     * 本次发送赠品数量
     */
    @ApiModelProperty(value = "本次发送赠品数量")
    private BigDecimal giveawayQuantity;

    /**
     * 金额
     */
    @ApiModelProperty(value = "金额")
    private BigDecimal amount;

    /**
     * 金额-本位币
     */
    @ApiModelProperty(value = "金额-本位币")
    private BigDecimal bcAmount;

    /**
     * 组织id
     */
    @ApiModelProperty(value = "组织id")
    private Long orgId;

    /**
     * 租户ID
     */
    @ApiModelProperty(value = "租户ID")
    private Long tenantId;

    @TableField(exist = false)
    private Long spuSnapshotId;

    @ApiModelProperty(value = "备货状态 0-未备货 1-部分备货 2-备货完成")
    @TableField(exist = false)
    private Integer stockStatus;

    public String getSkuStockUpKey() {
        // 备货方式必须精确区分，避免采购、生产、委外三个专项桶互相覆盖。
        return this.getSkuPdId() + "_" + (stockUp == null ? BizPdStockUpEnum.REPERTORY.getStockUp() : stockUp);
    }


}
