package com.huake.erp.business.entity.supply;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * 供货计划产品sku信息表
 *
 * @author heyangyang
 * @since 2026-04-21
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = false)
@TableName("biz_supply_plan_product_sku")
@ApiModel(value = "BizSupplyPlanProductSku对象", description = "供货计划产品sku信息表")
public class BizSupplyPlanProductSku extends BizCommonSkuSnapshotVo {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键id
     */
    @ApiModelProperty(value = "主键id")
    @TableId(value = "product_sku_id", type = IdType.ASSIGN_ID)
    private Long productSkuId;

    /**
     * sku快照ID
     */
    @ApiModelProperty(value = "sku快照ID")
    private Long skuSnapshotId;

    @TableField(exist = false)
    @ApiModelProperty("spu快照ID")
    private Long spuSnapshotId;

    /**
     * 产品id
     */
    @ApiModelProperty(value = "产品id")
    private Long productId;

    /**
     * 填充依据 0 新增 1 复购 2 询价 3 售后
     */
    @ApiModelProperty(value = "填充依据 0 新增 1 复购 2 询价 3 售后")
    private Integer fillBasis;

    /**
     * 备货方式;0-库存 1-采购 2-生产 5-委外
     */
    @ApiModelProperty(value = "备货方式;0-库存 1-采购 2-生产 5-委外")
    private Integer stockUp;

    /**
     * 标品数量
     */
    @ApiModelProperty(value = "标品数量")
    private BigDecimal skuNormalQuantity;

    /**
     * 赠品数量
     */
    @ApiModelProperty(value = "赠品数量")
    private BigDecimal skuGiveawayQuantity;

    /**
     * 读取 SKU 计划总数量（标品 + 赠品），空值按 0 处理。
     *
     * @return 计划总数量
     */
    public BigDecimal totalPlannedQuantity() {
        BigDecimal normal = skuNormalQuantity == null ? BigDecimal.ZERO : skuNormalQuantity;
        BigDecimal giveaway = skuGiveawayQuantity == null ? BigDecimal.ZERO : skuGiveawayQuantity;
        return normal.add(giveaway);
    }

    /**
     * 读取 SKU 已出库总数量（标品 + 赠品）。
     *
     * <p>release v5.20.0 起出库数量拆分为 normalOutboundQuantity 与 giveawayOutboundQuantity 两列，
     * 旧单一 outboundQuantity 字段已移除，此处提供合并口径读取，空值按 0 处理。</p>
     *
     * @return 已出库总数量
     */
    public BigDecimal totalOutboundQuantity() {
        BigDecimal normal = normalOutboundQuantity == null ? BigDecimal.ZERO : normalOutboundQuantity;
        BigDecimal giveaway = giveawayOutboundQuantity == null ? BigDecimal.ZERO : giveawayOutboundQuantity;
        return normal.add(giveaway);
    }

    /**
     * 入库数量
     */
    @ApiModelProperty(value = "入库数量")
    private BigDecimal receiptQuantity;

    /**
     * 出库数量
     */
    @ApiModelProperty(value = "标品出库数量")
    private BigDecimal normalOutboundQuantity;

    @ApiModelProperty(value = "赠品出库数量")
    private BigDecimal giveawayOutboundQuantity;

    @TableField(exist = false)
    private Integer skuIsEnabled = 1;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    @TableField(exist = false)
    @ApiModelProperty("可用库存")
    private BigDecimal availableStock;

    public String getSkuStockUp() {
        return getSkuPdId() + ":" + stockUp;
    }


}
