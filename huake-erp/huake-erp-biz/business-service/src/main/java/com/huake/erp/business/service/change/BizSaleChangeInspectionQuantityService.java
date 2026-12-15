package com.huake.erp.business.service.change;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.internal.model.SaleChangeQuantityExecution;
import com.huake.erp.business.internal.model.SaleChangeShipmentPlan;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.annotation.FieldType;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.model.system.entity.SysFieldChangeLog;
import com.huake.erp.system.service.SysFieldChangeLogService;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.api.dto.PickingOriginRespDto;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProductSku;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import com.huake.erp.wms.enums.WmsInQualityInspectionCycleEnum;
import com.huake.erp.wms.enums.WmsInspectionResultEnum;
import com.huake.erp.wms.enums.WmsInspectionTypeEnum;
import com.huake.erp.wms.service.WmsOutQualityInspectionProductService;
import com.huake.erp.wms.service.WmsOutQualityInspectionProductSkuService;
import com.huake.erp.wms.service.WmsOutQualityInspectionService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import javax.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

/**
 * 冻结销售减量后的普通出库检验数量，并在销售变更最终事务内更新检验明细及其留痕。
 *
 * @author 杨海生
 * @since 2026-11-27
 */
@Slf4j
@Service
public class BizSaleChangeInspectionQuantityService {

    @Resource
    private WmsOutQualityInspectionService inspectionService;
    @Resource
    private WmsOutQualityInspectionProductService productService;
    @Resource
    private WmsOutQualityInspectionProductSkuService skuService;
    @Resource
    private BizProductSkuSnapshotService skuSnapshotService;
    @Resource
    private BizSaleChangePackingInspectionService packingInspectionService;
    @Resource
    private SysFieldChangeLogService fieldChangeLogService;

    /**
     * 在登记库存动作前按拣配来源和SKU计算正量减量，只保存已核对的检验批次目标。
     *
     * @param plan 出运数量计划，提供原出运产品身份
     * @param packings 拣配单头
     * @param products 受影响的普通拣配产品
     * @param packingSkus 未出库产品对应的原拣配SKU
     * @param skuTargets 拣配SKU目标
     * @param execution 同批原WMS分配和撤配动作
     * @return 随销售变更任务保存的检验SKU目标
     */
    public List<WmsOutQualityInspectionProductSku> freeze(SaleChangeShipmentPlan plan, Map<Long, WmsPackingBase> packings,
            List<WmsPackingProduct> products, Map<Long, List<WmsPackingProductSkuInfo>> packingSkus,
            Map<Long, WmsPackingProductSkuInfo> skuTargets, SaleChangeQuantityExecution execution) {
        log.debug("检查普通拣配减量后的出库检验，saleId={}", execution.sale().getReservationBillId());
        // 1. 只读关联有正量减量的拣配产品，标品与赠品互换数量时不改检验。
        Map<Long, Map<Long, List<WmsPackingProductSkuInfo>>> reduced = positiveReductions(packingSkus, skuTargets);
        if (reduced.isEmpty()) {
            return List.of();
        }
        List<WmsOutQualityInspectionProduct> sourceRows = productService.list(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                .in(WmsOutQualityInspectionProduct::getPackingProductId, reduced.keySet()));
        if (sourceRows.isEmpty()) {
            return List.of();
        }
        Map<Long, WmsOutQualityInspection> inspections = inspectionService.listByIds(sourceRows.stream()
                        .map(WmsOutQualityInspectionProduct::getInspectionId).distinct().toList()).stream()
                .filter(row -> !Objects.equals(row.getInspectionStatus(), BizOrderStatusEnum.CANCELLED.getValue()))
                .collect(Collectors.toMap(WmsOutQualityInspection::getInspectionId, Function.identity()));
        if (inspections.isEmpty()) {
            return List.of();
        }
        Map<Long, List<WmsOutQualityInspectionProduct>> byInspection = inspectionProducts(inspections.keySet());
        Map<Long, List<WmsOutQualityInspectionProductSku>> inspectionSkus = inspectionSkus(byInspection);
        Map<Long, Long> skuBySnapshot = skuIdentities(inspectionSkus);
        Map<Long, WmsPackingProduct> byPackingProduct = products.stream()
                .collect(Collectors.toMap(WmsPackingProduct::getPackingProductId, Function.identity()));
        List<WmsOutQualityInspectionProductSku> targets = new ArrayList<>();
        Set<Long> touched = new HashSet<>();
        // 2. 以原商品行和SKU归组，批次保留量必须能按原分配及撤配核平。
        for (WmsOutQualityInspectionProduct source : sourceRows) {
            Long inspectionId = source.getInspectionId();
            WmsOutQualityInspection inspection = inspections.get(inspectionId);
            if (inspection == null) {
                continue;
            }
            Map<Long, List<WmsOutQualityInspectionProductSku>> bySku = inspectionSkus.getOrDefault(source.getId(), List.of()).stream()
                    .filter(row -> skuBySnapshot.containsKey(row.getSkuSnapshotId()))
                    .collect(Collectors.groupingBy(row -> skuBySnapshot.get(row.getSkuSnapshotId())));
            WmsPackingProduct product = byPackingProduct.get(source.getPackingProductId());
            for (var entry : reduced.get(source.getPackingProductId()).entrySet()) {
                List<WmsOutQualityInspectionProductSku> rows = bySku.getOrDefault(entry.getKey(), List.of());
                if (rows.isEmpty()) {
                    if (!isRetest(inspection)) {
                        throw blocked(inspection, "缺少原送检SKU明细");
                    }
                    continue;
                }
                if (!Objects.equals(source.getSourceBillId(), product.getPackingId())) {
                    throw blocked(inspection, "检验产品的源单与原拣配单不一致");
                }
                if (isRetest(inspection)) {
                    throw blocked(inspection, "受影响SKU存在复检");
                }
                if (completed(inspection) && !Objects.equals(source.getInspectionResult(), WmsInspectionResultEnum.ALL_QUALIFIED.getValue())) {
                    throw blocked(inspection, "原商品存在未通过检验的数量");
                }
                touched.add(inspectionId);
                BigDecimal shipment = shipment(entry.getValue(), skuTargets);
                BigDecimal order = entry.getValue().stream().map(row -> skuTargets.getOrDefault(row.getPackingProductSkuId(), row))
                        .map(WmsPackingProductSkuInfo::getSendNum).map(this::quantity).reduce(BigDecimal.ZERO, BigDecimal::add);
                Map<String, BigDecimal> batches;
                String unbatched = WmsOutQualityInspectionService.inspectionBatchKey(null, null);
                if (rows.size() == 1 && unbatched.equals(batchKey(rows.get(0)))) {
                    batches = Map.of(unbatched, shipment);
                } else {
                    WmsPackingBase packing = packings.get(product.getPackingId());
                    List<OutboundExecutionInventoryRespDto> facts = matchingAllocations(plan, execution, product, packing, entry.getKey());
                    if (!Objects.equals(packing.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue())
                            && facts.stream().map(OutboundExecutionInventoryRespDto::getUnpickedQty).map(this::quantity)
                                    .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(shipment(entry.getValue(), Map.of())) != 0) {
                        throw blocked(inspection, "原拣配量与未拣批次合计不一致");
                    }
                    Map<String, BigDecimal> retained = retainedBatches(facts, execution, packing, product.getPackingProductId(), inspection);
                    checkBatches(rows, retained, shipment, inspection);
                    batches = retained;
                }
                targets.addAll(quantityTargets(inspection, source, rows, batches, order.subtract(shipment)));
            }
        }
        packingInspectionService.verifyMutable(inspections, byInspection, touched);
        log.debug("已核对出库检验减量目标，inspectionIds={}，skuCount={}", touched, targets.size());
        return targets.stream().sorted(Comparator.comparing(WmsOutQualityInspectionProductSku::getId)).toList();
    }

    /**
     * 找出同一拣配产品下送检量正数减到正数的SKU组，使用变更前拣配行识别实际减量。
     */
    private Map<Long, Map<Long, List<WmsPackingProductSkuInfo>>> positiveReductions(Map<Long, List<WmsPackingProductSkuInfo>> packingSkus,
            Map<Long, WmsPackingProductSkuInfo> skuTargets) {
        Map<Long, Map<Long, List<WmsPackingProductSkuInfo>>> result = new HashMap<>();
        packingSkus.forEach((productId, rows) -> {
            Map<Long, List<WmsPackingProductSkuInfo>> bySku = rows.stream().collect(Collectors.groupingBy(WmsPackingProductSkuInfo::getSkuPdId));
            bySku.values().removeIf(group -> {
                BigDecimal target = shipment(group, skuTargets);
                return target.signum() <= 0 || target.compareTo(shipment(group, Map.of())) >= 0;
            });
            if (!bySku.isEmpty()) {
                result.put(productId, bySku);
            }
        });
        return result;
    }

    /**
     * 汇总送检口径的普通发货量，同SKU的不同标品或赠品快照合并计算。
     */
    private BigDecimal shipment(List<WmsPackingProductSkuInfo> rows, Map<Long, WmsPackingProductSkuInfo> targets) {
        return rows.stream().map(row -> targets.getOrDefault(row.getPackingProductSkuId(), row))
                .map(WmsPackingProductSkuInfo::getNonDirectDeliveryNum).map(this::quantity).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * 按原出运产品及销售原行限定普通仓分配，避免另一张拣配或同SKU的其他销售行参与抵扣。
     */
    private List<OutboundExecutionInventoryRespDto> matchingAllocations(SaleChangeShipmentPlan plan, SaleChangeQuantityExecution execution,
            WmsPackingProduct packingProduct, WmsPackingBase packing, Long skuId) {
        Long sourceLine = execution.saleLinesBySnapshot().get(packingProduct.getSpuSnapshotId());
        Set<Long> invoiceLines = plan.products().stream().filter(row -> Objects.equals(row.getSourceInvoiceId(), packing.getSourceOrderId())
                        && Objects.equals(row.getSpuSnapshotId(), packingProduct.getSpuSnapshotId()))
                .map(WmsInvoiceProduct::getInvoiceProductId).collect(Collectors.toSet());
        if (!JHLongUtil.isNotNullOrZero(sourceLine) || invoiceLines.size() != 1) {
            return List.of();
        }
        return execution.facts().outbound().stream().filter(row -> Objects.equals(row.getSourceLineId(), sourceLine)
                        && Objects.equals(row.getSkuPdId(), skuId) && Objects.equals(row.getWarehouseType(), 1)
                        && row.getAllocationExecutionBill() != null && invoiceLines.contains(row.getAllocationExecutionLineId())
                        && Objects.equals(row.getAllocationExecutionBill().getExecutionBillId(), packing.getSourceOrderId())
                        && Objects.equals(row.getAllocationExecutionBill().getExecutionBillType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue()))
                .toList();
    }

    /**
     * 有批次时只接受WMS撤配后能与拣配前后数量核平的归属，且保留的批次必须存在于原送检记录。
     */
    private Map<String, BigDecimal> retainedBatches(List<OutboundExecutionInventoryRespDto> facts, SaleChangeQuantityExecution execution,
            WmsPackingBase packing, Long packingProductId, WmsOutQualityInspection inspection) {
        boolean picked = Objects.equals(packing.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue());
        Map<Long, BigDecimal> cancelled = new HashMap<>();
        if (picked) {
            execution.actions().picks().forEach(request -> request.getCancelItems().forEach(item ->
                    cancelled.merge(item.getOriginalPickingRecordId(), item.getCancelQuantity(), BigDecimal::add)));
        } else {
            execution.actions().allocations().forEach(request -> request.getCancelItems().forEach(item ->
                    cancelled.merge(item.getAllocationDetailId(), item.getCancelQuantity(), BigDecimal::add)));
        }
        Map<String, BigDecimal> remaining = new HashMap<>();
        Set<Long> seen = new HashSet<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            if (!seen.add(fact.getAllocationDetailId())) {
                throw blocked(inspection, "原分配记录重复");
            }
            List<PickingOriginRespDto> origins = Objects.requireNonNullElse(fact.getPickingOrigins(), List.of());
            BigDecimal retained;
            if (picked) {
                // 已拣货的分配可能被多张拣配引用，按原拣货记录精确取本拣配行的批次数量。
                retained = origins.stream().filter(row -> row.getExecutionBill() != null
                                && Objects.equals(row.getExecutionBill().getExecutionBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                                && Objects.equals(row.getExecutionBill().getExecutionBillId(), packing.getPackingId())
                                && Objects.equals(row.getExecutionLineId(), packingProductId))
                        .map(row -> remainingQuantity(row.getPendingQuantity(), cancelled.get(row.getOriginalPickingRecordId()), inspection))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
            } else {
                if (quantity(fact.getPickedPendingQty()).signum() > 0) {
                    throw blocked(inspection, "未完成拣配的出运行存在已拣分配，无法确认批次归属");
                }
                retained = remainingQuantity(fact.getUnpickedQty(), cancelled.get(fact.getAllocationDetailId()), inspection);
            }
            if (retained.signum() > 0) {
                remaining.merge(WmsOutQualityInspectionService.inspectionBatchKey(fact.getSystemBatchNo(), fact.getExternalBatchNo()),
                        retained, BigDecimal::add);
            }
        }
        return remaining;
    }

    /**
     * 严格核对撤销前的可用量，禁止使用缺少待发数量的拣货归属。
     */
    private BigDecimal remainingQuantity(BigDecimal pending, BigDecimal cancelled, WmsOutQualityInspection inspection) {
        if (pending == null || pending.compareTo(quantity(cancelled)) < 0) {
            throw blocked(inspection, "原分配或拣货待发量无法核对本次撤销量");
        }
        return pending.subtract(quantity(cancelled));
    }

    /**
     * 保留批次必须能在原送检快照找到，批次合计必须等于本次拣配普通发货目标。
     */
    private void checkBatches(List<WmsOutQualityInspectionProductSku> rows, Map<String, BigDecimal> retained, BigDecimal target,
            WmsOutQualityInspection inspection) {
        Set<String> inspectionBatches = rows.stream().map(this::batchKey).collect(Collectors.toSet());
        BigDecimal total = retained.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        if (inspectionBatches.size() != rows.size() || total.compareTo(target) != 0 || !inspectionBatches.containsAll(retained.keySet())) {
            throw blocked(inspection, "检验批次与原分配及撤销后的数量不能核平");
        }
    }

    /**
     * 逐批次计算新的出运及检验数量，直发差额只计入一条保留行，避免重复汇总。
     */
    private List<WmsOutQualityInspectionProductSku> quantityTargets(WmsOutQualityInspection inspection, WmsOutQualityInspectionProduct product,
            List<WmsOutQualityInspectionProductSku> rows, Map<String, BigDecimal> batches, BigDecimal direct) {
        List<WmsOutQualityInspectionProductSku> targets = new ArrayList<>();
        if (direct.signum() < 0) {
            throw blocked(inspection, "拣配出运数量小于送检数量");
        }
        BigDecimal remainingDirect = direct;
        for (WmsOutQualityInspectionProductSku old : rows.stream().sorted(Comparator.comparing(WmsOutQualityInspectionProductSku::getId)).toList()) {
            BigDecimal shipment = batches.getOrDefault(batchKey(old), BigDecimal.ZERO);
            if (shipment.compareTo(quantity(old.getShipmentQuantityNum())) > 0) {
                throw blocked(inspection, "新批次送检量超过该批次原送检量");
            }
            BigDecimal order = shipment.signum() == 0 ? BigDecimal.ZERO : shipment.add(remainingDirect);
            if (shipment.signum() > 0) {
                remainingDirect = BigDecimal.ZERO;
            }
            if (shipment.signum() > 0 && shipment.compareTo(quantity(old.getShipmentQuantityNum())) == 0
                    && order.compareTo(quantity(old.getOrderNum())) == 0) {
                continue;
            }
            WmsOutQualityInspectionProductSku target = new WmsOutQualityInspectionProductSku();
            target.setId(old.getId());
            target.setInspectionProductId(product.getId());
            target.setOrderNum(order);
            target.setShipmentQuantityNum(shipment);
            if (shipment.compareTo(quantity(old.getShipmentQuantityNum())) != 0 || shipment.signum() == 0) {
                calculateResult(inspection, product, old, target);
            }
            targets.add(target);
        }
        return targets;
    }

    /**
     * 待检行重置本行的录入结果。已完成行只有原结论足以覆盖保留量时才允许缩减。
     */
    private void calculateResult(WmsOutQualityInspection inspection, WmsOutQualityInspectionProduct product,
            WmsOutQualityInspectionProductSku old, WmsOutQualityInspectionProductSku target) {
        BigDecimal shipment = target.getShipmentQuantityNum();
        boolean free = Objects.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.FREE_INSPECTION.getValue());
        boolean sample = Objects.equals(product.getOutWarehouseType(), WmsInspectionTypeEnum.PART_INSPECTION.getValue());
        BigDecimal required = WmsOutQualityInspectionService.calculateInspectionQuantity(
                product.getOutWarehouseType(), shipment, old.getProportion());
        boolean completed = completed(inspection);
        if (completed && !free && quantity(old.getShipmentQuantityNum()).signum() > 0) {
            BigDecimal examined = quantity(old.getInspectionNum());
            if (!Objects.equals(old.getInspectionResult(), WmsInspectionResultEnum.ALL_QUALIFIED.getValue())
                    || quantity(old.getUnqualifiedNum()).signum() != 0 || examined.compareTo(quantity(old.getQualifiedNum())) != 0
                    || (sample ? examined.compareTo(required) < 0 : examined.compareTo(quantity(old.getShipmentQuantityNum())) != 0)) {
                throw blocked(inspection, "原检验结果不能覆盖变更后的送检数量");
            }
            if (sample) {
                // 抽检结果仍能作为保留批次的依据；保留原实检量至多为当前送检量。
                required = examined.min(shipment);
            }
        }
        boolean passed = shipment.signum() > 0 && (free || completed);
        target.setInspectionNum(required);
        target.setQualifiedNum(passed ? required : BigDecimal.ZERO);
        target.setUnqualifiedNum(BigDecimal.ZERO);
        target.setQualifiedRate(passed ? BigDecimal.valueOf(100) : BigDecimal.ZERO);
        target.setUnqualifiedReason("");
        target.setInspectionResult(passed ? WmsInspectionResultEnum.ALL_QUALIFIED.getValue() : WmsInspectionResultEnum.UN_INSPECTION.getValue());
    }

    /**
     * 在销售变更最终事务保存冻结目标、原检验历史和产品及单头结果。
     *
     * @param targets 登记前已核对的检验批次数量
     * @param changeId 触发本次同步的销售变更单ID
     */
    public void apply(List<WmsOutQualityInspectionProductSku> targets, Long changeId) {
        if (targets.isEmpty()) {
            return;
        }
        log.debug("准备写入销售减量的检验批次，changeId={}，skuCount={}", changeId, targets.size());
        Set<Long> productIds = targets.stream().map(WmsOutQualityInspectionProductSku::getInspectionProductId).collect(Collectors.toSet());
        Set<Long> ids = productService.listByIds(productIds).stream().map(WmsOutQualityInspectionProduct::getInspectionId).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        Map<Long, WmsOutQualityInspection> inspections = inspectionService.listByIds(ids).stream()
                .collect(Collectors.toMap(WmsOutQualityInspection::getInspectionId, Function.identity()));
        Map<Long, List<WmsOutQualityInspectionProduct>> products = inspectionProducts(ids);
        if (!inspections.keySet().equals(ids) || !products.keySet().equals(ids)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        packingInspectionService.verifyMutable(inspections, products, ids);
        Map<Long, List<WmsOutQualityInspectionProductSku>> current = inspectionSkus(products);
        Map<Long, WmsOutQualityInspectionProductSku> oldSkus = current.values().stream().flatMap(List::stream)
                .collect(Collectors.toMap(WmsOutQualityInspectionProductSku::getId, Function.identity()));
        Map<Long, WmsOutQualityInspection> byProduct = new HashMap<>();
        products.forEach((id, rows) -> rows.forEach(row -> byProduct.put(row.getId(), inspections.get(id))));
        List<SysFieldChangeLog> history = new ArrayList<>();
        List<Long> removed = new ArrayList<>();
        List<WmsOutQualityInspectionProductSku> updates = new ArrayList<>();
        // 1. 先保存原审批结果的完整数量快照，再改变有效行。两者失败时一起回滚。
        for (WmsOutQualityInspectionProductSku target : targets) {
            WmsOutQualityInspectionProductSku old = oldSkus.get(target.getId());
            WmsOutQualityInspection inspection = byProduct.get(target.getInspectionProductId());
            if (old == null || inspection == null || !Objects.equals(old.getInspectionProductId(), target.getInspectionProductId())) {
                throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
            }
            boolean delete = target.getShipmentQuantityNum().signum() == 0;
            if (completed(inspection)) {
                history.add(history(inspection, old, target, changeId));
            }
            if (delete) {
                removed.add(target.getId());
            } else {
                updates.add(target);
            }
        }
        if ((!history.isEmpty() && !fieldChangeLogService.saveBatch(history)) || (!updates.isEmpty() && !skuService.updateBatchById(updates))
                || (!removed.isEmpty() && !skuService.removeByIds(removed))) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        // 2. 将仍有效的批次汇总回产品和单头，整行归零仍走现有归零流程。
        refreshResults(products, productIds);
        log.info("销售变更已同步出库检验正量减量，changeId={}，inspectionIds={}，updated={}，removed={}",
                changeId, ids, updates.size(), removed.size());
    }

    /**
     * 批量读取原始明细汇总，避免使用批次下钻关闭时的页面聚合行。
     */
    private void refreshResults(Map<Long, List<WmsOutQualityInspectionProduct>> products, Set<Long> productIds) {
        Map<Long, List<WmsOutQualityInspectionProductSku>> skus = inspectionSkus(products);
        List<WmsOutQualityInspectionProduct> productUpdates = new ArrayList<>();
        List<WmsOutQualityInspection> headUpdates = new ArrayList<>();
        products.forEach((id, rows) -> {
            List<WmsOutQualityInspectionProductSku> all = new ArrayList<>();
            for (WmsOutQualityInspectionProduct product : rows) {
                List<WmsOutQualityInspectionProductSku> active = skus.getOrDefault(product.getId(), List.of()).stream()
                        .filter(row -> row.getShipmentQuantityNum() == null || row.getShipmentQuantityNum().signum() > 0).toList();
                all.addAll(active);
                if (productIds.contains(product.getId())) {
                    WmsOutQualityInspectionProduct update = new WmsOutQualityInspectionProduct();
                    update.setId(product.getId());
                    update.setInspectionResult(WmsOutQualityInspectionService.summarizeRemainingInspectionResult(active));
                    productUpdates.add(update);
                }
            }
            WmsOutQualityInspection head = new WmsOutQualityInspection();
            head.setInspectionId(id);
            head.setInspectionResult(WmsOutQualityInspectionService.summarizeRemainingInspectionResult(all));
            headUpdates.add(head);
        });
        if (!productService.updateBatchById(productUpdates) || !inspectionService.updateBatchById(headUpdates)) {
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
    }

    /**
     * 按检验单归组产品，用于核对整单来源及汇总。
     */
    private Map<Long, List<WmsOutQualityInspectionProduct>> inspectionProducts(Set<Long> ids) {
        return productService.list(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                        .in(WmsOutQualityInspectionProduct::getInspectionId, ids)).stream()
                .collect(Collectors.groupingBy(WmsOutQualityInspectionProduct::getInspectionId));
    }

    /**
     * 按检验产品归组未经合并的原始批次行。
     */
    private Map<Long, List<WmsOutQualityInspectionProductSku>> inspectionSkus(Map<Long, List<WmsOutQualityInspectionProduct>> products) {
        List<Long> ids = products.values().stream().flatMap(List::stream).map(WmsOutQualityInspectionProduct::getId).toList();
        return ids.isEmpty() ? Map.of() : skuService.list(new LambdaQueryWrapper<WmsOutQualityInspectionProductSku>()
                        .in(WmsOutQualityInspectionProductSku::getInspectionProductId, ids)).stream()
                .collect(Collectors.groupingBy(WmsOutQualityInspectionProductSku::getInspectionProductId));
    }

    /**
     * 检验快照沿用送检时的代表SKU快照，归组时还原SKU身份以兼容拣配曾删除该快照引用的历史单。
     */
    private Map<Long, Long> skuIdentities(Map<Long, List<WmsOutQualityInspectionProductSku>> skus) {
        List<Long> ids = skus.values().stream().flatMap(List::stream).map(WmsOutQualityInspectionProductSku::getSkuSnapshotId)
                .filter(JHLongUtil::isNotNullOrZero).distinct().toList();
        return ids.isEmpty() ? Map.of() : skuSnapshotService.listByIds(ids).stream().filter(row -> JHLongUtil.isNotNullOrZero(row.getSkuPdId()))
                .collect(Collectors.toMap(BizProductSkuSnapshot::getSkuSnapshotId, BizProductSkuSnapshot::getSkuPdId));
    }

    /**
     * 以检验单及批次行定位已审批快照，并绑定触发变更单供追溯。
     */
    private SysFieldChangeLog history(WmsOutQualityInspection inspection, WmsOutQualityInspectionProductSku old,
            WmsOutQualityInspectionProductSku target, Long changeId) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        SysFieldChangeLog row = new SysFieldChangeLog().setEntityName(WmsOutQualityInspection.class.getSimpleName())
                .setEntityId(inspection.getInspectionId()).setDetailIdentifier(old.getId().toString())
                .setBatchId("sale-change-" + changeId + "-" + old.getId()).setActionType("UPDATE")
                .setActionTitle("action.outInspection.saleReduction").setActionTitleParams(changeId.toString())
                .setTraceId(MDC.get("traceId")).setOperatorId(simpleUser.getUserId()).setOperatorName(simpleUser.getRealName())
                .setTenantId(inspection.getTenantId()).setCreateTime(new Date());
        row.fillField("saleChangeInspectionSku", "检验批次快照", "field.outInspection.saleReductionSku", FieldType.STRING);
        row.setOldValue(JSON.toJSONString(old));
        // 冻结目标可能只更新出运数量；补齐历史新值中的只读字段和未更新的检验字段。
        Map<String, Object> after = JSON.parseObject(row.getOldValue());
        after.putAll(JSON.parseObject(JSON.toJSONString(target)));
        return row.setNewValue(JSON.toJSONString(after));
    }

    /**
     * 使用送检时相同的系统批次和外部批次组合。
     */
    private String batchKey(WmsOutQualityInspectionProductSku row) {
        return WmsOutQualityInspectionService.inspectionBatchKey(row.getSystemBatchNo(), row.getExternalBatchNo());
    }

    /**
     * 判断质检是否已审批通过。
     */
    private boolean completed(WmsOutQualityInspection inspection) {
        return Objects.equals(inspection.getInspectionStatus(), BizOrderStatusEnum.COMPLETED.getValue());
    }

    /**
     * 判断检验单是否由原检验单拆出复检。
     */
    private boolean isRetest(WmsOutQualityInspection inspection) {
        return Objects.equals(inspection.getInspectionType(), WmsInQualityInspectionCycleEnum.RE_INSPECTION.getValue());
    }

    /**
     * 历史未录入的数量按零计算。
     */
    private BigDecimal quantity(BigDecimal value) {
        return Objects.requireNonNullElse(value, BigDecimal.ZERO);
    }

    /**
     * 在库存操作前中止无法核对来源或保留结果的减量，日志记录具体原因。
     */
    private ServiceException blocked(WmsOutQualityInspection inspection, String reason) {
        log.warn("销售减量无法同步出库检验，inspectionId={}，reason={}", inspection.getInspectionId(), reason);
        return new ServiceException(WmsErrorCode.OUT_INSPECTION_SALE_REDUCTION_BLOCKED, inspection.getInspectionCode());
    }
}
