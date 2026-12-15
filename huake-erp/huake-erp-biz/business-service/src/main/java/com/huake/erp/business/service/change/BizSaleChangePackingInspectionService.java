package com.huake.erp.business.service.change;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProductSku;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.enums.WmsCheckStatusEnum;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import com.huake.erp.wms.service.WmsOutQualityInspectionProductService;
import com.huake.erp.wms.service.WmsOutQualityInspectionProductSkuService;
import com.huake.erp.wms.service.WmsOutQualityInspectionService;
import com.huake.erp.wms.service.WmsPackingBaseService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 销售变更时同步普通拣配关联的出库检验及拣配检验状态。
 *
 * @author 杨海生
 * @since 2026-11-27
 */
@Slf4j
@Service
public class BizSaleChangePackingInspectionService {

    @Resource
    private WmsOutQualityInspectionService inspectionService;
    @Resource
    private WmsOutQualityInspectionProductService productService;
    @Resource
    private WmsOutQualityInspectionProductSkuService skuService;
    @Resource
    private WmsPackingBaseService packingService;

    /**
     * 预校验已送检的归零明细，最终事务按同一目标删除并回写剩余检验结果。
     *
     * @param packings 保留的拣配单头
     * @param products 拣配单所有产品及变更后数量
     * @param removedProducts 本次归零的拣配产品行
     * @param removedSnapshots 保留产品下归零的拣配SKU快照
     * @param apply 是否在销售变更最终事务写入
     */
    public void synchronize(Map<Long, WmsPackingBase> packings, List<WmsPackingProduct> products, Set<Long> removedProducts,
                            Map<Long, Set<Long>> removedSnapshots, boolean apply) {
        if (removedProducts.isEmpty() && removedSnapshots.isEmpty()) {
            return;
        }
        log.debug("检查归零拣配明细的检验引用，apply={}，packingProductIds={}，skuProductIds={}",
                apply, removedProducts, removedSnapshots.keySet());
        // 1. 按拣配行定位归零商品，并读取同一检验链的原始批次行。
        Set<Long> packingIds = products.stream().filter(row -> removedProducts.contains(row.getPackingProductId())
                        || removedSnapshots.containsKey(row.getPackingProductId()))
                .map(WmsPackingProduct::getPackingId).collect(Collectors.toSet());
        List<WmsOutQualityInspectionProduct> sourceProducts = productService.list(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                .in(WmsOutQualityInspectionProduct::getSourceBillId, packingIds));
        if (sourceProducts.isEmpty()) {
            return;
        }
        Map<Long, WmsOutQualityInspection> inspections = inspectionService.listByIds(sourceProducts.stream()
                        .map(WmsOutQualityInspectionProduct::getInspectionId).distinct().toList()).stream()
                .filter(row -> !Objects.equals(row.getInspectionStatus(), BizOrderStatusEnum.CANCELLED.getValue()))
                .collect(Collectors.toMap(WmsOutQualityInspection::getInspectionId, Function.identity()));
        if (inspections.isEmpty()) {
            return;
        }
        List<WmsOutQualityInspectionProduct> inspectionProducts = productService.list(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                .in(WmsOutQualityInspectionProduct::getInspectionId, inspections.keySet()));
        if (inspectionProducts.isEmpty()) {
            return;
        }
        Map<Long, List<WmsOutQualityInspectionProductSku>> skus = skuService.list(new LambdaQueryWrapper<WmsOutQualityInspectionProductSku>()
                        .in(WmsOutQualityInspectionProductSku::getInspectionProductId, inspectionProducts.stream()
                                .map(WmsOutQualityInspectionProduct::getId).toList())).stream()
                .collect(Collectors.groupingBy(WmsOutQualityInspectionProductSku::getInspectionProductId));
        Set<Long> touched = inspectionProducts.stream().filter(row -> removedProducts.contains(row.getPackingProductId())
                        || skus.getOrDefault(row.getId(), List.of()).stream().anyMatch(sku -> sku.getSkuSnapshotId() != null && removedSnapshots
                                .getOrDefault(row.getPackingProductId(), Set.of()).contains(sku.getSkuSnapshotId())))
                .map(WmsOutQualityInspectionProduct::getInspectionId).collect(Collectors.toSet());
        if (touched.isEmpty()) {
            return;
        }
        Map<Long, List<WmsOutQualityInspectionProduct>> byInspection = inspectionProducts.stream()
                .collect(Collectors.groupingBy(WmsOutQualityInspectionProduct::getInspectionId));
        verifyMutable(inspections, byInspection, touched);
        // 2. 与拣配、报关和出库的本地写入一起提交，按实际保留的有效商品重新汇总。
        if (apply) {
            Set<Long> cancelled = applyInspectionRows(inspections, byInspection, skus, touched, removedProducts, removedSnapshots);
            Map<Long, WmsPackingBase> affected = packings.entrySet().stream().filter(entry -> packingIds.contains(entry.getKey()))
                    .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            refreshPackingStatus(affected, products, inspections, byInspection, skus, cancelled);
            log.info("已同步归零拣配产品关联的出库检验，packingIds={}，inspectionIds={}，cancelledIds={}", packingIds, touched, cancelled);
        }
    }

    /**
     * 避免在出库检验审批中改动依据，或者误删共享检验中的其他来源。
     */
    void verifyMutable(Map<Long, WmsOutQualityInspection> inspections,
                               Map<Long, List<WmsOutQualityInspectionProduct>> byInspection, Set<Long> touched) {
        for (Long id : touched) {
            WmsOutQualityInspection row = inspections.get(id);
            if (!Objects.equals(row.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                    || (!Objects.equals(row.getInspectionStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                        && !Objects.equals(row.getInspectionStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                    || Objects.equals(row.getFlowState(), PcsFlowStateEnum.PENDING.getCode())
                    || byInspection.get(id).stream().map(WmsOutQualityInspectionProduct::getSourceBillId).distinct().count() != 1) {
                throw new ServiceException(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
            }
        }
    }

    /**
     * 部分归零只删目标行，整张检验归零时作废并清零明细数量。
     */
    private Set<Long> applyInspectionRows(Map<Long, WmsOutQualityInspection> inspections,
                                          Map<Long, List<WmsOutQualityInspectionProduct>> byInspection,
                                          Map<Long, List<WmsOutQualityInspectionProductSku>> skus, Set<Long> touched,
                                          Set<Long> removedProducts, Map<Long, Set<Long>> removedSnapshots) {
        List<Long> deletedSkus = new ArrayList<>();
        List<Long> deletedProducts = new ArrayList<>();
        List<WmsOutQualityInspectionProduct> changedProducts = new ArrayList<>();
        List<WmsOutQualityInspection> changedHeads = new ArrayList<>();
        Set<Long> cancelled = new HashSet<>();
        for (Long id : touched) {
            List<WmsOutQualityInspectionProduct> rows = byInspection.get(id);
            List<WmsOutQualityInspectionProductSku> effective = new ArrayList<>();
            List<Long> skuDeletes = new ArrayList<>();
            List<Long> productDeletes = new ArrayList<>();
            List<WmsOutQualityInspectionProduct> productUpdates = new ArrayList<>();
            for (WmsOutQualityInspectionProduct row : rows) {
                boolean wholeProduct = removedProducts.contains(row.getPackingProductId());
                Set<Long> snapshots = removedSnapshots.getOrDefault(row.getPackingProductId(), Set.of());
                List<WmsOutQualityInspectionProductSku> old = skus.getOrDefault(row.getId(), List.of());
                List<WmsOutQualityInspectionProductSku> retained = wholeProduct ? List.of()
                        : old.stream().filter(sku -> sku.getSkuSnapshotId() == null || !snapshots.contains(sku.getSkuSnapshotId())).toList();
                List<WmsOutQualityInspectionProductSku> positive = retained.stream().filter(this::hasShipment).toList();
                effective.addAll(positive);
                if (wholeProduct || retained.size() < old.size()) {
                    if (positive.isEmpty()) {
                        productDeletes.add(row.getId());
                        old.stream().map(WmsOutQualityInspectionProductSku::getId).forEach(skuDeletes::add);
                        skus.remove(row.getId());
                    } else {
                        old.stream().filter(sku -> sku.getSkuSnapshotId() != null && snapshots.contains(sku.getSkuSnapshotId()))
                                .map(WmsOutQualityInspectionProductSku::getId).forEach(skuDeletes::add);
                        skus.put(row.getId(), retained);
                        WmsOutQualityInspectionProduct update = new WmsOutQualityInspectionProduct();
                        update.setId(row.getId());
                        update.setInspectionResult(WmsOutQualityInspectionService.summarizeRemainingInspectionResult(positive));
                        productUpdates.add(update);
                    }
                }
            }
            if (effective.isEmpty()) {
                cancelled.add(id);
                continue;
            }
            deletedSkus.addAll(skuDeletes);
            deletedProducts.addAll(productDeletes);
            changedProducts.addAll(productUpdates);
            WmsOutQualityInspection update = new WmsOutQualityInspection();
            update.setInspectionId(id);
            update.setInspectionResult(WmsOutQualityInspectionService.summarizeRemainingInspectionResult(effective));
            changedHeads.add(update);
        }
        if (!cancelled.isEmpty() && inspectionService.getBaseMapper().update(null, new LambdaUpdateWrapper<WmsOutQualityInspection>()
                .in(WmsOutQualityInspection::getInspectionId, cancelled)
                .in(WmsOutQualityInspection::getInspectionStatus, BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.COMPLETED.getValue())
                .and(query -> query.ne(WmsOutQualityInspection::getFlowState, PcsFlowStateEnum.PENDING.getCode()).or()
                        .isNull(WmsOutQualityInspection::getFlowState))
                .set(WmsOutQualityInspection::getInspectionStatus, BizOrderStatusEnum.CANCELLED.getValue())) != cancelled.size()) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        clearCancelledInspectionQuantities(cancelled);
        if ((!changedHeads.isEmpty() && !inspectionService.updateBatchById(changedHeads))
                || (!deletedSkus.isEmpty() && !skuService.removeByIds(deletedSkus))
                || (!deletedProducts.isEmpty() && !productService.removeByIds(deletedProducts))
                || (!changedProducts.isEmpty() && !productService.updateBatchById(changedProducts))) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        return cancelled;
    }

    /**
     * 在销售变更最终事务中清零本次作废检验单的批次数量，保留产品及批次行供追溯。
     *
     * @param inspectionIds 本次已写入作废状态的检验单ID
     */
    void clearCancelledInspectionQuantities(Collection<Long> inspectionIds) {
        if (inspectionIds.isEmpty()) {
            return;
        }
        List<Long> productIds = productService.list(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                        .select(WmsOutQualityInspectionProduct::getId)
                        .in(WmsOutQualityInspectionProduct::getInspectionId, inspectionIds)).stream()
                .map(WmsOutQualityInspectionProduct::getId).toList();
        if (productIds.isEmpty()) {
            return;
        }
        int updatedRows = skuService.getBaseMapper().update(null, new LambdaUpdateWrapper<WmsOutQualityInspectionProductSku>()
                .in(WmsOutQualityInspectionProductSku::getInspectionProductId, productIds)
                .set(WmsOutQualityInspectionProductSku::getOrderNum, BigDecimal.ZERO)
                .set(WmsOutQualityInspectionProductSku::getShipmentQuantityNum, BigDecimal.ZERO)
                .set(WmsOutQualityInspectionProductSku::getInspectionNum, BigDecimal.ZERO)
                .set(WmsOutQualityInspectionProductSku::getQualifiedNum, BigDecimal.ZERO)
                .set(WmsOutQualityInspectionProductSku::getUnqualifiedNum, BigDecimal.ZERO)
                .set(WmsOutQualityInspectionProductSku::getQualifiedRate, BigDecimal.ZERO));
        log.info("销售变更已清零作废出库检验单的批次数量，inspectionIds={}，updatedRows={}", inspectionIds, updatedRows);
    }

    /**
     * 仍有有效待检或复检时保持已送检；完成的合格量只读，避免重复累加。
     */
    private void refreshPackingStatus(Map<Long, WmsPackingBase> packings, List<WmsPackingProduct> products,
                                      Map<Long, WmsOutQualityInspection> inspections, Map<Long, List<WmsOutQualityInspectionProduct>> byInspection,
                                      Map<Long, List<WmsOutQualityInspectionProductSku>> skus, Set<Long> cancelled) {
        Set<Long> pending = new HashSet<>();
        Set<Long> completed = new HashSet<>();
        Set<Long> inspectedProducts = new HashSet<>();
        byInspection.forEach((id, rows) -> rows.forEach(row -> {
            Long packingId = row.getSourceBillId();
            if (cancelled.contains(id) || skus.getOrDefault(row.getId(), List.of()).stream().noneMatch(this::hasShipment)) {
                return;
            }
            if (Objects.equals(inspections.get(id).getInspectionStatus(), BizOrderStatusEnum.COMPLETED.getValue())) {
                completed.add(packingId);
                inspectedProducts.add(row.getPackingProductId());
            } else {
                pending.add(packingId);
            }
        }));
        Map<Long, List<WmsPackingProduct>> byPacking = products.stream().filter(row -> row.getNonDirectDeliveryNum() != null
                        && row.getNonDirectDeliveryNum().signum() > 0)
                .collect(Collectors.groupingBy(WmsPackingProduct::getPackingId));
        List<WmsPackingBase> updates = new ArrayList<>();
        for (WmsPackingBase packing : packings.values()) {
            Long packingId = packing.getPackingId();
            List<WmsPackingProduct> positive = byPacking.getOrDefault(packingId, List.of());
            if (positive.isEmpty() || pending.contains(packingId)
                    || !Objects.equals(packing.getCheckStatus(), WmsCheckStatusEnum.SUBMITTED_INSPECTION.getValue())) {
                continue;
            }
            List<WmsPackingProduct> required = positive.stream().filter(row -> !Objects.equals(row.getOutWarehouseType(),
                    WmsInspectionTypeEnum.FREE_INSPECTION.getValue())).toList();
            Integer status;
            if (required.isEmpty()) {
                status = completed.contains(packingId) ? WmsCheckStatusEnum.VERIFIED.getValue() : WmsCheckStatusEnum.EXEMPT_INSPECTION.getValue();
            } else if (!completed.contains(packingId)) {
                status = WmsCheckStatusEnum.UN_INSPECTION.getValue();
            } else if (required.stream().allMatch(row -> inspectedProducts.contains(row.getPackingProductId())
                    && row.getQualifiedNum() != null && row.getQualifiedNum().compareTo(row.getNonDirectDeliveryNum()) >= 0)) {
                status = WmsCheckStatusEnum.VERIFIED.getValue();
            } else {
                continue;
            }
            WmsPackingBase update = new WmsPackingBase();
            update.setPackingId(packingId);
            update.setCheckStatus(status);
            updates.add(update);
        }
        if (!updates.isEmpty() && !packingService.updateBatchById(updates)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
    }

    /**
     * 历史检验快照的缺省值沿用原检验口径，只排除明确归零的行。
     */
    private boolean hasShipment(WmsOutQualityInspectionProductSku row) {
        return row.getShipmentQuantityNum() == null || row.getShipmentQuantityNum().signum() != 0;
    }
}
