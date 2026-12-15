package com.huake.erp.business.vo.resp;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.huake.erp.wms.vo.resp.WmsProductCommonBase;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 采购退货-产品信息
 *
 * @author wangkai
 * @since 2023-06-10
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel(value = "BizPurchaseReturnProductListVo", description = "采购退货-产品信息")
public class BizPurchaseReturnProductListVo extends WmsProductCommonBase {

    @Serial
    private static final long serialVersionUID = -14479646988159123L;

    @ApiModelProperty(value = "主键")
    private Long id;

    @ApiModelProperty(value = "单据ID")
    private Long billId;

    @ApiModelProperty(value = "单据类型 42-采购退货单")
    private Integer billType;

    @ApiModelProperty(value = "产品对应的采购订单ID")
    private Long purchaseId;

    @ApiModelProperty(value = "订单数量")
    private BigDecimal orderNum;

    @ApiModelProperty(value = "入库数量")
    private BigDecimal entryCount;

    @ApiModelProperty(value = "已退货数量", notes = "销售退货单/采购退货单/生产退货单 字段")
    private BigDecimal returnedCount;

    @ApiModelProperty(value = "退货数量", notes = "销售退货单/采购退货单/生产退货单 字段")
    private BigDecimal returnsCount;

    @ApiModelProperty(value = "退货原因 - 基础资料ID", notes = "销售退货单/采购退货单/生产退货单 字段")
    private Long returnReasonId;

    @ApiModelProperty(value = "退货原因", notes = "销售退货单/采购退货单/生产退货单 字段")
    private String returnReason;

    @ApiModelProperty(value = "备注")
    private String remark;

    @ApiModelProperty(value = "单价")
    @TableField(exist = false)
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "金额")
    @TableField(exist = false)
    private BigDecimal amount;

    @ApiModelProperty(value = "币别")
    @TableField(exist = false)
    private String currencyName;

    @ApiModelProperty(value = "销售订单编号")
    @TableField(exist = false)
    private String saleCode;

    @ApiModelProperty(value = "厂家货号")
    @TableField(exist = false)
    private String factoryNum;

    @ApiModelProperty(value = "交货周期（天）")
    @TableField(exist = false)
    private Integer cycle;

    @ApiModelProperty("spu快照ID")
    private Long spuSnapshotId;

    @ApiModelProperty("SKU快照ID")
    private Long skuSnapshotId;
    
    @ApiModelProperty(value = "标品入库数量")
    @TableField(value = "entry_norm_count", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal entryNormCount;
    
    @ApiModelProperty(value = "赠品入库数量")
    @TableField(value = "entry_gift_count", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal entryGiftCount;
    
    @ApiModelProperty(value = "次品入库数量")
    @TableField(value = "entry_inferior_count", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal entryInferiorCount;

    @ApiModelProperty(value = "标品已退货数量")
    @TableField(value = "returned_norm_count", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal returnedNormCount;
    
    @ApiModelProperty(value = "赠品已退货数量")
    @TableField(value = "returned_gift_count", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal returnedGiftCount;
    
    @ApiModelProperty(value = "次品已退货数量")
    @TableField(value = "returned_inferior_count", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal returnedInferiorCount;
    
    @ApiModelProperty(value = "标品退货数量")
    @TableField(value = "returns_norm_count", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal returnsNormCount;
    
    @ApiModelProperty(value = "赠品退货数量")
    @TableField(value = "returns_gift_count", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal returnsGiftCount;
    
    @ApiModelProperty(value = "次品退货数量")
    @TableField(value = "returns_inferior_count", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal returnsInferiorCount;
    
    @ApiModelProperty(value = "标品可退货数量")
    @TableField(exist = false)
    private BigDecimal canReturnsNormCount;
    
    @ApiModelProperty(value = "赠品可退货数量")
    @TableField(exist = false)
    private BigDecimal canReturnsGiftCount;
    
    @ApiModelProperty(value = "次品可退货数量")
    @TableField(exist = false)
    private BigDecimal canReturnsInferiorCount;
}

