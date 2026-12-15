package com.huake.erp.business.service.wms.common;

import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.wms.api.dto.InTransitInventoryCreateItemDto;
import com.huake.erp.wms.api.dto.SupplyPlanInfoDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 在途记录关联供货计划的公共解析器。
 *
 * <p>按 skuPdId + 备货方式在供货计划 SKU 明细中唯一定位计划行，回填在途的供货计划
 * 关联与计划关联占用量。采购变更新增行的 SKU 可以不在来源供货计划内（多条计划 SKU
 * 行也无法唯一定位），此类行仅告警并保持不关联供货计划，linkedSupplyPlanQuantity
 * 维持调用方默认值 0，不阻断单据提交，口径与 {@link InTransitRelatedOrderResolver}
 * 一致；入库需补占环节对供货计划映射仍有严格校验兜底。</p>
 *
 * @author kimi0614
 * @since 2026-08-07
 */
@Slf4j
@Service
public class InTransitSupplyPlanResolver {

    @Resource
    private BizSupplyPlanService supplyPlanService;
    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;

    /**
     * 为在途明细回填供货计划关联与计划关联占用量。
     *
     * <p>计划 SKU 行无法唯一定位时跳过关联并告警，明细保持无供货计划身份。</p>
     *
     * @param item         在途明细项
     * @param supplyPlanId 来源供货计划 ID
     * @param stockUp      备货方式（如采购 1），与计划 SKU 行的备货方式精确匹配
     */
    public void apply(InTransitInventoryCreateItemDto item, Long supplyPlanId, Integer stockUp) {
        if (supplyPlanId == null || supplyPlanId <= 0) {
            return;
        }
        BizSupplyPlanBase supplyPlan = supplyPlanService.getById(supplyPlanId);
        if (supplyPlan == null) {
            throw new ServiceException(new ErrorCodeModel(500, "供货计划单不存在"));
        }
        BizSupplyPlanProductSku supplyPlanSku = findUniqueSku(supplyPlanId, item.getSkuPdId(), stockUp);
        if (supplyPlanSku == null) {
            // 采购变更新增行等场景 SKU 不在计划内：保持不关联（计划关联占用量维持默认 0），不阻断单据提交
            return;
        }
        item.setSupplyPlan(toSupplyPlanInfo(supplyPlan, supplyPlanSku));
        item.setLinkedSupplyPlanQuantity(linkedQuantity(item.getFormedQuantity(), supplyPlanSku));
    }

    /**
     * 在供货计划 SKU 明细中按 skuPdId + 备货方式唯一定位计划行。
     *
     * @param supplyPlanId 供货计划 ID
     * @param skuPdId      在途明细的 SKU 产品 ID
     * @param stockUp      备货方式
     * @return 唯一命中的计划 SKU 行；不存在或不唯一时 null（调用方跳过关联）
     */
    private BizSupplyPlanProductSku findUniqueSku(Long supplyPlanId, Long skuPdId, Integer stockUp) {
        List<BizSupplyPlanProduct> products = supplyPlanProductService.getProductBySupplyPlanId(supplyPlanId);
        List<BizSupplyPlanProductSku> matchedSkus = products.stream()
                .flatMap(product -> product.getSkuList() == null
                        ? Collections.<BizSupplyPlanProductSku>emptyList().stream() : product.getSkuList().stream())
                .filter(sku -> skuPdId.equals(sku.getSkuPdId()) && stockUp.equals(sku.getStockUp()))
                .collect(Collectors.toList());
        if (matchedSkus.size() != 1) {
            log.warn("供货计划SKU映射不存在或不唯一，在途保持不关联供货计划，supplyPlanId={}, skuPdId={}, stockUp={}, matchedCount={}",
                    supplyPlanId, skuPdId, stockUp, matchedSkus.size());
            return null;
        }
        return matchedSkus.get(0);
    }

    /**
     * 组装在途明细的供货计划身份。
     */
    private SupplyPlanInfoDto toSupplyPlanInfo(BizSupplyPlanBase supplyPlan, BizSupplyPlanProductSku supplyPlanSku) {
        SupplyPlanInfoDto result = new SupplyPlanInfoDto();
        result.setSupplyPlanId(supplyPlan.getId());
        result.setSupplyPlanProductId(supplyPlanSku.getProductId());
        result.setSupplyPlanCode(supplyPlan.getCode());
        result.setSupplyPlanCreatorId(supplyPlan.getPreparedBy());
        return result;
    }

    /**
     * 计划关联占用量 = 形成量与计划剩余量的较小值。
     */
    private BigDecimal linkedQuantity(BigDecimal formedQuantity, BizSupplyPlanProductSku supplyPlanSku) {
        // 总量口径：优先旧模型 pdCount，release v5.20.0 改传标品+赠品数量时退化为两者之和
        BigDecimal plannedQuantity = supplyPlanSku.totalPlannedQuantity();
        BigDecimal receiptQuantity = zeroIfNull(supplyPlanSku.getReceiptQuantity());
        BigDecimal remainingQuantity = plannedQuantity.subtract(receiptQuantity).max(BigDecimal.ZERO);
        return formedQuantity.min(remainingQuantity);
    }

    private BigDecimal zeroIfNull(BigDecimal quantity) {
        return quantity == null ? BigDecimal.ZERO : quantity;
    }
}
