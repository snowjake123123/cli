package com.huake.erp.business.service.change;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.dao.BizSaleChangeQuantityMapper;
import com.huake.erp.business.entity.BizFactoryInvoiceOrder;
import com.huake.erp.business.entity.BizOrderTransPlan;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.enums.BizOrderRelateTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPackingStatusEnum;
import com.huake.erp.business.service.BizPurchaseQueryService;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.internal.model.SaleChangeQuantityExecution;
import com.huake.erp.business.internal.model.SaleChangeQuantityTarget;
import com.huake.erp.business.internal.model.SaleChangeShipmentPlan;
import com.huake.erp.business.internal.model.SaleChangeSupplyFacts;
import com.huake.erp.business.service.BizOrderTransPlanService;
import com.huake.erp.business.service.supply.BizSupplyPlanProcessService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.util.MessageChangeUtil;
import com.huake.erp.business.vo.req.change.BizSaleChangeReqVo;
import com.huake.erp.business.vo.req.purchase.BizOrderChangeParamVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.message.vo.MessagePushParamVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.workflow.util.process.ProcessOperation;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.entity.WmsPackingProductSkuInfo;
import com.huake.erp.wms.entity.WmsOutQualityInspection;
import com.huake.erp.wms.entity.WmsOutQualityInspectionProduct;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsBase;
import com.huake.erp.wms.enums.WmsCheckStatusEnum;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.wms.service.InvoiceOutboundQuantityRecordService;
import com.huake.erp.wms.service.InvoiceOutboundSagaService;
import com.huake.erp.wms.service.WmsPackingProductSkuService;
import com.huake.erp.wms.service.WmsOutQualityInspectionService;
import com.huake.erp.wms.service.WmsOutQualityInspectionProductService;
import com.huake.erp.wms.service.WmsDeclarationDocumentsService;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryProductSku;
import com.huake.erp.wms.service.WmsPackingBaseService;
import com.huake.erp.wms.service.WmsPackingProductService;
import com.huake.erp.wms.service.WmsOutboundDeliveryBaseService;
import com.huake.erp.wms.service.WmsOutboundDeliveryLockService;
import com.huake.erp.wms.service.WmsOutboundDeliveryProductService;
import com.huake.erp.wms.service.WmsOutboundDeliveryProductSkuService;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.service.WmsInvoiceProductService;
import com.huake.erp.wms.service.WmsInvoiceProductSkuService;
import com.huake.erp.wms.service.WmsInvoiceService;
import com.huake.erp.wms.service.change.WmsPackingChangeService;
import com.huake.erp.wms.service.change.WmsDeclarationDocumentsChangeService;
import com.huake.erp.business.service.BizAutoGenerationOrderService;
import java.math.BigDecimal;
import java.util.ArrayList;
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
import org.springframework.stereotype.Service;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 在销售变更的最后一次业务事务中，更新出运数量及各张拆分单的价格和金额；库存成本根据WMS返回结果另行结转。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class BizSaleChangeDownstreamService {

    @Resource
    private BizPurchaseQueryService purchaseService;
    @Resource
    private WmsPackingBaseService packingService;
    @Resource
    private WmsPackingProductService packingProductService;
    @Resource
    private WmsPackingProductSkuService packingSkuService;
    @Resource
    private WmsOutQualityInspectionService inspectionService;
    @Resource
    private WmsOutQualityInspectionProductService inspectionProductService;
    @Resource
    private WmsDeclarationDocumentsService declarationService;
    @Resource
    private WmsOutboundDeliveryBaseService outboundService;
    @Resource
    private WmsOutboundDeliveryProductService outboundProductService;
    @Resource
    private WmsOutboundDeliveryProductSkuService outboundSkuService;
    @Resource
    private WmsOutboundDeliveryLockService outboundLockService;
    @Resource
    private InvoiceOutboundSagaService outboundSagaService;
    @Resource
    private BizSaleChangeSupplyFactService supplyService;
    @Resource
    private BizSaleChangeShipmentService shipmentService;
    @Resource
    private BizSaleChangePackingQuantityService packingQuantityService;
    @Resource
    private BizSaleChangeEmptyPackingService emptyPackingService;
    @Resource
    private BizSaleChangeQuantityMapper quantityMapper;
    @Resource
    private BizSupplyPlanProductService planProductService;
    @Resource
    private BizSupplyPlanService planService;
    @Resource
    private BizSupplyPlanProcessService planProcessService;
    @Resource
    private WmsInvoiceService invoiceService;
    @Resource
    private InvoiceOutboundQuantityRecordService outboundQuantityRecords;
    @Resource
    private WmsPackingChangeService packingChangeService;
    @Resource
    private WmsDeclarationDocumentsChangeService declarationChangeService;
    @Resource
    private BizAutoGenerationOrderService autoGenerationService;
    @Resource
    private BizOrderTransPlanService transPlanService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private WmsInvoiceProductService invoiceProductService;
    @Resource
    private WmsInvoiceProductSkuService invoiceSkuService;

    /**
     * 按审批时保存的方案更新数量；仅改金额时不登记库存操作，并清理没有剩余需求的草稿。
     *
     * @param diff 服务端计算的完整销售合同差异
     * @param execution 审批时保存的数量执行方案，纯金额变更时为空
     * @param param 本次变更消息使用的销售及变更单信息
     * @param sagaId 当前销售数量变更任务ID，直接在本地事务完成时为空
     * @return 随最终业务事务一起保存的通知消息
     */
    public List<MessagePushParamVo> apply(BizSaleChangeReqVo diff, SaleChangeQuantityExecution execution,
                                         BizOrderChangeParamVo param, Long sagaId) {
        log.debug("开始更新销售变更相关的供货、出运和金额数据，changeId={}，quantityChange={}", param.getChangeId(), execution != null);
        Map<Long, BigDecimal> prices = prices(diff);
        boolean export = Objects.equals(diff.getSaleOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        Long currencyId = export ? diff.getExportChangeReqVo().getExportOrderBase().getCurrencyId()
                : diff.getDomesticChangeReqVo().getDomesticOrderBase().getCurrencyTypeId();
        String currency = export ? diff.getExportChangeReqVo().getExportOrderBase().getCurrencyName()
                : diff.getDomesticChangeReqVo().getDomesticOrderBase().getCurrencyType();
        SaleChangeSupplyFacts supply = supplyService.load(diff.getSaleOrderType(), diff.getSaleOrderId());
        // 1. 供货计划没有保存销售金额的字段，只更新单价和币别，不修改本批标品、赠品及已入库、已出库数量。
        updatePlans(supply, prices, currencyId, currency);
        SaleChangeShipmentPlan shipment = amountPlan(diff);
        List<Long> zeroOutboundSkuIds = List.of();
        List<Long> affectedOutboundIds = List.of();
        if (execution != null) {
            SaleChangeShipmentPlan quantityPlan = execution.writes().shipment();
            List<WmsOutboundDeliveryProductSku> zeroOutboundSkus = quantityPlan.outboundSkus().stream()
                    .filter(this::zeroOutboundSku).toList();
            zeroOutboundSkuIds = zeroOutboundSkus.stream().map(WmsOutboundDeliveryProductSku::getOutboundDeliveryProductSkuId).toList();
            affectedOutboundIds = lockOutboundsForZeroCleanup(zeroOutboundSkus, diff.getSaleOrderId());
            applyQuantity(quantityPlan);
            packingQuantityService.apply(quantityPlan, param);
        }
        // 2. 单据总金额汇总全部产品；只修改本次受影响产品的数量。
        updateAmounts(shipment, execution == null ? List.of() : execution.writes().shipment().skuTargets(),
                prices, currencyId, currency);
        List<MessagePushParamVo> messages = new ArrayList<>();
        List<WmsPackingBase> cancelledPackings = List.of();
        // 执行中出运单的运输方案会随旧单删除，重建前先取值。
        List<BizOrderTransPlan> executingTransport = execution != null && !execution.writes().shipment().invoiceRebuilds().isEmpty()
                ? transPlanService.getExecutingInvoiceTransportForRebuild(diff.getSaleOrderId(), diff.getSaleOrderType())
                : List.of();
        Long rebuiltInvoiceId = execution == null ? null : rebuildInvoices(execution, param, sagaId, messages);
        if (execution != null) {
            cancelledPackings = emptyPackingService.apply(execution, param, messages, sagaId);
            List<WmsOutboundDeliveryBase> removedOutbounds =
                    cleanupZeroOutboundLines(affectedOutboundIds, zeroOutboundSkuIds, diff.getSaleOrderId());
            messages.addAll(MessageChangeUtil.getMessageDelPush(param, removedOutbounds.stream()
                            .filter(row -> row.getPreparedBy() != null).collect(Collectors.groupingBy(WmsOutboundDeliveryBase::getPreparedBy)),
                    WmsOutboundDeliveryBase::getBillCode, BizSourceBillTypeEnum.OUTBOUND_SHEET));
        }
        // 出运计划单删除重建后重新查询，发送通知和清理空单时不再引用已删除的单据。
        if (execution != null) {
            autoGenerationService.refreshInvoiceOrderQuantitiesForSaleChange(diff.getSaleOrderId());
            refreshChildOrderQuantities(execution);
        }
        shipment = amountPlan(diff);
        // 其他没有剩余需求的草稿继续按原规则清理。
        List<BizSupplyPlanBase> removedPlans = removeEmptyPlanDrafts(supply);
        List<WmsInvoiceProduct> currentProducts = shipment.invoices().isEmpty() ? List.of()
                : invoiceProductService.queryByOrderIdsForRebuild(
                shipment.invoices().stream().map(WmsInvoiceBase::getInvoiceId).toList());
        Set<Long> emptyExecutions = emptyExecutionInvoices(execution, shipment, currentProducts);
        List<WmsPackingBase> removedPackings = removeEmptyPackings(execution, emptyExecutions, sagaId);
        List<WmsPackingBase> inactivePackings = new ArrayList<>(removedPackings);
        inactivePackings.addAll(cancelledPackings);
        refreshDirectOnlyInvoices(shipment.invoices(), currentProducts, inactivePackings);
        List<WmsInvoiceBase> removedInvoices = removeEmptyInvoiceDrafts(diff, shipment, currentProducts, emptyExecutions);
        // 3. 保留的混合出运计划可能在本次变更中转为已完成，状态写回后再为仍保留的新单继承运输方案。
        if (JHLongUtil.isNotNullOrZero(rebuiltInvoiceId)
                && removedInvoices.stream().noneMatch(row -> rebuiltInvoiceId.equals(row.getInvoiceId()))) {
            transPlanService.inheritInvoiceTransportForRebuild(rebuiltInvoiceId, executingTransport);
        }
        messages.addAll(MessageChangeUtil.getMessageChangePush(param, supply.plans().stream()
                        .filter(row -> row.getPreparedBy() != null && !removedPlans.contains(row))
                        .collect(Collectors.groupingBy(BizSupplyPlanBase::getPreparedBy)),
                BizSupplyPlanBase::getId, BizSupplyPlanBase::getCode, BizSupplyPlanBase::getPreparedBy, BizSourceBillTypeEnum.SUPPLY_PLAN));
        messages.addAll(MessageChangeUtil.getMessageChangePush(param, shipment.invoices().stream()
                        .filter(row -> row.getCreateBy() != null && !removedInvoices.contains(row))
                        .collect(Collectors.groupingBy(WmsInvoiceBase::getCreateBy)),
                WmsInvoiceBase::getInvoiceId, WmsInvoiceBase::getBillCode, WmsInvoiceBase::getCreateBy,
                BizSourceBillTypeEnum.WMS_INVOICE_SHEET));
        messages.addAll(MessageChangeUtil.getMessageDelPush(param, removedPlans.stream()
                        .filter(row -> row.getPreparedBy() != null).collect(Collectors.groupingBy(BizSupplyPlanBase::getPreparedBy)),
                BizSupplyPlanBase::getCode, BizSourceBillTypeEnum.SUPPLY_PLAN));
        messages.addAll(MessageChangeUtil.getMessageDelPush(param, removedInvoices.stream()
                        .filter(row -> row.getCreateBy() != null).collect(Collectors.groupingBy(WmsInvoiceBase::getCreateBy)),
                WmsInvoiceBase::getBillCode, BizSourceBillTypeEnum.WMS_INVOICE_SHEET));
        messages.addAll(MessageChangeUtil.getMessageDelPush(param, removedPackings.stream()
                        .filter(row -> row.getPreparedBy() != null).collect(Collectors.groupingBy(WmsPackingBase::getPreparedBy)),
                WmsPackingBase::getBillCode, BizSourceBillTypeEnum.PACKING_SHEET));
        // 完成工厂只保留历史，不发送“工厂发货单已变更”通知。
        messages.addAll(MessageChangeUtil.getMessageChangePush(param, supply.factories().stream()
                        .filter(row -> row.getPreparedBy() != null
                                && !Objects.equals(row.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                        .collect(Collectors.groupingBy(BizFactoryInvoiceOrder::getPreparedBy)),
                BizFactoryInvoiceOrder::getNoticeId, BizFactoryInvoiceOrder::getOrderCode, BizFactoryInvoiceOrder::getPreparedBy,
                BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET));
        if (execution != null) {
            messages.addAll(purchaseMessages(execution, param));
            messages.addAll(quantityMessages(execution, param, affectedOutboundIds));
        }
        log.info("销售变更相关单据数量及各批出运金额已更新，changeId={}，invoiceCount={}", param.getChangeId(), shipment.invoices().size());
        return messages;
    }

    /**
     * 只删除整张已无待供数量、且未被采购、生产、委外、入库或出库单据引用的未提交草稿，调用原删除方法一并清理明细。
     */
    private List<BizSupplyPlanBase> removeEmptyPlanDrafts(SaleChangeSupplyFacts supply) {
        Set<Long> referenced = supply.supplies().stream().map(row -> row.planId()).collect(Collectors.toSet());
        List<BizSupplyPlanBase> drafts = supply.plans().stream()
                .filter(row -> Objects.equals(row.getStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                        && Objects.equals(row.getFlowStatus(), PcsFlowStateEnum.NONE_COMMIT.getCode())
                        && !referenced.contains(row.getId())).toList();
        if (drafts.isEmpty()) {
            return List.of();
        }
        // 读取完整产品字段，保留原已发数量及入库、出库数量；展示查询缺少sent字段，不能用于判断是否可删除。
        List<BizSupplyPlanProduct> products = planProductService.list(new LambdaQueryWrapper<BizSupplyPlanProduct>()
                .eq(BizSupplyPlanProduct::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .in(BizSupplyPlanProduct::getSupplyPlanId, drafts.stream().map(BizSupplyPlanBase::getId).toList()));
        Map<Long, BizSupplyPlanProduct> details = supply.products().stream()
                .collect(Collectors.toMap(BizSupplyPlanProduct::getProductId, Function.identity()));
        Set<Long> retainedPlans = products.stream().filter(row ->
                        q(row.getNormalQuantity()).compareTo(q(row.getSentNormalQuantity())) > 0
                        || q(row.getGiveawayQuantity()).compareTo(q(row.getSentGiveawayQuantity())) > 0
                        || q(row.getReceiptQuantity()).signum() != 0
                        || q(row.getNormalOutboundQuantity()).signum() != 0
                        || q(row.getGiveawayOutboundQuantity()).signum() != 0
                        || details.get(row.getProductId()).getSkuList().stream().anyMatch(sku ->
                        q(sku.getSkuNormalQuantity()).signum() != 0 || q(sku.getSkuGiveawayQuantity()).signum() != 0
                        || q(sku.getReceiptQuantity()).signum() != 0 || q(sku.getNormalOutboundQuantity()).signum() != 0
                        || q(sku.getGiveawayOutboundQuantity()).signum() != 0))
                .map(BizSupplyPlanProduct::getSupplyPlanId).collect(Collectors.toSet());
        List<BizSupplyPlanBase> empty = drafts.stream().filter(row -> !retainedPlans.contains(row.getId())).toList();
        planService.physicalDeleteSupplyPlans(empty.stream().map(BizSupplyPlanBase::getId).toList());
        log.info("销售变更已删除没有待供数量的供货计划草稿，planCount={}", empty.size());
        return empty;
    }

    /**
     * 草稿按原销售产品快照扣除已完成出运数量；已提交批次按减量后的剩余数量判断，存在下游单据引用时均不能删除。
     */
    private List<WmsInvoiceBase> removeEmptyInvoiceDrafts(BizSaleChangeReqVo diff, SaleChangeShipmentPlan shipment,
                                                         List<WmsInvoiceProduct> products, Set<Long> emptyExecutions) {
        List<Long> candidateIds = shipment.invoices().stream().filter(row ->
                        (Objects.equals(row.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                        && Objects.equals(row.getFlowState(), PcsFlowStateEnum.NONE_COMMIT.getCode()))
                        || emptyExecutions.contains(row.getInvoiceId()))
                .map(WmsInvoiceBase::getInvoiceId).toList();
        if (candidateIds.isEmpty()) {
            return List.of();
        }
        Set<Long> referenced = referencedInvoices(candidateIds);
        Map<Long, SaleChangeQuantityTarget> remaining = new HashMap<>();
        if (Objects.equals(diff.getSaleOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            diff.getExportChangeReqVo().getProducts().forEach(row -> remaining.put(row.getSpuSnapshotId(),
                    new SaleChangeQuantityTarget(row.getSpuSnapshotId(), q(row.getQuantity()), q(row.getGiveawayCount()))));
        } else {
            diff.getDomesticChangeReqVo().getProducts().forEach(row -> remaining.put(row.getSpuSnapshotId(),
                    new SaleChangeQuantityTarget(row.getSpuSnapshotId(), q(row.getCount()), q(row.getGiveawayCount()))));
        }
        Set<Long> completed = shipment.invoices().stream()
                .filter(row -> Objects.equals(row.getBillStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                .map(WmsInvoiceBase::getInvoiceId).collect(Collectors.toSet());
        for (WmsInvoiceProduct product : products) {
            if (completed.contains(product.getSourceInvoiceId()) && remaining.containsKey(product.getSpuSnapshotId())) {
                SaleChangeQuantityTarget target = remaining.get(product.getSpuSnapshotId());
                BigDecimal normal = product.getSkuList().stream().map(row -> q(row.getNormalQuantity()))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal giveaway = product.getSkuList().stream().map(row -> q(row.getGiveawayQuantity()))
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                remaining.put(product.getSpuSnapshotId(), new SaleChangeQuantityTarget(product.getSpuSnapshotId(),
                        target.firstQuantity().subtract(normal), target.secondQuantity().subtract(giveaway)));
            }
        }
        Set<Long> retained = products.stream().filter(row -> !emptyExecutions.contains(row.getSourceInvoiceId())
                        && ((remaining.containsKey(row.getSpuSnapshotId())
                        && (remaining.get(row.getSpuSnapshotId()).firstQuantity().signum() > 0
                        || remaining.get(row.getSpuSnapshotId()).secondQuantity().signum() > 0))
                        || row.getSkuList().stream().anyMatch(sku -> !emptyShipmentSku(sku))))
                .map(WmsInvoiceProduct::getSourceInvoiceId).collect(Collectors.toSet());
        List<WmsInvoiceBase> empty = shipment.invoices().stream().filter(row -> candidateIds.contains(row.getInvoiceId())
                && !referenced.contains(row.getInvoiceId()) && !retained.contains(row.getInvoiceId())).toList();
        invoiceService.physicalDelete(empty.stream().map(WmsInvoiceBase::getInvoiceId).toList());
        log.info("销售变更已删除没有待发数量的出运计划单，invoiceCount={}", empty.size());
        return empty;
    }

    /**
     * WMS操作成功后，才在本事务判断可删除的出运单。只删除本次减量后本批数量归零的已提交批次；未提交草稿按销售剩余待发需求判断。
     */
    private Set<Long> emptyExecutionInvoices(SaleChangeQuantityExecution execution, SaleChangeShipmentPlan shipment,
                                              List<WmsInvoiceProduct> products) {
        if (execution == null) {
            return Set.of();
        }
        SaleChangeShipmentPlan frozen = execution.writes().shipment();
        Map<Long, WmsInvoiceProductSku> targets = frozen.skuTargets().stream()
                .collect(Collectors.toMap(WmsInvoiceProductSku::getInvoiceProductSkuId, Function.identity()));
        Set<Long> changedProducts = frozen.products().stream().filter(product -> product.getSkuList().stream().anyMatch(old -> {
            WmsInvoiceProductSku target = targets.get(old.getInvoiceProductSkuId());
            return target != null && (q(old.getNormalQuantity()).compareTo(q(target.getNormalQuantity())) > 0
                    || q(old.getGiveawayQuantity()).compareTo(q(target.getGiveawayQuantity())) > 0);
        })).map(WmsInvoiceProduct::getInvoiceProductId).collect(Collectors.toSet());
        Set<Long> affected = products.stream().filter(row -> changedProducts.contains(row.getInvoiceProductId()))
                .map(WmsInvoiceProduct::getSourceInvoiceId).collect(Collectors.toSet());
        Set<Long> retained = products.stream().filter(row -> row.getSkuList().stream().anyMatch(sku ->
                        q(sku.getNormalQuantity()).signum() != 0 || q(sku.getGiveawayQuantity()).signum() != 0
                        || q(sku.getSkuPlannedShipmentCount()).signum() != 0 || q(sku.getDirectDeliveryNum()).signum() != 0
                        || q(sku.getNonDirectDeliveryNum()).signum() != 0))
                .map(WmsInvoiceProduct::getSourceInvoiceId).collect(Collectors.toSet());
        // 冻结数量、应发数量和此前已发数量是整张销售订单的统计值，不能用来判断本批是否还有待发需求。
        return shipment.invoices().stream().filter(row -> affected.contains(row.getInvoiceId())
                        && !retained.contains(row.getInvoiceId()) && !Boolean.TRUE.equals(row.getIsMerged())
                        && Objects.equals(row.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                        && PcsFlowStateEnum.agree(row.getFlowState()))
                .map(WmsInvoiceBase::getInvoiceId).collect(Collectors.toSet());
    }

    /**
     * 检查整批归零的出运以及本次减到零的普通拣配，保留有实际拣货或关联单据的拣配。
     */
    private List<WmsPackingBase> removeEmptyPackings(SaleChangeQuantityExecution execution, Set<Long> invoiceIds, Long sagaId) {
        Set<Long> packingIds = affectedEmptyPackingIds(execution);
        if (invoiceIds.isEmpty() && packingIds.isEmpty()) {
            return List.of();
        }
        List<WmsPackingBase> candidates = packingService.list(new LambdaQueryWrapper<WmsPackingBase>()
                .eq(WmsPackingBase::getOrgId, SecurityUtil.getSimpleUser().getOrgId())
                .and(query -> {
                    if (invoiceIds.isEmpty()) {
                        query.in(WmsPackingBase::getPackingId, packingIds);
                    } else {
                        query.in(WmsPackingBase::getSourceOrderId, invoiceIds)
                                .or(!packingIds.isEmpty(), child -> child.in(WmsPackingBase::getPackingId, packingIds));
                    }
                })
                .eq(WmsPackingBase::getBillStatus, BizOrderStatusEnum.UN_COMPLETED.getValue())
                .eq(WmsPackingBase::getIsFactoryDirect, false)
                .and(query -> query.isNull(WmsPackingBase::getCheckStatus)
                        .or().in(WmsPackingBase::getCheckStatus, WmsCheckStatusEnum.UN_INSPECTION.getValue(),
                                WmsCheckStatusEnum.SKIP_INSPECTION.getValue(), WmsCheckStatusEnum.EXEMPT_INSPECTION.getValue())));
        if (candidates.isEmpty()) {
            return List.of();
        }
        List<Long> ids = candidates.stream().map(WmsPackingBase::getPackingId).toList();
        List<WmsPackingProduct> products = packingProductService.list(new LambdaQueryWrapper<WmsPackingProduct>()
                .in(WmsPackingProduct::getPackingId, ids));
        Map<Long, WmsPackingProduct> parents = products.stream()
                .collect(Collectors.toMap(WmsPackingProduct::getPackingProductId, Function.identity()));
        Set<Long> retained = products.stream().filter(row -> q(row.getSendNum()).signum() != 0
                        || q(row.getPackingNum()).signum() != 0 || q(row.getQualifiedNum()).signum() != 0
                        || q(row.getDirectDeliveryNum()).signum() != 0 || q(row.getNonDirectDeliveryNum()).signum() != 0)
                .map(WmsPackingProduct::getPackingId).collect(Collectors.toSet());
        if (!parents.isEmpty()) {
            packingSkuService.getSukInfosByPackingProductIds(new ArrayList<>(parents.keySet())).stream()
                    .filter(row -> !emptyPackingSku(row))
                    .map(row -> parents.get(row.getPackingProductId()).getPackingId()).forEach(retained::add);
        }
        retained.addAll(referencedPackings(ids, parents));
        retained.addAll(packingsWithPicking(execution));
        List<WmsPackingBase> empty = candidates.stream().filter(row -> !retained.contains(row.getPackingId())).toList();
        // 复用拣配锁和活动任务检查，库存差量已经由本次变更任务完成。
        packingService.physicalDelete(empty.stream().map(WmsPackingBase::getPackingId).toList(), sagaId);
        log.info("销售变更已删除产品数量全部为零的拣配单，packingCount={}", empty.size());
        return empty;
    }

    private Set<Long> affectedEmptyPackingIds(SaleChangeQuantityExecution execution) {
        if (execution == null) {
            return Set.of();
        }
        List<Long> productIds = execution.writes().shipment().packingProducts().stream()
                .filter(row -> row.getSendNum() != null && row.getSendNum().signum() == 0)
                .map(WmsPackingProduct::getPackingProductId).toList();
        return productIds.isEmpty() ? Set.of() : packingProductService.listByIds(productIds).stream()
                .map(WmsPackingProduct::getPackingId).collect(Collectors.toSet());
    }

    /**
     * 未完成的拣配如仍有原拣货凭证，保留单据供原生命周期处理。
     */
    private Set<Long> packingsWithPicking(SaleChangeQuantityExecution execution) {
        return execution.facts().outbound().stream().map(OutboundExecutionInventoryRespDto::getPickingOrigins)
                .filter(Objects::nonNull).flatMap(List::stream)
                .filter(origin -> q(origin.getRemainingQuantity()).signum() > 0)
                .map(origin -> origin.getExecutionBill()).filter(Objects::nonNull)
                .filter(bill -> Objects.equals(bill.getExecutionBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue()))
                .map(bill -> bill.getExecutionBillId()).collect(Collectors.toSet());
    }

    /**
     * 已清理最后一张普通拣配的出运可转为无需拣配，有效直发全部覆盖本批时同时完成出运。
     */
    private void refreshDirectOnlyInvoices(List<WmsInvoiceBase> invoices, List<WmsInvoiceProduct> products,
            List<WmsPackingBase> removedPackings) {
        if (removedPackings.isEmpty()) {
            return;
        }
        Set<Long> affected = removedPackings.stream().map(WmsPackingBase::getSourceOrderId).collect(Collectors.toSet());
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        Set<Long> withNormalPacking = packingService.list(new LambdaQueryWrapper<WmsPackingBase>()
                        .eq(WmsPackingBase::getOrgId, orgId)
                        .in(WmsPackingBase::getSourceOrderId, affected)
                        .and(query -> query.eq(WmsPackingBase::getIsFactoryDirect, false).or().isNull(WmsPackingBase::getIsFactoryDirect))
                        .ne(WmsPackingBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()))
                .stream().map(WmsPackingBase::getSourceOrderId).collect(Collectors.toSet());
        Map<Long, List<WmsInvoiceProduct>> byInvoice = products.stream()
                .collect(Collectors.groupingBy(WmsInvoiceProduct::getSourceInvoiceId));
        Map<String, BigDecimal> shipped = outboundQuantityRecords.completedDirectLines(affected, orgId).stream()
                .collect(Collectors.toMap(row -> shipmentKey(row.invoiceProductId(), row.skuPdId(), row.stockUp()),
                        row -> row.normal().add(row.giveaway()), BigDecimal::add));
        List<Long> pending = new ArrayList<>();
        List<Long> completed = new ArrayList<>();
        WmsInvoiceBase completedInvoice = null;
        for (WmsInvoiceBase invoice : invoices) {
            Long id = invoice.getInvoiceId();
            if (!affected.contains(id) || withNormalPacking.contains(id)
                    || !Objects.equals(invoice.getInvoiceType(), BizOrderRelateTypeEnum.NORMAL.getValue())
                    || Boolean.TRUE.equals(invoice.getIsMerged()) || JHLongUtil.isNotNullOrZero(invoice.getParentId())
                    || !Objects.equals(invoice.getBillStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                    || !PcsFlowStateEnum.agree(invoice.getFlowState())) {
                continue;
            }
            Map<String, BigDecimal> planned = directOnlyPlan(byInvoice.getOrDefault(id, List.of()));
            if (planned.isEmpty()) {
                continue;
            }
            if (planned.entrySet().stream().allMatch(row -> row.getValue().compareTo(shipped.getOrDefault(row.getKey(), BigDecimal.ZERO)) == 0)) {
                completed.add(id);
                completedInvoice = invoice;
            } else {
                pending.add(id);
            }
        }
        updateDirectOnlyInvoiceStatus(pending, orgId, false);
        updateDirectOnlyInvoiceStatus(completed, orgId, true);
        if (completedInvoice != null) {
            planProcessService.refreshShippingOrderStatus(completedInvoice);
        }
    }

    /**
     * 整个出运批次的每个产品都必须有SKU，且全部计划量只由直发承接。
     */
    private Map<String, BigDecimal> directOnlyPlan(List<WmsInvoiceProduct> rows) {
        Map<String, BigDecimal> planned = new HashMap<>();
        for (WmsInvoiceProduct row : rows) {
            if (row.getSkuList().isEmpty()) {
                return Map.of();
            }
            for (WmsInvoiceProductSku sku : row.getSkuList()) {
                BigDecimal direct = q(sku.getDirectDeliveryNum());
                if (q(sku.getNonDirectDeliveryNum()).signum() != 0 || direct.compareTo(q(sku.getSkuPlannedShipmentCount())) != 0) {
                    return Map.of();
                }
                if (direct.signum() > 0) {
                    planned.merge(shipmentKey(row.getInvoiceProductId(), sku.getSkuPdId(), sku.getStockUp()), direct, BigDecimal::add);
                }
            }
        }
        return planned;
    }

    /**
     * 只写状态列，避免覆盖出运计划单上的运输和跟单信息。
     */
    private void updateDirectOnlyInvoiceStatus(List<Long> ids, Long orgId, boolean completed) {
        if (ids.isEmpty()) {
            return;
        }
        invoiceService.update(new LambdaUpdateWrapper<WmsInvoiceBase>()
                .eq(WmsInvoiceBase::getOrgId, orgId)
                .eq(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                .in(WmsInvoiceBase::getInvoiceId, ids)
                .set(WmsInvoiceBase::getPackingStatus, BizPackingStatusEnum.NEED_NOT.getValue())
                .set(completed, WmsInvoiceBase::getShipmentStatus, WmsShipmentStatusEnum.IS_OUTBOUND.getStatus())
                .set(completed, WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.COMPLETED.getValue()));
    }

    private String shipmentKey(Long productId, Long skuPdId, Integer stockUp) {
        return productId + ":" + skuPdId + ":" + stockUp;
    }

    /**
     * 拣配单全部SKU的标品、赠品数量及产品合计都为零时，才允许删除整张拣配单。
     */
    private boolean emptyPackingSku(WmsPackingProductSkuInfo row) {
        return q(row.getNormalQuantity()).signum() == 0 && q(row.getGiveawayQuantity()).signum() == 0
                && q(row.getSendNum()).signum() == 0 && q(row.getDirectDeliveryNum()).signum() == 0
                && q(row.getNonDirectDeliveryNum()).signum() == 0;
    }

    /**
     * 批量检查尚未删除的下游单据；已删除出库单或检验单残留的产品明细不影响本次清理。
     */
    private Set<Long> referencedPackings(List<Long> packingIds, Map<Long, WmsPackingProduct> products) {
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        Set<Long> result = outboundService.list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                        .eq(WmsOutboundDeliveryBase::getOrgId, orgId)
                        .eq(WmsOutboundDeliveryBase::getSourceBillType, BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                        .in(WmsOutboundDeliveryBase::getSourceBillId, packingIds)).stream()
                .map(WmsOutboundDeliveryBase::getSourceBillId).collect(Collectors.toSet());
        declarationService.list(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                        .eq(WmsDeclarationDocumentsBase::getOrgId, orgId)
                        .eq(WmsDeclarationDocumentsBase::getSourceOrderType, BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                        .in(WmsDeclarationDocumentsBase::getSourceOrderId, packingIds)).stream()
                .map(WmsDeclarationDocumentsBase::getSourceOrderId).forEach(result::add);
        List<WmsOutQualityInspectionProduct> inspections = inspectionProductService.list(
                new LambdaQueryWrapper<WmsOutQualityInspectionProduct>()
                        .and(query -> query.in(WmsOutQualityInspectionProduct::getSourceBillId, packingIds)
                                .or(!products.isEmpty(), child -> child.in(WmsOutQualityInspectionProduct::getPackingProductId, products.keySet()))));
        if (!inspections.isEmpty()) {
            Set<Long> active = inspectionService.list(new LambdaQueryWrapper<WmsOutQualityInspection>()
                            .eq(WmsOutQualityInspection::getOrgId, orgId)
                            .in(WmsOutQualityInspection::getInspectionId,
                                    inspections.stream().map(WmsOutQualityInspectionProduct::getInspectionId).distinct().toList()))
                    .stream().map(WmsOutQualityInspection::getInspectionId).collect(Collectors.toSet());
            inspections.stream().filter(row -> active.contains(row.getInspectionId())).forEach(row -> {
                result.add(row.getSourceBillId());
                WmsPackingProduct product = products.get(row.getPackingProductId());
                if (product != null) {
                    result.add(product.getPackingId());
                }
            });
        }
        return result;
    }

    /**
     * 仍被拣配单、直接出库单或报关单引用的出运计划单继续保留，即使本次目标数量为零也不删除。
     */
    private Set<Long> referencedInvoices(List<Long> invoiceIds) {
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        Set<Long> result = packingService.list(new LambdaQueryWrapper<WmsPackingBase>()
                        .eq(WmsPackingBase::getOrgId, orgId).in(WmsPackingBase::getSourceOrderId, invoiceIds)).stream()
                .map(WmsPackingBase::getSourceOrderId).collect(Collectors.toSet());
        outboundService.list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                        .eq(WmsOutboundDeliveryBase::getOrgId, orgId)
                        .eq(WmsOutboundDeliveryBase::getSourceBillType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())
                        .in(WmsOutboundDeliveryBase::getSourceBillId, invoiceIds)).stream()
                .map(WmsOutboundDeliveryBase::getSourceBillId).forEach(result::add);
        declarationService.list(new LambdaQueryWrapper<WmsDeclarationDocumentsBase>()
                        .eq(WmsDeclarationDocumentsBase::getOrgId, orgId)
                        .eq(WmsDeclarationDocumentsBase::getSourceOrderType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())
                        .in(WmsDeclarationDocumentsBase::getSourceOrderId, invoiceIds)).stream()
                .map(WmsDeclarationDocumentsBase::getSourceOrderId).forEach(result::add);
        return result;
    }

    /**
     * 销售订单总数量和此前已发数量仅供展示，不代表本张草稿已经安排发货或出库。
     */
    private boolean emptyShipmentSku(WmsInvoiceProductSku row) {
        return q(row.getNormalQuantity()).signum() == 0 && q(row.getGiveawayQuantity()).signum() == 0
                && q(row.getSkuPlannedShipmentCount()).signum() == 0 && q(row.getDirectDeliveryNum()).signum() == 0
                && q(row.getNonDirectDeliveryNum()).signum() == 0 && q(row.getSkuFreezeCount()).signum() == 0
                && q(row.getSkuFreezeDirectDeliveryNum()).signum() == 0
                && q(row.getSkuFreezeNonDirectDeliveryNum()).signum() == 0;
    }

    /**
     * 采购合同数量不变，但供本销售使用的数量变化时，仍需通知对应采购订单制单人。
     */
    private List<MessagePushParamVo> purchaseMessages(SaleChangeQuantityExecution execution, BizOrderChangeParamVo param) {
        var changed = execution.writes().purchases().stream().map(row -> row.id()).collect(Collectors.toSet());
        List<Long> ids = execution.facts().supply().supplies().stream()
                .filter(row -> row.stockUpType() == 1 && changed.contains(row.productId()))
                .map(row -> row.orderId()).distinct().toList();
        if (ids.isEmpty()) {
            return List.of();
        }
        return MessageChangeUtil.getMessageChangePush(param, purchaseService.listByIds(ids).stream()
                        .filter(row -> row.getPreparedBy() != null).collect(Collectors.groupingBy(BizPurchaseOrderBase::getPreparedBy)),
                BizPurchaseOrderBase::getOrderId, BizPurchaseOrderBase::getOrderCode, BizPurchaseOrderBase::getPreparedBy,
                BizSourceBillTypeEnum.PURCHASE_ORDER);
    }

    /**
     * 工厂删除通知使用审批前保存的原单据资料；按变化产品行批量查询拣配、出库单据，通知随最终业务事务保存。
     */
    private List<MessagePushParamVo> quantityMessages(SaleChangeQuantityExecution execution, BizOrderChangeParamVo param,
                                                      List<Long> zeroQuantityOutboundIds) {
        SaleChangeShipmentPlan plan = execution.writes().shipment();
        List<MessagePushParamVo> messages = new ArrayList<>();
        var removedIds = execution.factoryIds().stream().collect(Collectors.toSet());
        messages.addAll(MessageChangeUtil.getMessageDelPush(param, execution.facts().supply().factories().stream()
                        .filter(row -> removedIds.contains(row.getNoticeId())
                                && row.getPreparedBy() != null
                                && !Objects.equals(row.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue()))
                        .collect(Collectors.groupingBy(BizFactoryInvoiceOrder::getPreparedBy)),
                BizFactoryInvoiceOrder::getOrderCode, BizSourceBillTypeEnum.FACTORY_INVOICE_SHEET));
        List<Long> packingProductIds = plan.packingProducts().stream().map(WmsPackingProduct::getPackingProductId).distinct().toList();
        List<Long> packingIds = packingProductIds.isEmpty() ? List.of() : packingProductService.listByIds(packingProductIds).stream()
                .map(WmsPackingProduct::getPackingId).distinct().toList();
        List<WmsPackingBase> packings = packingIds.isEmpty() ? List.of() : packingService.listByIds(packingIds);
        messages.addAll(MessageChangeUtil.getMessageChangePush(param, packings.stream()
                        .filter(row -> row.getPreparedBy() != null).collect(Collectors.groupingBy(WmsPackingBase::getPreparedBy)),
                WmsPackingBase::getPackingId, WmsPackingBase::getBillCode, WmsPackingBase::getPreparedBy,
                BizSourceBillTypeEnum.PACKING_SHEET));
        List<Long> productIds = plan.outboundProducts().stream().map(row -> row.getOutboundDeliveryProductId()).distinct().toList();
        Set<Long> outboundIds = new HashSet<>(zeroQuantityOutboundIds);
        if (!productIds.isEmpty()) {
            outboundProductService.listByIds(productIds).forEach(row -> outboundIds.add(row.getBillId()));
        }
        List<WmsOutboundDeliveryBase> outbounds = outboundIds.isEmpty() ? List.of() : outboundService.listByIds(outboundIds);
        messages.addAll(MessageChangeUtil.getMessageChangePush(param, outbounds.stream()
                        .filter(row -> row.getPreparedBy() != null)
                        .collect(Collectors.groupingBy(WmsOutboundDeliveryBase::getPreparedBy)),
                WmsOutboundDeliveryBase::getBillId, WmsOutboundDeliveryBase::getBillCode, WmsOutboundDeliveryBase::getPreparedBy,
                BizSourceBillTypeEnum.OUTBOUND_SHEET));
        return messages;
    }

    /**
     * 库存操作已成功；调用原删除方法清理旧单据，再按供货剩余数量只新建出运计划单，不生成拣配或出库单。
     *
     * @param execution 审批时冻结的数量变更方案
     * @param param 销售变更通知参数
     * @param sagaId 当前销售变更任务主键
     * @param messages 本次变更待保存的通知消息
     * @return 新出运计划单主键，未生成时返回 null
     */
    private Long rebuildInvoices(SaleChangeQuantityExecution execution, BizOrderChangeParamVo param, Long sagaId,
                                 List<MessagePushParamVo> messages) {
        List<Long> ids = execution.writes().shipment().invoiceRebuilds();
        if (ids.isEmpty()) {
            return null;
        }
        List<WmsInvoiceBase> invoices = invoiceService.listByIds(ids);
        if (invoices.size() != ids.size()) {
            throw inconsistent(ids, "冻结待重建出运缺失");
        }
        List<WmsPackingBase> packings = packingService.list(new LambdaQueryWrapper<WmsPackingBase>()
                .in(WmsPackingBase::getSourceOrderId, ids));
        List<Long> packingIds = packings.stream().map(WmsPackingBase::getPackingId).toList();
        List<WmsOutboundDeliveryBase> outbounds = outboundService.list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .and(query -> query.eq(WmsOutboundDeliveryBase::getSourceBillType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())
                        .in(WmsOutboundDeliveryBase::getSourceBillId, ids)
                        .or(!packingIds.isEmpty(), child -> child.eq(WmsOutboundDeliveryBase::getSourceBillType,
                                BizSourceBillTypeEnum.PACKING_SHEET.getValue()).in(WmsOutboundDeliveryBase::getSourceBillId, packingIds))));
        messages.addAll(MessageChangeUtil.getMessageDelPush(param, outbounds.stream()
                        .filter(row -> row.getPreparedBy() != null).collect(Collectors.groupingBy(WmsOutboundDeliveryBase::getPreparedBy)),
                WmsOutboundDeliveryBase::getBillCode, BizSourceBillTypeEnum.OUTBOUND_SHEET));
        if (!outbounds.isEmpty()) {
            outboundService.doDelete(outbounds.stream().map(WmsOutboundDeliveryBase::getBillId).toList());
        }
        // 调用原流程停用方法，避免已删除的出运计划单仍有审批流程继续执行。
        for (WmsInvoiceBase invoice : invoices) {
            if (Objects.equals(invoice.getFlowState(), PcsFlowStateEnum.AGREED.getCode())) {
                BaseResult<Object> result = processOperation.disable(invoice.getInvoiceId());
                if (result == null || !result.isSuccess()) {
                    throw inconsistent(invoice.getInvoiceId(), "原出运审批弃用失败");
                }
            }
        }
        // 这里只删除本地单据，不能调用旧changeInvoice或cancelRemoteAllocations方法重复登记WMS冲销操作。
        packingChangeService.removeOrderForSaleChange(ids, messages, param, sagaId == null ? List.of() : List.of(sagaId));
        declarationChangeService.removeOrderForSaleChange(ids, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue(), messages, param);
        invoiceService.physicalDelete(ids);
        Long rebuiltInvoiceId = autoGenerationService.createRemainingInvoiceForSaleChange(execution.sale().getReservationBillId());
        messages.addAll(MessageChangeUtil.getMessageDelPush(param, invoices.stream()
                        .filter(row -> row.getCreateBy() != null).collect(Collectors.groupingBy(WmsInvoiceBase::getCreateBy)),
                WmsInvoiceBase::getBillCode, BizSourceBillTypeEnum.WMS_INVOICE_SHEET));
        log.info("普通出运及其未完成下游单据已删除，saleId={}，oldInvoiceIds={}，newInvoiceId={}",
                execution.sale().getReservationBillId(), ids, rebuiltInvoiceId);
        return rebuiltInvoiceId;
    }

    /**
     * 拣配单和出库单上的订单数量来自销售合同；即使已出库，也只同步订单数量，不改实际发货数量。
     */
    private void refreshChildOrderQuantities(SaleChangeQuantityExecution execution) {
        Map<Long, BigDecimal> quantities = new HashMap<>();
        execution.demands().forEach(demand -> execution.saleLinesBySnapshot().forEach((snapshot, id) -> {
            if (Objects.equals(id, demand.productId())) {
                quantities.put(snapshot, demand.targetNormalQuantity().add(demand.targetGiveawayQuantity()));
            }
        }));
        if (quantities.isEmpty()) {
            return;
        }
        List<WmsPackingProduct> packings = packingProductService.list(new LambdaQueryWrapper<WmsPackingProduct>()
                .eq(WmsPackingProduct::getSaleOrderId, execution.sale().getReservationBillId())
                .eq(WmsPackingProduct::getSaleOrderType, execution.sale().getReservationBillType())
                .in(WmsPackingProduct::getSpuSnapshotId, quantities.keySet()));
        List<WmsPackingProduct> packingUpdates = packings.stream().map(old -> {
            WmsPackingProduct row = new WmsPackingProduct();
            row.setPackingProductId(old.getPackingProductId());
            row.setPackageSnapshotId(old.getPackageSnapshotId());
            row.setOrderNum(quantities.get(old.getSpuSnapshotId()));
            return row;
        }).toList();
        if (!packingUpdates.isEmpty()) {
            packingProductService.updateBatchById(packingUpdates);
        }
        List<WmsOutboundDeliveryProduct> outbounds = outboundProductService.list(new LambdaQueryWrapper<WmsOutboundDeliveryProduct>()
                .eq(WmsOutboundDeliveryProduct::getSaleOrderId, execution.sale().getReservationBillId())
                .eq(WmsOutboundDeliveryProduct::getSaleOrderType, execution.sale().getReservationBillType())
                .in(WmsOutboundDeliveryProduct::getSpuSnapshotId, quantities.keySet()));
        List<WmsOutboundDeliveryProduct> outboundUpdates = outbounds.stream().map(old -> {
            WmsOutboundDeliveryProduct row = new WmsOutboundDeliveryProduct();
            row.setOutboundDeliveryProductId(old.getOutboundDeliveryProductId());
            row.setPackageSnapshotId(old.getPackageSnapshotId());
            row.setOrderNum(quantities.get(old.getSpuSnapshotId()));
            return row;
        }).toList();
        if (!outboundUpdates.isEmpty()) {
            outboundProductService.updateBatchById(outboundUpdates);
        }
    }

    /**
     * 只改金额时查询ERP出运数据，不查询WMS，也不登记数量变更任务。
     */
    private SaleChangeShipmentPlan amountPlan(BizSaleChangeReqVo diff) {
        List<WmsInvoiceBase> invoices = shipmentService.invoices(diff.getSaleOrderType(), diff.getSaleOrderId());
        List<WmsInvoiceProduct> products = invoices.isEmpty() ? List.of() : invoiceProductService.queryByOrderIdsForRebuild(
                invoices.stream().map(WmsInvoiceBase::getInvoiceId).toList());
        return new SaleChangeShipmentPlan(invoices, products, List.of(), List.of(), List.of(), List.of(), List.of(),
                Map.of(), List.of(), List.of(), List.of());
    }

    /**
     * 按原产品或SKU行ID批量更新指定数量字段；更新行数不符时，最后一次本地事务全部回滚。
     */
    private void applyQuantity(SaleChangeShipmentPlan plan) {
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        if (!plan.skuTargets().isEmpty()) {
            requireRows(quantityMapper.updateInvoiceQuantity(plan.skuTargets(), orgId), plan.skuTargets().size());
        }
        if (!plan.packingSkus().isEmpty()) {
            requireRows(quantityMapper.updatePackingQuantity(plan.packingSkus(), orgId), plan.packingSkus().size());
        }
        if (!plan.packingProducts().isEmpty()) {
            requireRows(quantityMapper.updatePackingProductQuantity(plan.packingProducts(), orgId), plan.packingProducts().size());
        }
        if (!plan.outboundSkus().isEmpty()) {
            requireRows(quantityMapper.updateOutboundQuantity(plan.outboundSkus(), orgId), plan.outboundSkus().size());
        }
        if (!plan.outboundProducts().isEmpty()) {
            requireRows(quantityMapper.updateOutboundProductQuantity(plan.outboundProducts(), orgId), plan.outboundProducts().size());
        }
    }

    /**
     * 与出库提交共用事务锁，防止变更清理已进入出库流程的产品。
     */
    private List<Long> lockOutboundsForZeroCleanup(List<WmsOutboundDeliveryProductSku> zeroSkus, Long saleId) {
        if (zeroSkus.isEmpty()) {
            return List.of();
        }
        List<Long> productIds = zeroSkus.stream().map(WmsOutboundDeliveryProductSku::getOutboundDeliveryProductId).distinct().toList();
        List<WmsOutboundDeliveryProduct> products = outboundProductService.listByIds(productIds);
        requireRows(products.size(), productIds.size());
        if (products.stream().anyMatch(row -> !Objects.equals(row.getSaleOrderId(), saleId))) {
            throw inconsistent(productIds, "待清理的出库产品不属于原销售订单");
        }
        List<Long> billIds = products.stream()
                .map(WmsOutboundDeliveryProduct::getBillId).distinct().sorted().toList();
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        Map<Long, WmsOutboundDeliveryBase> heads = outboundService.list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                        .eq(WmsOutboundDeliveryBase::getOrgId, orgId).in(WmsOutboundDeliveryBase::getBillId, billIds)).stream()
                .collect(Collectors.toMap(WmsOutboundDeliveryBase::getBillId, Function.identity()));
        for (Long billId : billIds) {
            WmsOutboundDeliveryBase head = heads.get(billId);
            if (head == null) {
                throw new ServiceException(WmsErrorCode.OUTBOUND_IS_BEING_OPERATED);
            }
            outboundLockService.acquire(head.getTenantId(), head.getOrgId(), billId);
        }
        // 使用锁定读获取最新状态，避免沿用本事务取得出库操作锁之前的快照。
        List<WmsOutboundDeliveryBase> lockedHeads = outboundService.list(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .eq(WmsOutboundDeliveryBase::getOrgId, orgId).in(WmsOutboundDeliveryBase::getBillId, billIds)
                .orderByAsc(WmsOutboundDeliveryBase::getBillId).last("FOR UPDATE"));
        if (lockedHeads.size() != billIds.size() || lockedHeads.stream().anyMatch(head ->
                Boolean.TRUE.equals(head.getIsFactoryDirect())
                        || !Objects.equals(head.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())
                        || (!Objects.equals(head.getApprovalStatus(), PcsFlowStateEnum.NONE_COMMIT.getCode())
                            && !Objects.equals(head.getApprovalStatus(), PcsFlowStateEnum.REJECTED.getCode()))
                        || outboundSagaService.isActive(head.getBillId()))) {
            throw new ServiceException(WmsErrorCode.OUTBOUND_IS_BEING_OPERATED);
        }
        return billIds;
    }

    /**
     * 保留还有出库需求的普通出库单，只清理本次归零的行。整单归零时沿用出库单删除流程。
     */
    private List<WmsOutboundDeliveryBase> cleanupZeroOutboundLines(List<Long> billIds, List<Long> zeroSkuIds, Long saleId) {
        if (billIds.isEmpty()) {
            return List.of();
        }
        List<WmsOutboundDeliveryProduct> products = outboundProductService.listByBillIds(billIds);
        if (products.isEmpty()) {
            return List.of();
        }
        Set<Long> targetSkuIds = Set.copyOf(zeroSkuIds);
        List<Long> productIds = products.stream().map(WmsOutboundDeliveryProduct::getOutboundDeliveryProductId).toList();
        Map<Long, List<WmsOutboundDeliveryProductSku>> skusByProduct = outboundSkuService.selectSkuByProductIds(productIds).stream()
                .collect(Collectors.groupingBy(WmsOutboundDeliveryProductSku::getOutboundDeliveryProductId));
        Map<Long, List<WmsOutboundDeliveryProduct>> productsByBill = products.stream()
                .collect(Collectors.groupingBy(WmsOutboundDeliveryProduct::getBillId));
        List<Long> emptyBills = new ArrayList<>();
        List<Long> emptyProducts = new ArrayList<>();
        List<Long> emptySkus = new ArrayList<>();
        productsByBill.forEach((billId, billProducts) -> {
            if (billProducts.stream().allMatch(product -> Objects.equals(product.getSaleOrderId(), saleId)
                    && zeroOutboundProduct(product, skusByProduct.getOrDefault(product.getOutboundDeliveryProductId(), List.of())))) {
                emptyBills.add(billId);
                return;
            }
            for (WmsOutboundDeliveryProduct product : billProducts) {
                Long productId = product.getOutboundDeliveryProductId();
                List<WmsOutboundDeliveryProductSku> skus = skusByProduct.getOrDefault(productId, List.of());
                List<Long> removedSkus = skus.stream().filter(this::zeroOutboundSku)
                        .map(WmsOutboundDeliveryProductSku::getOutboundDeliveryProductSkuId).filter(targetSkuIds::contains).toList();
                if (!removedSkus.isEmpty() && zeroOutboundProduct(product, skus)) {
                    emptyProducts.add(productId);
                } else {
                    emptySkus.addAll(removedSkus);
                }
            }
        });
        List<WmsOutboundDeliveryBase> removedOutbounds = emptyBills.isEmpty() ? List.of() : outboundService.listByIds(emptyBills);
        requireRows(removedOutbounds.size(), emptyBills.size());
        if (!removedOutbounds.isEmpty()) {
            for (WmsOutboundDeliveryBase head : removedOutbounds) {
                if (Objects.equals(head.getApprovalStatus(), PcsFlowStateEnum.REJECTED.getCode())) {
                    BaseResult<Object> result = processOperation.disable(head.getBillId());
                    if (result == null || !result.isSuccess()) {
                        throw inconsistent(head.getBillId(), "原出库审批弃用失败");
                    }
                }
            }
            outboundService.doDelete(emptyBills);
        }
        if (!emptyProducts.isEmpty()) {
            outboundProductService.deleteByProductIds(emptyProducts);
        }
        if (!emptySkus.isEmpty()) {
            requireRows(outboundSkuService.getBaseMapper().deleteBatchIds(emptySkus), emptySkus.size());
        }
        log.info("销售变更清理普通出库零量明细，billIds={}，deletedBills={}，deletedProducts={}，deletedSkus={}",
                billIds, removedOutbounds.size(), emptyProducts.size(), emptySkus.size());
        return removedOutbounds;
    }

    private boolean zeroOutboundProduct(WmsOutboundDeliveryProduct product, List<WmsOutboundDeliveryProductSku> skus) {
        return product.getSendNum() != null && product.getSendNum().signum() == 0
                && (product.getPackingNum() == null || product.getPackingNum().signum() == 0)
                && !skus.isEmpty() && skus.stream().allMatch(this::zeroOutboundSku);
    }

    private boolean zeroOutboundSku(WmsOutboundDeliveryProductSku sku) {
        return sku.getNormalQuantity() != null && sku.getNormalQuantity().signum() == 0
                && sku.getGiveawayQuantity() != null && sku.getGiveawayQuantity().signum() == 0;
    }

    /**
     * 按销售产品快照更新每张拆分供货计划的单价和币别，不能只按产品ID找到第一张计划后就停止。
     */
    private void updatePlans(SaleChangeSupplyFacts supply, Map<Long, BigDecimal> prices, Long currencyId, String currency) {
        List<BizSupplyPlanProduct> products = new ArrayList<>();
        for (BizSupplyPlanProduct old : supply.products()) {
            if (prices.containsKey(old.getSpuSnapshotId())) {
                BizSupplyPlanProduct row = new BizSupplyPlanProduct();
                row.setProductId(old.getProductId());
                row.setUnitPrice(prices.get(old.getSpuSnapshotId()));
                products.add(row);
            }
        }
        List<BizSupplyPlanBase> plans = supply.plans().stream().map(old -> {
            BizSupplyPlanBase row = new BizSupplyPlanBase();
            row.setId(old.getId());
            row.setCurrencyId(currencyId);
            row.setCurrencyName(currency);
            return row;
        }).toList();
        if (!products.isEmpty()) {
            planProductService.updateBatchById(products);
        }
        if (!plans.isEmpty()) {
            requireRows(quantityMapper.updatePlanCurrencies(plans, SecurityUtil.getSimpleUser().getOrgId()), plans.size());
        }
    }

    /**
     * 新建仅包含待更新字段的实体，只写单价和金额，避免旧版本覆盖已发货及已出库数量。
     */
    private void updateAmounts(SaleChangeShipmentPlan plan, List<WmsInvoiceProductSku> quantityTargets,
                               Map<Long, BigDecimal> prices, Long currencyId, String currency) {
        Map<Long, WmsInvoiceProductSku> quantities = quantityTargets.stream()
                .collect(Collectors.toMap(WmsInvoiceProductSku::getInvoiceProductSkuId, Function.identity()));
        List<WmsInvoiceProductSku> skus = new ArrayList<>();
        List<WmsInvoiceProduct> products = new ArrayList<>();
        Map<Long, BigDecimal> totals = new HashMap<>();
        for (WmsInvoiceProduct old : plan.products()) {
            BigDecimal price = prices.getOrDefault(old.getSpuSnapshotId(), q(old.getPrice()));
            BigDecimal amount = BigDecimal.ZERO;
            BigDecimal plannedCount = BigDecimal.ZERO;
            for (WmsInvoiceProductSku original : old.getSkuList()) {
                WmsInvoiceProductSku target = quantities.getOrDefault(original.getInvoiceProductSkuId(), original);
                WmsInvoiceProductSku row = new WmsInvoiceProductSku();
                row.setInvoiceProductSkuId(original.getInvoiceProductSkuId());
                // 与普通保存一致：先按产品累计发货数量计算金额，再将相邻两次舍入结果之差分配给当前SKU。
                plannedCount = plannedCount.add(q(target.getSkuPlannedShipmentCount()));
                BigDecimal accumulatedAmount = settingAmountFormat(plannedCount.multiply(price));
                row.setAmount(accumulatedAmount.subtract(amount));
                row.setBcAmount(convert(currency, row.getAmount()));
                amount = accumulatedAmount;
                skus.add(row);
            }
            WmsInvoiceProduct row = new WmsInvoiceProduct();
            row.setInvoiceProductId(old.getInvoiceProductId());
            row.setPrice(price);
            row.setAmount(amount);
            row.setBcAmount(convert(currency, amount));
            products.add(row);
            totals.merge(old.getSourceInvoiceId(), amount, BigDecimal::add);
        }
        List<WmsInvoiceBase> heads = plan.invoices().stream().map(old -> {
            WmsInvoiceBase row = new WmsInvoiceBase();
            row.setInvoiceId(old.getInvoiceId());
            row.setCurrencyId(currencyId);
            row.setCurrencyName(currency);
            row.setAmount(totals.getOrDefault(old.getInvoiceId(), BigDecimal.ZERO));
            row.setBcAmount(convert(currency, row.getAmount()));
            return row;
        }).toList();
        if (!skus.isEmpty()) {
            invoiceSkuService.updateBatchById(skus);
        }
        if (!products.isEmpty()) {
            invoiceProductService.updateBatchById(products);
        }
        if (!heads.isEmpty()) {
            requireRows(quantityMapper.updateInvoiceAmounts(heads, SecurityUtil.getSimpleUser().getOrgId()), heads.size());
        }
    }

    /**
     * 销售产品快照必须唯一，不能误用另一产品行的单价。
     */
    private Map<Long, BigDecimal> prices(BizSaleChangeReqVo diff) {
        Map<Long, BigDecimal> result = new HashMap<>();
        if (Objects.equals(diff.getSaleOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            diff.getExportChangeReqVo().getProducts().forEach(row -> putPrice(result, row.getSpuSnapshotId(), row.getUnitPrice()));
        } else {
            diff.getDomesticChangeReqVo().getProducts().forEach(row -> putPrice(result, row.getSpuSnapshotId(), row.getUnitPrice()));
        }
        return result;
    }

    /**
     * 单价或产品快照缺失、重复时停止处理，不能随意选择一行代替。
     */
    private void putPrice(Map<Long, BigDecimal> prices, Long snapshot, BigDecimal price) {
        if (snapshot == null || price == null || prices.putIfAbsent(snapshot, price) != null) {
            throw inconsistent(snapshot, "销售价格快照不唯一或缺失");
        }
    }

    /**
     * 未填写币别时不换算金额，继续使用原币金额。
     */
    private BigDecimal convert(String currency, BigDecimal amount) {
        return currency == null || currency.isBlank() ? amount : CurrencyRateConvertUtil.convert(currency, amount);
    }

    /**
     * 旧数据中的空数量按零处理。
     */
    private BigDecimal q(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * 实际更新行数与预期不符时抛错，保留原任务以便修复后重试。
     */
    private void requireRows(int actual, int expected) {
        if (actual != expected) {
            throw inconsistent(expected, "下游目标写入行数不符，actual=" + actual + "，expected=" + expected);
        }
    }

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更处理异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
