package com.huake.erp.business.entity.supply;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSpuSnapshotVo;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.math.BigDecimal;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-04
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName("biz_supply_plan_product")
@ApiModel("供货计划产品信息表")
public class BizSupplyPlanProduct extends BizCommonSpuSnapshotVo {
    @Serial
    private static final long serialVersionUID = 249082886038276626L;

    @NotNull(message = "{NotNull.BizSupplyPlanProduct.productId}", groups = UpdateGroup.class)
    @TableId(value = "product_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("产品id")
    private Long productId;

    @TableField("supply_plan_id")
    @ApiModelProperty("供货计划单id")
    private Long supplyPlanId;

    @TableField("normal_quantity")
    @ApiModelProperty("标品数量")
    private BigDecimal normalQuantity;

    @TableField("giveaway_quantity")
    @ApiModelProperty("赠品数量")
    private BigDecimal giveawayQuantity;

    @TableField("sent_normal_quantity")
    @ApiModelProperty("已发货标品数量")
    private BigDecimal sentNormalQuantity;

    @TableField("sent_giveaway_quantity")
    @ApiModelProperty("已发货赠品数量")
    private BigDecimal sentGiveawayQuantity;

    @TableField(value = "remain_normal_quantity", insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    @ApiModelProperty("应发标品数量")
    private BigDecimal remainNormalQuantity;

    @TableField(value = "remain_giveaway_quantity", insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    @ApiModelProperty("应发赠品数量")
    private BigDecimal remainGiveawayQuantity;

    @TableField("unit_price")
    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

    @ApiModelProperty(value = "入库数量")
    private BigDecimal receiptQuantity;

    @ApiModelProperty(value = "出库数量")
    private BigDecimal normalOutboundQuantity;

    @ApiModelProperty(value = "赠品出库数量")
    private BigDecimal giveawayOutboundQuantity;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    private Long tenantId;

    @TableField(exist = false)
    @ApiModelProperty("产品SKU列表")
    private List<BizSupplyPlanProductSku> skuList;

    /**
     * 销售总量：标品数量与赠品数量之和，空值按 0 处理。
     *
     * @return 销售订单总数量
     */
    public BigDecimal totalSaleQuantity() {
        BigDecimal normal = normalQuantity == null ? BigDecimal.ZERO : normalQuantity;
        BigDecimal giveaway = giveawayQuantity == null ? BigDecimal.ZERO : giveawayQuantity;
        return normal.add(giveaway);
    }

}
