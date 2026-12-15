package com.huake.erp.business.service.change;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.internal.model.SaleChangeQuantityExecution;
import com.huake.erp.business.internal.model.SaleChangeShipmentPlan;
import com.huake.erp.business.util.MessageChangeUtil;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.wms.api.dto.AllocationCancelItemDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.PickCancelItemDto;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.entity.WmsOrderTrace;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import com.huake.erp.wms.service.PackingPickSagaService;
import com.huake.erp.wms.service.WmsDeclarationDocumentsService;
import com.huake.erp.wms.service.WmsOrderTraceService;
import com.huake.erp.wms.service.WmsOutQualityInspectionProductService;
import com.huake.erp.wms.service.WmsOutQualityInspectionService;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.WmsOutboundDeliveryProductService;
import com.huake.erp.wms.service.WmsOutboundDeliveryProductSkuService;
import com.huake.erp.wms.service.WmsPackingBaseService;
import com.huake.erp.wms.service.WmsPackingOperationLockService;
import com.huake.erp.wms.service.WmsPackingProductService;
import com.huake.erp.wms.service.WmsPackingProductSkuService;
import java.math.BigDecimal;
import java.util.ArrayList;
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
 * 在保留出运计划单时，收口全部发货数量归零且未实际出库的普通拣配及其独占子单。
 *
 * @author 杨海生
 * @since 2026-11-26
 */
@Slf4j
@Service
public class BizSaleChangeEmptyPackingService {

    private static final Integer PACKING_TYPE = BizSourceBillTypeEnum.PACKING_SHEET.getValue();
    private static final Integer CANCELLED = BizOrderStatusEnum.CANCELLED.getValue();

    @Resource
    private WmsPackingBaseService packingService;
    @Resource
    private WmsPackingProductService packingProductService;
    @Resource
    private WmsPackingProductSkuService packingSkuService;
    @Resource
    private WmsPackingOperationLockService packingLockService;
    @Resource
    private PackingPickSagaService packingPickSagaService;
    @Resource
    private WmsOutboundDeliveryBaseService outboundService;
    @Resource
    private WmsOutboundDeliveryProductService outboundProductService;
    @Resource
    private WmsOutboundDeliveryProductSkuService outboundSkuService;
    @Resource
    private WmsOutQualityInspectionProductService inspectionProductService;
    @Resource
    private WmsOutQualityInspectionService inspectionService;
    @Resource
    private BizSaleChangePackingInspectionService packingInspectionService;
    @Resource
    private WmsDeclarationDocumentsService declarationService;
    @Resource
    private WmsOrderTraceService traceService;

    /**
     * 冻结需要作废的普通拣配单ID，涉及不可自动收口的引用时，在登记库存任务前拒绝变更。
     *
     * @param plan 已计算的下游数量及整批重建计划
     * @param execution 本次销售变更的库存事实和差量动作
     * @param packings 变更涉及的拣配单头
     * @param products 参与计算的原拣配产品
     * @return 变更生效时应作废的普通拣配单ID
     */
    public List<Long> freeze(SaleChangeShipmentPlan plan, SaleChangeQuantityExecution execution,
                             Map<Long, WmsPackingBase> packings, Map<Long, WmsPackingProduct> products) {
        Set<Long> affected = plan.packingProducts().stream().filter(row -> isZero(row.getSendNum()))
                .map(row -> products.get(row.getPackingProductId()).getPackingId())
                .filter(id -> cancellableNormalPacking(packings.get(id)))
                .filter(id -> !plan.invoiceRebuilds().contains(packings.get(id).getSourceOrderId()))
                .collect(Collectors.toSet());
        if (affected.isEmpty()) {
            return List.of();
        }
        log.debug("核对本次归零的普通拣配候选，saleId={}，packingIds={}", execution.sale().getReservationBillId(), affected);
        // 1. 查询整张拣配所有产品及SKU，包含本次未修改的产品。
        List<WmsPackingProduct> allProducts = loadProducts(affected);
        Set<Long> zeroPackings = zeroPackings(allProducts, execution.sale().getReservationBillId(), plan);
        if (zeroPackings.isEmpty()) {
            return List.of();
        }
        // 2. 只冻结原库存差量足以收口、且下游可独立处理的单据。
        List<WmsOutboundDeliveryBase> outbounds = loadOutbounds(zeroPackings);
        checkInventory(zeroPackings, outbounds, execution);
        checkOutboundQuantities(outbounds, execution.sale().getReservationBillId(), plan);
        List<Long> approvals = plan.approvals().getOrDefault(BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(), List.of());
        checkReferences(zeroPackings, allProducts, outbounds, loadDocuments(zeroPackings), approvals);
        log.info("销售变更已冻结需作废的零量拣配包装单，saleId={}，packingIds={}", execution.sale().getReservationBillId(), zeroPackings);
        return zeroPackings.stream().sorted().toList();
    }

    /**
     * 原库存和成本步骤成功后，在销售变更的最后本地事务内收口冻结的拣配及其子单。
     *
     * @param execution 原销售数量变更方案
     * @param param 本次销售变更的通知上下文
     * @param messages 本地事务内保存的通知消息
     * @param sagaId 当前数量任务ID，直接完成时为空
     * @return 已作废的拣配单头，供上游刷新出运状态
     */
    public List<WmsPackingBase> apply(SaleChangeQuantityExecution execution, BizOrderChangeParamVo param,
                                      List<MessagePushParamVo> messages, Long sagaId) {
        List<Long> ids = execution.writes().shipment().packingCancellations();
        if (ids.isEmpty()) {
            return List.of();
        }
        log.debug("开始处理销售变更冻结的零量拣配，changeId={}，packingIds={}", param.getChangeId(), ids);
        // 1. 获取拣配操作锁后重读并核对状态、数量及下游引用。
        packingLockService.acquireAll(packingService.listByIds(ids));
        List<WmsPackingBase> packings = packingService.listByIds(ids);
        if (packings.size() != ids.size() || packings.stream().anyMatch(row -> !cancellableNormalPacking(row))
                || packingPickSagaService.isProcessing(ids, sagaId)) {
            throw new ServiceException(WmsErrorCode.PACKING_IS_BEING_OPERATED);
        }
        Set<Long> packingIds = new HashSet<>(ids);
        List<WmsPackingProduct> products = loadProducts(packingIds);
        if (!zeroPackings(products, execution.sale().getReservationBillId(), null).equals(packingIds)) {
            throw downstreamConflict();
        }
        List<WmsOutboundDeliveryBase> outbounds = loadOutbounds(packingIds);
        checkOutboundQuantities(outbounds, execution.sale().getReservationBillId(), null);
        List<WmsDeclarationDocumentsBase> documents = loadDocuments(packingIds);
        List<WmsOutQualityInspection> inspections = checkReferences(packingIds, products, outbounds, documents, List.of());

        // 2. 草稿退出有效列表，拣配与检验作废，检验数量同步归零。
        deleteOutboundDrafts(outbounds, param, messages);
        closeDeclarations(documents, param);
        cancelInspections(inspections);
        int changed = packingService.getBaseMapper().update(null, new LambdaUpdateWrapper<WmsPackingBase>()
                .eq(WmsPackingBase::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .in(WmsPackingBase::getPackingId, ids)
                .in(WmsPackingBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue(), BizOrderStatusEnum.COMPLETED.getValue())
                .and(query -> query.eq(WmsPackingBase::getIsFactoryDirect, false).or().isNull(WmsPackingBase::getIsFactoryDirect))
                .set(WmsPackingBase::getBillStatus, CANCELLED));
        if (changed != ids.size()) {
            throw downstreamConflict();
        }
        log.info("销售变更已作废归零的普通拣配及检验单，changeId={}，packingIds={}，inspectionCount={}",
                param.getChangeId(), ids, inspections.size());
        return packings;
    }

    private List<WmsPackingProduct> loadProducts(Set<Long> packingIds) {
        return packingProductService.list(new LambdaQueryWrapper<WmsPackingProduct>().in(WmsPackingProduct::getPackingId, packingIds));
    }

    /**
     * 按目标值覆盖本次调整的行，用原值核对其他行；合同订单数量不参与判断。
     */
    private Set<Long> zeroPackings(List<WmsPackingProduct> products, Long saleId, SaleChangeShipmentPlan plan) {
        if (products.isEmpty()) {
            return Set.of();
        }
        Map<Long, WmsPackingProduct> productTargets = plan == null ? Map.of()
                : index(plan.packingProducts(), WmsPackingProduct::getPackingProductId);
        Map<Long, WmsPackingProductSkuInfo> skuTargets = plan == null ? Map.of()
                : index(plan.packingSkus(), WmsPackingProductSkuInfo::getPackingProductSkuId);
        List<Long> productIds = products.stream().map(WmsPackingProduct::getPackingProductId).toList();
        Map<Long, List<WmsPackingProductSkuInfo>> skus = packingSkuService.getSukInfosByPackingProductIds(productIds).stream()
                .collect(Collectors.groupingBy(WmsPackingProductSkuInfo::getPackingProductId));
        return products.stream().collect(Collectors.groupingBy(WmsPackingProduct::getPackingId)).entrySet().stream()
                .filter(entry -> entry.getValue().stream().allMatch(old -> {
                    Long id = old.getPackingProductId();
                    WmsPackingProduct target = productTargets.getOrDefault(id, old);
                    List<WmsPackingProductSkuInfo> rows = skus.getOrDefault(id, List.of());
                    return Objects.equals(old.getSaleOrderId(), saleId) && !rows.isEmpty()
                            && isZero(old.getDirectDeliveryNum(), target.getSendNum(), target.getNonDirectDeliveryNum(),
                                    target.getPackingNum(), target.getQualifiedNum())
                            && rows.stream().allMatch(row -> {
                                WmsPackingProductSkuInfo targetSku = skuTargets.getOrDefault(row.getPackingProductSkuId(), row);
                                return isZero(row.getDirectDeliveryNum(), targetSku.getSendNum(), targetSku.getNonDirectDeliveryNum(),
                                        targetSku.getNormalQuantity(), targetSku.getGiveawayQuantity());
                            });
                })).map(Map.Entry::getKey).collect(Collectors.toSet());
    }

    /**
     * 核对WMS原记录逐条被差量覆盖。出运级共享分配由原数量规划按兄弟拣配需求处理。
     */
    private void checkInventory(Set<Long> ids, List<WmsOutboundDeliveryBase> outbounds, SaleChangeQuantityExecution execution) {
        Set<Long> outboundIds = outbounds.stream().map(WmsOutboundDeliveryBase::getBillId).collect(Collectors.toSet());
        Map<Long, BigDecimal> pickCancels = execution.actions().picks().stream().flatMap(row -> row.getCancelItems().stream())
                .collect(Collectors.toMap(PickCancelItemDto::getOriginalPickingRecordId, PickCancelItemDto::getCancelQuantity, BigDecimal::add));
        Map<Long, BigDecimal> allocationCancels = execution.actions().allocations().stream().flatMap(row -> row.getCancelItems().stream())
                .collect(Collectors.toMap(AllocationCancelItemDto::getAllocationDetailId, AllocationCancelItemDto::getCancelQuantity, BigDecimal::add));
        execution.facts().outbound().forEach(fact -> {
            if (belongsTo(fact.getExecutionBill(), BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue(), outboundIds)
                    && !isZero(fact.getOutboundQty())) {
                throw downstreamConflict();
            }
            ExecutionBillInfoDto allocation = fact.getAllocationExecutionBill() == null ? fact.getExecutionBill() : fact.getAllocationExecutionBill();
            if (belongsTo(allocation, PACKING_TYPE, ids) && (!isZero(fact.getOutboundQty())
                    || quantity(fact.getEffectiveAllocationQty()).compareTo(allocationCancels.getOrDefault(fact.getAllocationDetailId(),
                            BigDecimal.ZERO)) != 0)) {
                throw downstreamConflict();
            }
            if (fact.getPickingOrigins() != null && fact.getPickingOrigins().stream().anyMatch(origin ->
                    belongsTo(origin.getExecutionBill(), PACKING_TYPE, ids) && quantity(origin.getRemainingQuantity())
                            .compareTo(pickCancels.getOrDefault(origin.getOriginalPickingRecordId(), BigDecimal.ZERO)) != 0)) {
                throw downstreamConflict();
            }
        });
    }

    /**
     * 确认草稿出库的所有产品和SKU也归零，避免拣配缺少部分出库行时误删整张出库单。
     */
    private void checkOutboundQuantities(List<WmsOutboundDeliveryBase> outbounds, Long saleId, SaleChangeShipmentPlan plan) {
        if (outbounds.isEmpty()) {
            return;
        }
        List<Long> billIds = outbounds.stream().map(WmsOutboundDeliveryBase::getBillId).toList();
        List<WmsOutboundDeliveryProduct> products = outboundProductService.list(new LambdaQueryWrapper<WmsOutboundDeliveryProduct>()
                .in(WmsOutboundDeliveryProduct::getBillId, billIds));
        Set<Long> billsWithProducts = products.stream().map(WmsOutboundDeliveryProduct::getBillId).collect(Collectors.toSet());
        if (billsWithProducts.size() != billIds.size()) {
            throw downstreamConflict();
        }
        Map<Long, WmsOutboundDeliveryProduct> productTargets = plan == null ? Map.of()
                : index(plan.outboundProducts(), WmsOutboundDeliveryProduct::getOutboundDeliveryProductId);
        Map<Long, WmsOutboundDeliveryProductSku> skuTargets = plan == null ? Map.of()
                : index(plan.outboundSkus(), WmsOutboundDeliveryProductSku::getOutboundDeliveryProductSkuId);
        List<Long> productIds = products.stream().map(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId).toList();
        Map<Long, List<WmsOutboundDeliveryProductSku>> skus = outboundSkuService.selectSkuByProductIds(productIds).stream()
                .collect(Collectors.groupingBy(WmsOutboundDeliveryProductSku::getOutboundDeliveryProductId));
        if (products.stream().anyMatch(row -> {
            Long id = row.getOutboundDeliveryProductId();
            WmsOutboundDeliveryProduct target = productTargets.getOrDefault(id, row);
            List<WmsOutboundDeliveryProductSku> rows = skus.getOrDefault(id, List.of());
            return !Objects.equals(row.getSaleOrderId(), saleId) || !isZero(target.getSendNum(), target.getPackingNum()) || rows.isEmpty()
                    || rows.stream().map(sku -> skuTargets.getOrDefault(sku.getOutboundDeliveryProductSkuId(), sku))
                            .anyMatch(sku -> !isZero(sku.getNormalQuantity(), sku.getGiveawayQuantity()));
        })) {
            throw downstreamConflict();
        }
    }

    /**
     * 仅允许草稿或已列入撤审的出库、未打印的独立报关及没有跨来源引用的检验自动收口。
     */
    private List<WmsOutQualityInspection> checkReferences(Set<Long> ids, List<WmsPackingProduct> products,
                                                          List<WmsOutboundDeliveryBase> outbounds,
                                                          List<WmsDeclarationDocumentsBase> documents, List<Long> approvals) {
        List<Long> documentIds = documents.stream().map(WmsDeclarationDocumentsBase::getDocumentId).toList();
        if (outbounds.stream().anyMatch(row -> Boolean.TRUE.equals(row.getIsFactoryDirect())
                || !deletableOutbound(row, approvals))
                || documents.stream().anyMatch(row -> (!Objects.equals(row.getDocumentStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                            && !Objects.equals(row.getDocumentStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                        || Boolean.TRUE.equals(row.getIsMerged()) || Boolean.TRUE.equals(row.getProductMergedStatus())
                        || JHLongUtil.isNotNullOrZero(row.getParentId()) || (row.getPrintTimes() != null && row.getPrintTimes() > 0))
                || (!documentIds.isEmpty() && declarationService.count(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                        .in(WmsDeclarationDocumentsBase::getParentId, documentIds)) > 0)) {
            throw downstreamConflict();
        }
        List<WmsOutQualityInspection> inspections = loadInspections(ids, products);
        checkTraceReferences(ids, outbounds, documentIds, inspections);
        return inspections;
    }

    private boolean deletableOutbound(WmsOutboundDeliveryBase row, List<Long> approvals) {
        return (Objects.equals(row.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                    && Objects.equals(row.getApprovalStatus(), PcsFlowStateEnum.NONE_COMMIT.getCode()))
                || ((Objects.equals(row.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                        || Objects.equals(row.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue()))
                    && Objects.equals(row.getApprovalStatus(), PcsFlowStateEnum.PENDING.getCode())
                    && approvals.contains(row.getBillId()));
    }

    private List<WmsOutboundDeliveryBase> loadOutbounds(Set<Long> ids) {
        return outboundService.list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .eq(WmsOutboundDeliveryBase::getSourceBillType, PACKING_TYPE)
                .in(WmsOutboundDeliveryBase::getSourceBillId, ids)
                .ne(WmsOutboundDeliveryBase::getBillStatus, CANCELLED));
    }

    /**
     * 按普通拣配来源读取仍有效的报关单证。
     */
    private List<WmsDeclarationDocumentsBase> loadDocuments(Set<Long> ids) {
        return declarationService.list(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                .eq(WmsDeclarationDocumentsBase::getSourceOrderType, PACKING_TYPE)
                .in(WmsDeclarationDocumentsBase::getSourceOrderId, ids)
                .ne(WmsDeclarationDocumentsBase::getDocumentStatus, CANCELLED));
    }

    /**
     * 从源单及产品两种关联找到检验，任一有效检验包含其他来源时保留整张检验。
     */
    private List<WmsOutQualityInspection> loadInspections(Set<Long> ids, List<WmsPackingProduct> products) {
        Set<Long> productIds = products.stream().filter(row -> ids.contains(row.getPackingId()))
                .map(WmsPackingProduct::getPackingProductId).collect(Collectors.toSet());
        Set<Long> linked = inspectionProductService.list(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                .and(query -> query.in(WmsOutQualityInspectionProduct::getSourceBillId, ids)
                        .or(child -> child.in(WmsOutQualityInspectionProduct::getPackingProductId, productIds))))
                .stream().map(WmsOutQualityInspectionProduct::getInspectionId).collect(Collectors.toSet());
        if (linked.isEmpty()) {
            return List.of();
        }
        List<WmsOutQualityInspection> inspections = inspectionService.listByIds(linked);
        Set<Long> active = inspections.stream().filter(row -> !Objects.equals(row.getInspectionStatus(), CANCELLED))
                .map(WmsOutQualityInspection::getInspectionId).collect(Collectors.toSet());
        if (active.isEmpty()) {
            return List.of();
        }
        if (inspections.stream().anyMatch(row -> active.contains(row.getInspectionId())
                        && (Objects.equals(row.getFlowState(), PcsFlowStateEnum.PENDING.getCode())
                            || !Objects.equals(row.getSourceBillType(), PACKING_TYPE)))
                || inspectionProductService.list(new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                        .in(WmsOutQualityInspectionProduct::getInspectionId, active)).stream()
                        .anyMatch(row -> !ids.contains(row.getSourceBillId()) || !productIds.contains(row.getPackingProductId()))) {
            throw downstreamConflict();
        }
        return inspections;
    }

    /**
     * 避免删除或作废后仍有其他业务通过单据溯源引用这批单据。
     */
    private void checkTraceReferences(Set<Long> packingIds, List<WmsOutboundDeliveryBase> outbounds,
                                       List<Long> documentIds, List<WmsOutQualityInspection> inspections) {
        Set<Long> children = new HashSet<>(documentIds);
        outbounds.stream().map(WmsOutboundDeliveryBase::getBillId).forEach(children::add);
        inspections.stream().map(WmsOutQualityInspection::getInspectionId).forEach(children::add);
        Set<Long> sources = new HashSet<>(packingIds);
        sources.addAll(children);
        if (traceService.list(new LambdaQueryWrapper<WmsOrderTrace>()
                        .eq(WmsOrderTrace::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                        .in(WmsOrderTrace::getPreOrderId, sources)).stream()
                .anyMatch(row -> !children.contains(row.getOrderId()))) {
            throw downstreamConflict();
        }
    }

    private void deleteOutboundDrafts(List<WmsOutboundDeliveryBase> outbounds,
                                      BizOrderChangeParamVo param, List<MessagePushParamVo> messages) {
        if (!outbounds.isEmpty()) {
            outboundService.doDelete(outbounds.stream().map(WmsOutboundDeliveryBase::getBillId).toList());
            messages.addAll(MessageChangeUtil.getMessageDelPush(param, outbounds.stream().filter(row -> row.getPreparedBy() != null)
                            .collect(Collectors.groupingBy(WmsOutboundDeliveryBase::getPreparedBy)),
                    WmsOutboundDeliveryBase::getBillCode, BizSourceBillTypeEnum.OUTBOUND_SHEET));
        }
    }

    /**
     * 按当前状态和引用条件锁定报关单证，草稿复用原删除流程，已完成的独立报关只作废。
     */
    private void closeDeclarations(List<WmsDeclarationDocumentsBase> documents, BizOrderChangeParamVo param) {
        Map<Integer, List<WmsDeclarationDocumentsBase>> byStatus = documents.stream()
                .collect(Collectors.groupingBy(WmsDeclarationDocumentsBase::getDocumentStatus));
        for (var entry : byStatus.entrySet()) {
            List<Long> ids = entry.getValue().stream().map(WmsDeclarationDocumentsBase::getDocumentId).toList();
            if (declarationService.getBaseMapper().update(null, new LambdaUpdateWrapper<WmsDeclarationDocumentsBase>()
                    .eq(WmsDeclarationDocumentsBase::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                    .eq(WmsDeclarationDocumentsBase::getSourceOrderType, PACKING_TYPE)
                    .eq(WmsDeclarationDocumentsBase::getDocumentStatus, entry.getKey())
                    .in(WmsDeclarationDocumentsBase::getDocumentId, ids)
                    .and(query -> query.eq(WmsDeclarationDocumentsBase::getIsMerged, false).or().isNull(WmsDeclarationDocumentsBase::getIsMerged))
                    .and(query -> query.eq(WmsDeclarationDocumentsBase::getProductMergedStatus, false).or()
                            .isNull(WmsDeclarationDocumentsBase::getProductMergedStatus))
                    .and(query -> query.eq(WmsDeclarationDocumentsBase::getParentId, 0).or().isNull(WmsDeclarationDocumentsBase::getParentId))
                    .and(query -> query.le(WmsDeclarationDocumentsBase::getPrintTimes, 0).or().isNull(WmsDeclarationDocumentsBase::getPrintTimes))
                    .set(WmsDeclarationDocumentsBase::getDocumentStatus, CANCELLED)) != ids.size()) {
                throw downstreamConflict();
            }
            if (Objects.equals(entry.getKey(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
                declarationService.doDelete(new ArrayList<>(ids));
                param.getDeletedDocuments().addAll(entry.getValue());
            }
        }
    }

    /**
     * 作废本次归零拣配独占的检验单，并同步清零其批次数量。
     */
    private void cancelInspections(List<WmsOutQualityInspection> inspections) {
        List<Long> ids = inspections.stream().filter(row -> !Objects.equals(row.getInspectionStatus(), CANCELLED))
                .map(WmsOutQualityInspection::getInspectionId).toList();
        if (!ids.isEmpty() && inspectionService.getBaseMapper().update(null, new LambdaUpdateWrapper<WmsOutQualityInspection>()
                .eq(WmsOutQualityInspection::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .in(WmsOutQualityInspection::getInspectionId, ids)
                .ne(WmsOutQualityInspection::getInspectionStatus, CANCELLED)
                .and(query -> query.ne(WmsOutQualityInspection::getFlowState, PcsFlowStateEnum.PENDING.getCode()).or()
                        .isNull(WmsOutQualityInspection::getFlowState))
                .set(WmsOutQualityInspection::getInspectionStatus, CANCELLED)) != ids.size()) {
            throw downstreamConflict();
        }
        packingInspectionService.clearCancelledInspectionQuantities(ids);
    }

    private boolean cancellableNormalPacking(WmsPackingBase row) {
        return !Boolean.TRUE.equals(row.getIsFactoryDirect())
                && (Objects.equals(row.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                    || Objects.equals(row.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()));
    }

    private boolean belongsTo(ExecutionBillInfoDto bill, Integer billType, Set<Long> ids) {
        return bill != null && Objects.equals(bill.getExecutionBillType(), billType) && ids.contains(bill.getExecutionBillId());
    }

    private <T> Map<Long, T> index(List<T> rows, Function<T, Long> id) {
        return rows.stream().collect(Collectors.toMap(id, Function.identity()));
    }

    private boolean isZero(BigDecimal... values) {
        for (BigDecimal value : values) {
            if (quantity(value).signum() != 0) {
                return false;
            }
        }
        return true;
    }

    private BigDecimal quantity(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private ServiceException downstreamConflict() {
        return new ServiceException(OrderCancelErrorCode.ORDER_HAS_DOWNSTREAM_ORDER_FORBID_REVOKE);
    }
}
