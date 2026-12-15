package com.huake.erp.business.vo.req.change;

import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.apache.commons.compress.utils.Lists;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 销售变更单更新数据调整
 *
 * @author heyangyang
 * @since 2026-05-25
 */

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BizSupplyStockDeductionContext implements Serializable {
    @Serial
    private static final long serialVersionUID = -8993009977452744127L;

    @ApiModelProperty("要删除的产品信息")
    private List<Long> removeProductIdList = Lists.newArrayList();

    @ApiModelProperty("要更新的产品信息")
    private List<BizSupplyPlanProduct> updateProductList = Lists.newArrayList();

    @ApiModelProperty("生产变更明细列表")
    private List<BizChangeOrderProductReqVo> productionDetailList = Lists.newArrayList();

    @ApiModelProperty("委外变更明细列表")
    private List<BizChangeOrderProductReqVo> outsourceDetailList = Lists.newArrayList();

    @ApiModelProperty("采购变更明细列表")
    private List<BizChangeOrderProductReqVo> purchaseDetailList = Lists.newArrayList();

    @ApiModelProperty("需要删除的sku列表")
    private List<BizSupplyPlanProductSku> removeProductSkuList = Lists.newArrayList();

    @ApiModelProperty("需要更新的sku列表")
    private List<BizSupplyPlanProductSku> updateProductSkuList = Lists.newArrayList();

    @ApiModelProperty("SKU承诺目标封顶映射：productSkuId -> 变更后目标数量（已入库超量部分不回写计划，仅封顶承诺目标）")
    private Map<Long, BigDecimal> skuCommitmentTargetMap = new HashMap<>();

}
