package com.huake.erp.business.vo.req.supply;

import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.vo.req.pd.snapshot.BizCommonSkuSnapshotVo;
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
 * 供货计划单产品SPU信息  临时迁移数据用
 *
 * @author xiaokang
 * @since 2026-04-25
 */
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@ApiModel("供货计划产品信息表")
public class BizSupplyPlanProductTempVo extends BizCommonSkuSnapshotVo {
    @Serial
    private static final long serialVersionUID = 249082886038276626L;

    @NotNull(message = "{NotNull.BizSupplyPlanProduct.id}")
    @ApiModelProperty("主键id")
    private Long id;

    @ApiModelProperty("供货计划单id")
    private Long supplyPlanId;

    @ApiModelProperty("订单数量")
    private BigDecimal pdCount;

    @ApiModelProperty("单价")
    private BigDecimal unitPrice;

    @ApiModelProperty("备货方式")
    private Integer stockUp;

    @ApiModelProperty(value = "锁定数量", hidden = true)
    private BigDecimal lockQuantity;

    @ApiModelProperty(value = "待补充数量(待采购/待生产)", hidden = true)
    private BigDecimal replenishmentQuantity;

    @ApiModelProperty(value = "可用库存", hidden = true)
    private BigDecimal availableStock;

    @ApiModelProperty("产品SKU列表")
    private List<BizSupplyPlanProductSku> skuList;

}
