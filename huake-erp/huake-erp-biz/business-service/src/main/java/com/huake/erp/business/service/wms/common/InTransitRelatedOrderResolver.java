package com.huake.erp.business.service.wms.common;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.dao.BizDomesticOrderProductMapper;
import com.huake.erp.business.dao.BizExportOrderProductMapper;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSku;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.service.BizAfterSalesOrderProductSkuService;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.wms.api.dto.InTransitInventoryCreateItemDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.RelatedOrderInfoDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 在途记录关联销售/售后订单的公共解析器。
 *
 * <p>采购、生产、委外订单由供货计划生成时，上游销售侧单据（内销/出口/售后订单）
 * 已冻结在订单的 freeze_rel_order_* 字段上；本解析器把该身份连同匹配出的关联订单产品行
 * （内销/出口按 pdId 匹配 SPU 产品行，售后单按 skuPdId 匹配 biz_after_sales_order_product_sku
 * 明细行）映射为 WMS 在途报文的 relatedOrder，并按订单级口径解析源头销售订单
 * （售后关联单穿透取其源销售订单）回填明细的 originSourceBill。快照不完整、产品行匹配
 * 不唯一等数据异常时仅告警并跳过，不阻断单据提交；入库补占环节对关联订单仍有严格校验兜底。</p>
 *
 * @author 杨海生
 * @since 2026-09-01
 */
@Slf4j
@Service
public class InTransitRelatedOrderResolver {

    @Resource
    private BizDomesticOrderProductMapper domesticOrderProductMapper;
    @Resource
    private BizExportOrderProductMapper exportOrderProductMapper;
    @Resource
    private BizAfterSalesOrderProductSkuService afterSalesOrderProductSkuService;
    @Resource
    private BizAfterSalesOrderService bizAfterSalesOrderService;

    /**
     * 按采购单冻结的关联订单身份解析在途明细的 relatedOrder。
     *
     * <p>采购链路沿用单条明细解析口径，与既有调用方式保持一致。</p>
     *
     * @param item    在途明细项
     * @param order   采购订单
     * @param product 采购订单产品行
     */
    public void apply(InTransitInventoryCreateItemDto item, BizPurchaseOrderBase order,
                      BizPurchaseOrderProduct product) {
        applyResolvedBatch(List.of(item), order.getOrderId(), order.getFreezeRelOrderType(),
                order.getFreezeRelOrderId(), order.getFreezeRelOrderCode(), order.getFreezeRelCreateBy());
    }

    /**
     * 按生产订单冻结的关联订单身份批量解析在途明细的 relatedOrder。
     *
     * <p>必须在产品行循环外调用：内部按订单维度一次批量定位关联订单产品行，
     * 避免逐明细查询数据库。</p>
     *
     * @param items 在途明细项集合
     * @param order 生产订单
     */
    public void applyAll(List<InTransitInventoryCreateItemDto> items, BizProductionOrderBase order) {
        applyResolvedBatch(items, order.getId(), order.getFreezeRelOrderType(),
                order.getFreezeRelOrderId(), order.getFreezeRelOrderCode(), order.getFreezeRelCreateBy());
        // 冻结快照缺失或无法解析为销售订单时，回退生产订单冗余的销售四元组补源头单据，
        // 保证销售流转生成的生产订单在途流水源头仍为销售订单；relatedOrder 匹配不受回退影响。
        if (items == null || items.isEmpty()) {
            return;
        }
        boolean originMissing = items.stream().anyMatch(item -> item.getOriginSourceBill() == null);
        if (originMissing && SaleOriginSourceSupport.isSaleOrder(order.getSaleType())
                && JHLongUtil.isNotNullOrZero(order.getSaleId())) {
            OriginSourceBillInfoDto fallback = SaleOriginSourceSupport.of(
                    order.getSaleType(), order.getSaleId(), order.getSaleCode(), order.getSaleCreateBy());
            items.forEach(item -> item.setOriginSourceBill(fallback));
        }
    }

    /**
     * 按委外订单冻结的关联订单身份批量解析在途明细的 relatedOrder。
     *
     * <p>必须在产品行循环外调用：内部按订单维度一次批量定位关联订单产品行，
     * 避免逐明细查询数据库。</p>
     *
     * @param items 在途明细项集合
     * @param order 委外订单
     */
    public void applyAll(List<InTransitInventoryCreateItemDto> items, PmOutsourcingOrder order) {
        applyResolvedBatch(items, order.getOrderId(), order.getFreezeRelOrderType(),
                order.getFreezeRelOrderId(), order.getFreezeRelOrderCode(), order.getFreezeRelCreateBy());
    }

    /**
     * 解析采购单冻结关联订单的源头单据身份，供在途调整等只需要订单级源头口径的动作复用。
     *
     * <p>无冻结关联订单或快照不完整时返回 null，由 WMS 按业务单据兜底，
     * 口径与 {@link #apply(InTransitInventoryCreateItemDto, BizPurchaseOrderBase, BizPurchaseOrderProduct)} 一致。</p>
     *
     * @param order 采购订单
     * @return 源头单据身份；无关联订单快照时 null
     */
    public OriginSourceBillInfoDto resolveOrigin(BizPurchaseOrderBase order) {
        return resolveValidatedOrigin(order.getOrderId(), order.getFreezeRelOrderType(),
                order.getFreezeRelOrderId(), order.getFreezeRelOrderCode(), order.getFreezeRelCreateBy());
    }

    /**
     * 按订单冻结的关联订单快照批量解析并回填在途明细的 relatedOrder。
     *
     * <p>快照缺失（如手工备货）、快照不完整或某明细的关联订单产品行无法唯一定位时，
     * 对应明细仅告警并保持不关联，不阻断单据提交。</p>
     *
     * @param items                 在途明细项集合
     * @param sourceOrderId         来源订单 ID，仅用于告警定位
     * @param relatedOrderType      冻结的关联订单类型
     * @param relatedOrderId        冻结的关联订单 ID
     * @param relatedOrderCode      冻结的关联订单编码
     * @param relatedOrderCreatorId 冻结的关联订单制单人 ID
     */
    private void applyResolvedBatch(List<InTransitInventoryCreateItemDto> items, Long sourceOrderId,
                                    Integer relatedOrderType, Long relatedOrderId, String relatedOrderCode,
                                    Long relatedOrderCreatorId) {
        if (items == null || items.isEmpty()) {
            return;
        }
        // 源头单据为订单级口径，与明细产品行匹配解耦：解析成功即对全部明细透传，
        // 由 WMS 在途流水的源头单据字段落库；解析失败保持为空，WMS 按业务单据兜底。
        OriginSourceBillInfoDto originSourceBill = resolveValidatedOrigin(
                sourceOrderId, relatedOrderType, relatedOrderId, relatedOrderCode, relatedOrderCreatorId);
        if (originSourceBill == null) {
            // 无冻结关联订单或快照不完整，源头与 relatedOrder 一并保持不关联
            return;
        }
        items.forEach(item -> item.setOriginSourceBill(originSourceBill));
        // 一次批量定位全部明细的关联订单产品行，明细循环内仅做内存匹配；
        // 内销/出口订单产品行是 SPU 行，按产品(pdId)维度匹配；售后单明细已拆分为 SPU/SKU 两级新表，按 SKU(skuPdId)维度匹配 SKU 行
        boolean afterSalesRelated =
                Objects.equals(relatedOrderType, BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue());
        Map<Long, Long> lineIdByPdId = afterSalesRelated ? Map.of()
                : resolveLineIdByPdId(relatedOrderType, relatedOrderId,
                        items.stream().map(InTransitInventoryCreateItemDto::getPdId)
                                .distinct().collect(Collectors.toList()));
        Map<Long, Long> lineIdBySkuPdId = afterSalesRelated
                ? resolveAfterSalesLineIdBySkuPdId(relatedOrderId,
                        items.stream().map(InTransitInventoryCreateItemDto::getSkuPdId)
                                .distinct().collect(Collectors.toList()))
                : Map.of();
        for (InTransitInventoryCreateItemDto item : items) {
            Long lineId = afterSalesRelated ? lineIdBySkuPdId.get(item.getSkuPdId())
                    : lineIdByPdId.get(item.getPdId());
            if (lineId == null) {
                log.warn("在途关联订单产品行不存在或不唯一，跳过relatedOrder，sourceOrderId={}, relatedOrderType={}, relatedOrderId={}, pdId={}, skuPdId={}",
                        sourceOrderId, relatedOrderType, relatedOrderId, item.getPdId(), item.getSkuPdId());
                continue;
            }
            item.setRelatedOrder(toRelatedOrder(relatedOrderType, relatedOrderId, lineId,
                    relatedOrderCode, relatedOrderCreatorId));
        }
    }

    /**
     * 按冻结关联订单快照解析订单级源头单据身份。
     *
     * <p>无冻结关联订单（如手工备货单据）或快照不完整时仅告警并返回 null，不阻断调用方。</p>
     *
     * @param sourceOrderId         来源订单 ID，仅用于告警定位
     * @param relatedOrderType      冻结的关联订单类型
     * @param relatedOrderId        冻结的关联订单 ID
     * @param relatedOrderCode      冻结的关联订单编码
     * @param relatedOrderCreatorId 冻结的关联订单制单人 ID
     * @return 源头单据身份；无有效快照时 null
     */
    private OriginSourceBillInfoDto resolveValidatedOrigin(Long sourceOrderId, Integer relatedOrderType,
                                                            Long relatedOrderId, String relatedOrderCode,
                                                            Long relatedOrderCreatorId) {
        if (relatedOrderType == null || relatedOrderType <= 0 || !JHLongUtil.isNotNullOrZero(relatedOrderId)) {
            // 无冻结关联订单（如手工备货单据）时保持不关联
            return null;
        }
        if (relatedOrderCode == null || relatedOrderCode.isBlank()
                || !JHLongUtil.isNotNullOrZero(relatedOrderCreatorId)) {
            log.warn("在途关联订单快照不完整，跳过relatedOrder，sourceOrderId={}, relatedOrderType={}, relatedOrderId={}",
                    sourceOrderId, relatedOrderType, relatedOrderId);
            return null;
        }
        return resolveOriginSourceBill(relatedOrderType, relatedOrderId, relatedOrderCode, relatedOrderCreatorId);
    }

    /**
     * 按关联订单类型一次性解析全部 pdId 对应的唯一产品行 ID。
     *
     * <p>仅覆盖内销/出口销售订单（产品行为 SPU 行）；售后单走
     * {@link #resolveAfterSalesLineIdBySkuPdId(Long, List)} 的 SKU 维度匹配。</p>
     *
     * @param relatedOrderType 关联订单类型
     * @param relatedOrderId   关联订单 ID
     * @param pdIds            来源订单产品行的产品 ID 集合
     * @return pdId 到唯一产品行 ID 的映射；无法唯一定位的 pdId 不出现在映射中
     */
    private Map<Long, Long> resolveLineIdByPdId(Integer relatedOrderType, Long relatedOrderId, List<Long> pdIds) {
        if (pdIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<Long>> lineIdsByPdId = new HashMap<>();
        if (Objects.equals(relatedOrderType, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            List<BizDomesticOrderProduct> matched =
                    domesticOrderProductMapper.selectProductByOrderPdId(List.of(relatedOrderId), pdIds);
            matched.forEach(line -> lineIdsByPdId
                    .computeIfAbsent(line.getPdId(), key -> new ArrayList<>()).add(line.getId()));
        } else if (Objects.equals(relatedOrderType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            List<BizExportOrderProduct> matched =
                    exportOrderProductMapper.selectProductByOrderPdId(List.of(relatedOrderId), pdIds);
            matched.forEach(line -> lineIdsByPdId
                    .computeIfAbsent(line.getPdId(), key -> new ArrayList<>()).add(line.getId()));
        } else {
            return Map.of();
        }
        Map<Long, Long> uniqueLineIdByPdId = new HashMap<>();
        lineIdsByPdId.forEach((pdId, lineIds) -> {
            // 要求产品行唯一命中，非唯一的 pdId 不进入映射，由调用方跳过
            if (lineIds.size() == 1) {
                uniqueLineIdByPdId.put(pdId, lineIds.get(0));
            }
        });
        return uniqueLineIdByPdId;
    }

    /**
     * 按售后单 SKU 明细行解析 skuPdId 对应的唯一产品行 ID。
     *
     * <p>售后单产品明细 2026-06 起拆分为 SPU/SKU 两级新表（biz_after_sales_order_product_spu/_sku），
     * 旧合表 biz_after_sales_order_product 不再写入，按旧合表查询会永远匹配不到行导致 relatedOrder 整体丢失；
     * SKU 行冗余 sku_pd_id，直接按 SKU 维度匹配，行粒度与旧合表的 SKU 行一致。</p>
     *
     * @param relatedOrderId 售后单 ID
     * @param skuPdIds       来源订单产品行的 SKU 产品 ID 集合
     * @return skuPdId 到唯一 SKU 行 ID 的映射；无法唯一定位的 skuPdId 不出现在映射中
     */
    private Map<Long, Long> resolveAfterSalesLineIdBySkuPdId(Long relatedOrderId, List<Long> skuPdIds) {
        if (skuPdIds.isEmpty()) {
            return Map.of();
        }
        List<BizAfterSalesOrderProductSku> skuLines = afterSalesOrderProductSkuService.list(
                new LambdaQueryWrapper<BizAfterSalesOrderProductSku>()
                        .eq(BizAfterSalesOrderProductSku::getBillId, relatedOrderId)
                        .in(BizAfterSalesOrderProductSku::getSkuPdId, skuPdIds));
        Map<Long, List<Long>> lineIdsBySkuPdId = new HashMap<>();
        skuLines.forEach(line -> lineIdsBySkuPdId
                .computeIfAbsent(line.getSkuPdId(), key -> new ArrayList<>()).add(line.getId()));
        Map<Long, Long> uniqueLineIdBySkuPdId = new HashMap<>();
        lineIdsBySkuPdId.forEach((skuPdId, lineIds) -> {
            // 要求 SKU 行唯一命中，非唯一的 skuPdId 不进入映射，由调用方跳过
            if (lineIds.size() == 1) {
                uniqueLineIdBySkuPdId.put(skuPdId, lineIds.get(0));
            }
        });
        return uniqueLineIdBySkuPdId;
    }

    /**
     * 组装 WMS 在途报文的关联订单身份。
     */
    private RelatedOrderInfoDto toRelatedOrder(Integer relatedOrderType, Long relatedOrderId, Long lineId,
                                               String relatedOrderCode, Long relatedOrderCreatorId) {
        RelatedOrderInfoDto relatedOrder = new RelatedOrderInfoDto();
        relatedOrder.setRelatedOrderType(relatedOrderType);
        relatedOrder.setRelatedOrderId(relatedOrderId);
        relatedOrder.setRelatedOrderLineId(lineId);
        relatedOrder.setRelatedOrderCode(relatedOrderCode);
        relatedOrder.setRelatedOrderCreatorId(relatedOrderCreatorId);
        return relatedOrder;
    }

    /**
     * 解析订单冻结关联快照的源头销售订单身份，源头即关联销售订单（内销/出口）。
     *
     * <p>关联订单为销售订单时直接取冻结快照四元组；关联订单为售后服务单（补发链路）时
     * 穿透取售后单记录的源销售订单，且仅在内销/出口销售订单时视为有效源头；
     * 其余类型或解析失败返回 null，由调用方按业务单据兜底（源头回落为单据本身）。
     * 在途形成与采购入库确认（2026-09-18 接入）共用本口径，保证同链路流水源头一致。</p>
     *
     * @param relatedOrderType      冻结的关联订单类型
     * @param relatedOrderId        冻结的关联订单 ID
     * @param relatedOrderCode      冻结的关联订单编码
     * @param relatedOrderCreatorId 冻结的关联订单制单人 ID
     * @return 源头销售订单身份，无法解析时返回 null
     */
    public OriginSourceBillInfoDto resolveOriginSourceBill(Integer relatedOrderType, Long relatedOrderId,
                                                            String relatedOrderCode, Long relatedOrderCreatorId) {
        if (Objects.equals(relatedOrderType, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())
                || Objects.equals(relatedOrderType, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            return toOriginSourceBill(relatedOrderType, relatedOrderId, relatedOrderCode, relatedOrderCreatorId);
        }
        if (Objects.equals(relatedOrderType, BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            BizAfterSalesOrder afterSales = bizAfterSalesOrderService.getById(relatedOrderId);
            if (afterSales == null
                    || (!Objects.equals(afterSales.getSourceBillType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())
                    && !Objects.equals(afterSales.getSourceBillType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue()))) {
                return null;
            }
            return toOriginSourceBill(afterSales.getSourceBillType(), afterSales.getSourceBillId(),
                    afterSales.getSourceBillCode(), afterSales.getSourceCreateBy());
        }
        return null;
    }

    /**
     * 按源头单据四元组构建源头单据身份。
     *
     * @param type      源头单据类型
     * @param id        源头单据 ID
     * @param code      源头单据编号快照
     * @param creatorId 源头单据制单人 ID 快照
     * @return 源头单据身份
     */
    private OriginSourceBillInfoDto toOriginSourceBill(Integer type, Long id, String code, Long creatorId) {
        OriginSourceBillInfoDto originSourceBill = new OriginSourceBillInfoDto();
        originSourceBill.setOriginSourceBillType(type);
        originSourceBill.setOriginSourceBillId(id);
        originSourceBill.setOriginSourceBillCode(code);
        originSourceBill.setOriginSourceBillCreatorId(creatorId);
        return originSourceBill;
    }
}
