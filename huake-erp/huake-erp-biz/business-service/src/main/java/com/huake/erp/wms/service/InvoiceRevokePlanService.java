package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.business.entity.BizAfterSalesOrder;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.service.BizAfterSalesOrderService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.api.dto.AllocationCancelItemDto;
import com.huake.erp.wms.api.dto.AllocationCancelReqDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryBatchQueryReqDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.api.dto.PickCancelReqDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import com.huake.erp.wms.api.dto.SalesInventoryRevokeReqDto;
import com.huake.erp.wms.api.dto.ShipmentReverseItemDto;
import com.huake.erp.wms.api.dto.ShipmentReverseReqDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProduct;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.entity.WmsPackingProduct;
import com.huake.erp.wms.internal.model.InvoiceRevokeSagaContext;
import com.huake.erp.wms.internal.model.InvoiceRevokeSagaPlan;
import com.huake.erp.wms.internal.model.InvoiceRevokeStateSnapshot;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 普通销售出运计划撤回计划构造服务。
 *
 * <p>本服务只读取并冻结 ERP/WMS 事实，不执行任何库存写操作。一个出运计划的全部冲销、
 * 撤销拣货和取消分配统一组装为一个动作 40 请求，确保同一业务阶段只产生一个
 * Saga 远程步骤。</p>
 *
 * <p>备货占用（占用/释放）属于供货计划单节点，出运计划撤回只回退自身执行阶段，
 * 不释放源单预留，否则撤回后单据详情的备货数量会失去实时计算依据。</p>
 *
 * @author 杨海生
 * @since 2026-08-25
 */
@Slf4j
@Service
public class InvoiceRevokePlanService {

    private static final int CANCEL_REASON_CODE = 1;
    private static final BigDecimal ZERO = BigDecimal.ZERO;

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private BizAfterSalesOrderService bizAfterSalesOrderService;
    @Resource
    private WmsPackingBaseService wmsPackingBaseService;
    @Resource
    private WmsPackingProductService wmsPackingProductService;
    @Resource
    private WmsOutboundDeliveryBaseService wmsOutboundDeliveryBaseService;
    @Resource
    private WmsInvoiceBaseMapper wmsInvoiceBaseMapper;
    @Resource
    private WmsInvoiceProductService wmsInvoiceProductService;
    @Resource
    private WmsInvoiceAllocationSupport allocationSupport;
    @Resource
    private InvoicePickingRevokePlanner pickingRevokePlanner;

    /**
     * 批量读取库存事实并构造整单动作 40 撤回计划。
     *
     * <p>库存事实先按本次撤回锁定的出运计划集合（root 及合并子单）收敛：事实查询以源销售订单
     * 为锚点，同源兄弟出运计划的事实会被一并返回，但撤回的状态回退只覆盖锁定集合，兄弟单
     * （含已完成拣配单）的拣货与分配不得进入逆向计划（TX-102 修复记录补充四）。</p>
     *
     * @param rootInvoice 根出运计划单
     * @param sourceInvoices 本次撤回锁定的根单及子单
     * @return 已固化的动作请求和 ERP 上下文
     */
    public InvoiceRevokeSagaPlan build(WmsInvoiceBase rootInvoice, List<WmsInvoiceBase> sourceInvoices) {
        return buildPlan(rootInvoice, sourceInvoices, false);
    }

    /**
     * 批量读取库存事实并构造出运计划关闭的动作 40 冲销计划（关闭语义）。
     *
     * <p>关闭与撤回/作废共用事实查询与收敛口径，差异仅在量的口径：已出库量保留不冲销
     * （不组装冲销出库请求、无出库成本行），撤销拣货与取消分配只清当前阶段量
     * （已拣未出、未拣已分配），不并入已出库量（TX-132 关闭路径修复）。</p>
     *
     * @param rootInvoice 根出运计划单
     * @param sourceInvoices 本次关闭锁定的根单及子单
     * @return 已固化的动作请求和 ERP 上下文
     */
    public InvoiceRevokeSagaPlan buildClose(WmsInvoiceBase rootInvoice, List<WmsInvoiceBase> sourceInvoices) {
        return buildPlan(rootInvoice, sourceInvoices, true);
    }

    /**
     * 动作 40 计划构造主体，撤回/作废与关闭共用。
     *
     * @param rootInvoice 根出运计划单
     * @param sourceInvoices 本次锁定的根单及子单
     * @param closeMode 关闭语义：已出库量保留不冲销，阶段量不并入已出库量
     * @return 已固化的动作请求和 ERP 上下文
     */
    private InvoiceRevokeSagaPlan buildPlan(WmsInvoiceBase rootInvoice, List<WmsInvoiceBase> sourceInvoices,
                                            boolean closeMode) {
        if (rootInvoice == null || sourceInvoices == null || sourceInvoices.isEmpty()) {
            throw new ServiceException(WmsErrorCode.WMS_MERGE_CHILDREN_MISSING,
                    rootInvoice == null ? "出运计划单" : rootInvoice.getBillCode());
        }
        log.info("普通销售出运计划{}计划构造开始，rootInvoiceId={}，sourceInvoiceCount={}",
                closeMode ? "关闭冲销" : "撤回", rootInvoice.getInvoiceId(), sourceInvoices.size());
        // 1. 读取 WMS 实际执行事实，先按本次锁定的出运计划集合收敛，再按执行单分组组装冲销出库、撤销拣货和取消分配请求。
        List<BusinessBillInfoDto> sourceBills = sourceInvoices.stream()
                .map(this::sourceBill).distinct().toList();
        OutboundExecutionInventoryBatchQueryReqDto query = new OutboundExecutionInventoryBatchQueryReqDto();
        query.setOrgId(rootInvoice.getOrgId());
        query.setSourceBills(sourceBills);
        query.setIncludeClosed(Boolean.TRUE);
        List<OutboundExecutionInventoryRespDto> facts = wmsInvRemoteQueryService
                .outboundExecutionInventoryBatchQuery(query);
        if (facts == null) {
            facts = List.of();
        }
        Set<Long> revokedInvoiceIds = new HashSet<>();
        revokedInvoiceIds.add(rootInvoice.getInvoiceId());
        sourceInvoices.forEach(invoice -> revokedInvoiceIds.add(invoice.getInvoiceId()));
        PackingOwnership ownership = loadPackingOwnership(rootInvoice);
        facts = scopeToRevokedInvoices(facts, revokedInvoiceIds, ownership);
        // 原记录计划必须在事实归并前构造，归并后的阶段量不能再次累加到原分配。
        List<PickCancelReqDto> pickRequests = pickingRevokePlanner.build(facts, closeMode, this::reservationBill);
        PlanLines lines = buildLines(facts, closeMode);
        SalesInventoryRevokeReqDto revoke = new SalesInventoryRevokeReqDto();
        revoke.setShipmentReversals(buildShipmentRequests(lines.shipments()));
        revoke.setPickCancellations(pickRequests);
        revoke.setAllocationCancellations(buildAllocationRequests(lines.allocations(), closeMode));

        // 2. 冻结稳定操作号与上下文，动作 40 重试和本地成本、完成步骤共用同一份事实快照。
        if (rootInvoice.getUpdateTime() == null) {
            throw new ServiceException(WmsErrorCode.WMS_BILL_BUSINESS_TIME_MISSING, rootInvoice.getBillCode());
        }
        // 操作号每次按次生成（换配 ERP-PACK-ALLOC 同款）：失败后单据不变更、
        // update_time 不刷新，按单据版本派生会在重新发起时与终态失败步骤在
        // wms_saga_step 唯一键 uk_ten_org_saga_operation 上冲突；同一次请求内
        // 动作重试与本地步骤复用此处冻结的同一操作号，WMS 侧幂等不受影响
        String operationId = (closeMode ? "ERP-WMS-INVOICE-CLOSE-REVOKE-" : "ERP-WMS-INVOICE-REVOKE-")
                + rootInvoice.getInvoiceId()
                + "-" + com.baomidou.mybatisplus.core.toolkit.IdWorker.getIdStr();
        WarehouseOperationReqDto<SalesInventoryRevokeReqDto> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(rootInvoice.getOrgId());
        request.setEffectiveAt(LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(rootInvoice.getUpdateTime()),
                java.time.ZoneId.of("Asia/Shanghai")));
        request.setData(revoke);

        InvoiceRevokeSagaContext context = new InvoiceRevokeSagaContext();
        context.setRootInvoiceId(rootInvoice.getInvoiceId());
        context.setRootInvoiceCode(rootInvoice.getBillCode());
        context.setInvoiceIds(java.util.stream.Stream.concat(
                        java.util.stream.Stream.of(rootInvoice), sourceInvoices.stream())
                .map(WmsInvoiceBase::getInvoiceId).distinct().toList());
        context.setStateSnapshots(java.util.stream.Stream.concat(
                        java.util.stream.Stream.of(rootInvoice), sourceInvoices.stream())
                .map(invoice -> new InvoiceRevokeStateSnapshot(invoice.getInvoiceId(), invoice.getBillStatus(),
                        invoice.getFlowState()))
                .distinct().toList());
        context.setCurrency(rootInvoice.getCurrencyName());
        context.setTenantId(rootInvoice.getTenantId());
        context.setOrgId(rootInvoice.getOrgId());
        context.setReverseCostExpectedLines(lines.costExpectedLines());
        context.setReverseCostBusinessAmountLines(lines.costBusinessAmountLines());
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        context.setOperator(user);
        log.info("普通销售出运计划{}计划构造完成，rootInvoiceId={}，operationId={}，shipmentCount={}，pickCount={}，allocationCount={}",
                closeMode ? "关闭冲销" : "撤回", rootInvoice.getInvoiceId(), operationId,
                revoke.getShipmentReversals().size(),
                revoke.getPickCancellations().size(), revoke.getAllocationCancellations().size());
        return new InvoiceRevokeSagaPlan(request, context);
    }

    /**
     * 按行粒度库存事实组装三表请求与成本行。
     *
     * @param facts 收敛后的库存事实
     * @param closeMode 关闭语义：已出库量保留不冲销，阶段量不并入已出库量
     * @return 三表分组与成本行
     */
    private PlanLines buildLines(List<OutboundExecutionInventoryRespDto> facts, boolean closeMode) {
        facts = normalizeFacts(facts);
        Map<String, List<OutboundExecutionInventoryRespDto>> shipments = new LinkedHashMap<>();
        Map<String, List<OutboundExecutionInventoryRespDto>> allocations = new LinkedHashMap<>();
        Map<String, CostExpectedLine> costs = new LinkedHashMap<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            BigDecimal outbound = positive(fact.getOutboundQty());
            // 关闭语义已出库量保留：撤拣与取消分配只清当前阶段量，不并入已出库量
            BigDecimal picked = closeMode ? positive(fact.getPickedPendingQty())
                    : positive(fact.getPickedPendingQty()).add(outbound);
            BigDecimal allocated = positive(fact.getUnpickedQty()).add(picked);
            // 合并单各订单共用同一出库/分配母单：仅按执行单分组会把多订单事实并成一组，
            // 请求身份（占用单据、原拣货/出库操作号）取组内首条时错用他单订单，
            // 分组键追加源订单维度，保证每组事实同属一张销售订单
            String scopedKey = "|" + orderKey(fact);
            if (!closeMode && outbound.signum() > 0 && fact.getExecutionBill() != null) {
                add(shipments, billKey(fact.getExecutionBill()) + scopedKey, fact);
                String lineKey = lineKey(fact, fact.getExecutionLineId());
                CostExpectedLine expected = costLine(fact, lineKey, outbound);
                costs.merge(lineKey, expected, (left, right) -> {
                    left.setExpectedQuantity(left.getExpectedQuantity().add(right.getExpectedQuantity()));
                    return left;
                });
            }
            ExecutionBillInfoDto allocationBill = fact.getAllocationExecutionBill() != null
                    ? fact.getAllocationExecutionBill() : fact.getExecutionBill();
            if (allocated.signum() > 0 && allocationBill != null) {
                // 取消分配不引用原出库操作号，同一来源/执行单据只写一张动作6流水。
                add(allocations, billKey(allocationBill) + scopedKey, fact);
            }
        }
        return new PlanLines(shipments, allocations, new ArrayList<>(costs.values()));
    }

    /**
     * 库存事实的源订单分组键：来源业务单据为空时以固定哨兵参与分组，保持与事实查重口径一致。
     */
    private String orderKey(OutboundExecutionInventoryRespDto fact) {
        return fact.getSourceBill() == null ? "none"
                : fact.getSourceBill().getBusinessBillType() + ":" + fact.getSourceBill().getBusinessBillId();
    }

    /**
     * 同一执行单、执行行和库存维度可能对应多个批次事实，先合并为一个稳定请求行，避免
     * WMS 逆向接口收到重复 lineKey。
     */
    private List<OutboundExecutionInventoryRespDto> normalizeFacts(
            List<OutboundExecutionInventoryRespDto> facts) {
        Map<String, OutboundExecutionInventoryRespDto> normalized = new LinkedHashMap<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            String key = factKey(fact);
            OutboundExecutionInventoryRespDto existing = normalized.get(key);
            if (existing == null) {
                normalized.put(key, fact);
                continue;
            }
            existing.setUnpickedQty(positive(existing.getUnpickedQty()).add(positive(fact.getUnpickedQty())));
            existing.setPickedPendingQty(positive(existing.getPickedPendingQty())
                    .add(positive(fact.getPickedPendingQty())));
            existing.setOutboundQty(positive(existing.getOutboundQty()).add(positive(fact.getOutboundQty())));
        }
        return new ArrayList<>(normalized.values());
    }

    private String factKey(OutboundExecutionInventoryRespDto fact) {
        return (fact.getSourceBill() == null ? null : fact.getSourceBill().getBusinessBillType()) + ":"
                + (fact.getSourceBill() == null ? null : fact.getSourceBill().getBusinessBillId()) + ":"
                + (fact.getExecutionBill() == null ? null : fact.getExecutionBill().getExecutionBillType()) + ":"
                + (fact.getExecutionBill() == null ? null : fact.getExecutionBill().getExecutionBillId()) + ":"
                + (fact.getAllocationExecutionBill() == null ? null
                : fact.getAllocationExecutionBill().getExecutionBillType()) + ":"
                + (fact.getAllocationExecutionBill() == null ? null
                : fact.getAllocationExecutionBill().getExecutionBillId()) + ":"
                + fact.getSourceLineId() + ":" + fact.getExecutionLineId() + ":"
                + fact.getAllocationExecutionLineId() + ":" + fact.getPdId() + ":" + fact.getSkuPdId()
                + ":" + fact.getWarehouseType() + ":" + fact.getStockUpType() + ":"
                + fact.getOutboundOperationId();
    }

    private List<ShipmentReverseReqDto> buildShipmentRequests(
            Map<String, List<OutboundExecutionInventoryRespDto>> groups) {
        return groups.values().stream().map(group -> {
            OutboundExecutionInventoryRespDto first = group.get(0);
            ShipmentReverseReqDto request = new ShipmentReverseReqDto();
            request.setSourceBill(first.getSourceBill());
            // 源头单据=出运计划链路最初的销售订单（内销/出口），冲销流水沿用同一源头
            request.setOriginSourceBill(toOriginSourceBill(first.getSourceBill()));
            request.setExecutionBill(first.getExecutionBill());
            request.setOriginalOutboundOperationId(originalOutboundOperationId(first));
            request.setReverseReasonCode(CANCEL_REASON_CODE);
            request.setReverseItems(group.stream().filter(item -> positive(item.getOutboundQty()).signum() > 0)
                    .map(item -> shipmentItem(item, positive(item.getOutboundQty()))).toList());
            return request;
        }).filter(item -> item.getReverseItems() != null && !item.getReverseItems().isEmpty()).toList();
    }

    private List<AllocationCancelReqDto> buildAllocationRequests(
            Map<String, List<OutboundExecutionInventoryRespDto>> groups, boolean closeMode) {
        return groups.values().stream().map(group -> {
            OutboundExecutionInventoryRespDto first = group.get(0);
            AllocationCancelReqDto request = new AllocationCancelReqDto();
            request.setReservationBill(reservationBill(first.getSourceBill()));
            request.setExecutionBill(pickExecutionBill(first));
            request.setCancelReasonCode(CANCEL_REASON_CODE);
            request.setCancelItems(allocationItems(group, closeMode));
            return request;
        }).filter(item -> item.getCancelItems() != null && !item.getCancelItems().isEmpty()).toList();
    }

    /**
     * 同一分配行分批出库后按完整桶行键合并取消量，保证回执行键唯一。
     *
     * @param facts 同一来源和执行单据的库存事实
     * @param closeMode 关闭时仅取消未出库阶段量
     * @return 按桶保留身份且数量守恒的取消明细
     */
    private List<AllocationCancelItemDto> allocationItems(List<OutboundExecutionInventoryRespDto> facts,
                                                         boolean closeMode) {
        Map<String, AllocationCancelItemDto> items = new LinkedHashMap<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            BigDecimal quantity = positive(fact.getUnpickedQty()).add(positive(fact.getPickedPendingQty()));
            if (!closeMode) {
                quantity = quantity.add(positive(fact.getOutboundQty()));
            }
            if (quantity.signum() > 0) {
                AllocationCancelItemDto item = allocationItem(fact, quantity);
                items.merge(item.getReservationBillProduct().getLineKey(), item, (left, right) -> {
                    left.setCancelQuantity(left.getCancelQuantity().add(right.getCancelQuantity()));
                    return left;
                });
            }
        }
        return new ArrayList<>(items.values());
    }

    private ShipmentReverseItemDto shipmentItem(OutboundExecutionInventoryRespDto fact, BigDecimal quantity) {
        ShipmentReverseItemDto item = new ShipmentReverseItemDto();
        item.setSourceBillProduct(sourceProduct(fact));
        item.setExecutionBillProduct(executionProduct(fact, fact.getExecutionLineId()));
        item.setPdId(fact.getPdId());
        item.setSkuPdId(fact.getSkuPdId());
        item.setOriginalOutboundOperationId(originalOutboundOperationId(fact));
        item.setReverseQuantity(quantity);
        return item;
    }

    private AllocationCancelItemDto allocationItem(OutboundExecutionInventoryRespDto fact, BigDecimal quantity) {
        AllocationCancelItemDto item = new AllocationCancelItemDto();
        item.setReservationBillProduct(reservationProduct(fact));
        item.setExecutionBillProduct(executionProduct(fact, allocationLineId(fact)));
        item.setPdId(fact.getPdId());
        item.setSkuPdId(fact.getSkuPdId());
        item.setWarehouseType(fact.getWarehouseType());
        item.setStockUpType(fact.getStockUpType());
        item.setCancelQuantity(quantity);
        return item;
    }

    private CostExpectedLine costLine(OutboundExecutionInventoryRespDto fact, String lineKey,
                                      BigDecimal quantity) {
        CostExpectedLine line = new CostExpectedLine();
        line.setLineKey(lineKey);
        line.setSourceLineId(fact.getSourceLineId());
        line.setExecutionLineId(fact.getExecutionLineId());
        line.setPdId(fact.getPdId());
        line.setSkuPdId(fact.getSkuPdId());
        line.setWarehouseType(fact.getWarehouseType());
        // 同一出库行可能拆出专项与公共多条撤回成本行，按备货方式区分行身份
        line.setCostScopeType(CostExpectedLine.costScopeOfStockUpType(fact.getStockUpType()));
        line.setExpectedQuantity(quantity);
        return line;
    }

    private ReservationBillInfoDto reservationBill(BusinessBillInfoDto source) {
        ReservationBillInfoDto bill = new ReservationBillInfoDto();
        bill.setReservationBillType(source.getBusinessBillType());
        bill.setReservationBillId(source.getBusinessBillId());
        bill.setReservationBillCode(source.getBusinessBillCode());
        bill.setReservationBillCreatorId(source.getBusinessBillCreatorId());
        // 撤销拣货/取消分配流水的源头单据随占用单据下发：售后链路穿透源销售订单，与撤回出库同口径
        bill.setOriginSourceBill(toOriginSourceBill(source));
        return bill;
    }

    private ReservationBillProductInfoDto reservationProduct(OutboundExecutionInventoryRespDto fact) {
        ReservationBillProductInfoDto product = new ReservationBillProductInfoDto();
        product.setReservationBillPdId(fact.getSourceLineId());
        product.setLineKey(lineKey(fact, allocationLineId(fact)));
        return product;
    }

    private SourceBillProductInfoDto sourceProduct(OutboundExecutionInventoryRespDto fact) {
        SourceBillProductInfoDto product = new SourceBillProductInfoDto();
        product.setSourceBillPdId(fact.getSourceLineId());
        product.setLineKey(lineKey(fact, fact.getExecutionLineId()));
        return product;
    }

    private ExecutionBillProductInfoDto executionProduct(OutboundExecutionInventoryRespDto fact, Long lineId) {
        ExecutionBillProductInfoDto product = new ExecutionBillProductInfoDto();
        product.setExecutionBillPdId(lineId);
        product.setLineKey(lineKey(fact, lineId));
        return product;
    }

    private ExecutionBillInfoDto pickExecutionBill(OutboundExecutionInventoryRespDto fact) {
        return fact.getAllocationExecutionBill() != null
                ? fact.getAllocationExecutionBill() : fact.getExecutionBill();
    }

    private Long allocationLineId(OutboundExecutionInventoryRespDto fact) {
        return fact.getAllocationExecutionLineId() != null
                ? fact.getAllocationExecutionLineId() : fact.getExecutionLineId();
    }

    /**
     * 按源销售订单聚合出运计划名下的拣配包装单，建立产品行到拣配单、拣配单到出运计划的归属映射。
     *
     * <p>库存事实查询以源订单为锚点（整单撤回），同源全部出运计划的事实都会返回；产品行映射
     * （仅未作废拣配单）用于拣货操作号回溯，归属映射（含已作废拣配单）用于撤回事实收敛，
     * 两者同口径覆盖源订单下全部出运计划，避免兄弟单事实因映射未命中被误判归属。</p>
     *
     * @param rootInvoice 根出运计划单
     * @return 拣配单归属映射组
     */
    private PackingOwnership loadPackingOwnership(WmsInvoiceBase rootInvoice) {
        List<Long> invoiceIds = wmsInvoiceBaseMapper.selectList(new LambdaQueryWrapper<WmsInvoiceBase>()
                        .eq(WmsInvoiceBase::getSourceOrderId, rootInvoice.getSourceOrderId())
                        .eq(WmsInvoiceBase::getSourceOrderType, rootInvoice.getSourceOrderType())
                        .ne(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.CANCELLED.getValue()))
                .stream().map(WmsInvoiceBase::getInvoiceId).distinct().toList();
        Map<Long, WmsPackingBase> byProduct = new HashMap<>();
        Map<Long, Long> invoiceByPackingId = new HashMap<>();
        if (invoiceIds.isEmpty()) {
            return new PackingOwnership(byProduct, invoiceByPackingId);
        }
        // 已作废拣配单同样参与归属判定（其名下若仍残留分配事实，收敛时需要能识别归属），
        // 但不进入拣货操作号回溯映射
        List<WmsPackingBase> packings = wmsPackingBaseService.list(
                new LambdaQueryWrapper<WmsPackingBase>()
                        .in(WmsPackingBase::getSourceOrderId, invoiceIds));
        Map<Long, WmsInvoiceBase> invoiceById = wmsInvoiceBaseMapper.selectBatchIds(invoiceIds).stream()
                .collect(Collectors.toMap(WmsInvoiceBase::getInvoiceId, Function.identity()));
        for (WmsPackingBase packing : packings) {
            invoiceByPackingId.put(packing.getPackingId(), packing.getSourceOrderId());
            if (Objects.equals(packing.getBillStatus(), BizOrderStatusEnum.CANCELLED.getValue())) {
                continue;
            }
            WmsInvoiceBase invoice = invoiceById.get(packing.getSourceOrderId());
            Map<String, Long> invoiceProductByOrderPd = invoiceProductByOrderPd(invoice);
            for (WmsPackingProduct product
                    : wmsPackingProductService.getPackingProductInfos(packing.getPackingId())) {
                // 分配行锚已统一为出运计划单产品行，回溯映射同口径建立
                Long invoiceProductId = invoiceProductByOrderPd
                        .get(product.getSaleOrderId() + ":" + product.getPdId());
                if (invoiceProductId != null) {
                    byProduct.put(invoiceProductId, packing);
                }
            }
        }
        return new PackingOwnership(byProduct, invoiceByPackingId);
    }

    /**
     * 构建出运计划单（销售订单，产品 ID）到出运产品行 ID 的映射。
     */
    private Map<String, Long> invoiceProductByOrderPd(WmsInvoiceBase invoice) {
        if (invoice == null) {
            return Map.of();
        }
        return wmsInvoiceProductService.queryByOrderId(invoice.getInvoiceId()).stream()
                .collect(Collectors.toMap(
                        product -> product.getSaleId() + ":" + product.getPdId(),
                        WmsInvoiceProduct::getInvoiceProductId, (left, right) -> left));
    }

    /**
     * 撤回库存事实按本次锁定的出运计划集合收敛，兄弟出运计划的事实一律剔除。
     *
     * <p>事实查询以源销售订单为锚点，而撤回的状态回退只覆盖 root 及合并子单；不收敛时会
     * 静默撤销兄弟出运计划（含已完成拣配单）的拣货与分配，且这些单据状态不被回退，
     * 形成账实分离（TX-102 修复记录补充四）。归属判定优先按分配执行行回溯拣配单
     * （兼容 2026-09-11 锚点调整前后的存量数据），无行映射时按分配执行锚点解析：
     * 直发链路锚定出运计划(18)直接比对；历史锚点(19)经拣配单归属映射解析；
     * 直发出库线锚定出库单(9)经出库单来源回溯。无法归属的事实不进入逆向计划。</p>
     *
     * @param facts 源单口径库存事实
     * @param revokedInvoiceIds 本次撤回锁定的出运计划 ID 集合（root 及合并子单）
     * @param ownership 拣配单归属映射组
     * @return 仅归属本次撤回出运计划的库存事实
     */
    private List<OutboundExecutionInventoryRespDto> scopeToRevokedInvoices(
            List<OutboundExecutionInventoryRespDto> facts,
            Set<Long> revokedInvoiceIds,
            PackingOwnership ownership) {
        Map<Long, Long> invoiceByOutboundId = invoiceByOutboundId(anchorBillIds(facts,
                BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue()), ownership);
        List<OutboundExecutionInventoryRespDto> scoped = new ArrayList<>(facts.size());
        for (OutboundExecutionInventoryRespDto fact : facts) {
            if (revokedInvoiceIds.contains(ownerInvoiceId(fact, ownership, invoiceByOutboundId))) {
                scoped.add(fact);
            }
        }
        if (scoped.size() < facts.size()) {
            log.info("出运计划撤回事实收敛：源单口径 {} 行，剔除兄弟出运计划事实 {} 行",
                    facts.size(), facts.size() - scoped.size());
        }
        return scoped;
    }

    /**
     * 解析单条库存事实归属的出运计划。
     *
     * @param fact 库存事实
     * @param ownership 拣配单归属映射组
     * @param invoiceByOutboundId 出库单 ID 到出运计划 ID 的映射（直发出库线回溯用）
     * @return 归属出运计划 ID，无法归属时返回 null
     */
    private Long ownerInvoiceId(OutboundExecutionInventoryRespDto fact, PackingOwnership ownership,
                                Map<Long, Long> invoiceByOutboundId) {
        // 拣配链路：分配执行行=拣配产品行，直接回溯所属拣配单的出运计划
        WmsPackingBase packing = ownership.packingByProductId().get(allocationLineId(fact));
        if (packing != null) {
            return packing.getSourceOrderId();
        }
        ExecutionBillInfoDto allocationBill = pickExecutionBill(fact);
        if (allocationBill == null || allocationBill.getExecutionBillId() == null) {
            return null;
        }
        Integer billType = allocationBill.getExecutionBillType();
        if (Objects.equals(billType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
            return allocationBill.getExecutionBillId();
        }
        if (Objects.equals(billType, BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
            return ownership.invoiceByPackingId().get(allocationBill.getExecutionBillId());
        }
        if (Objects.equals(billType, BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue())) {
            return invoiceByOutboundId.get(allocationBill.getExecutionBillId());
        }
        return null;
    }

    /**
     * 批量建立出库单到出运计划的归属映射，供直发出库线(9)锚点的事实回溯归属。
     *
     * @param outboundIds 出库单 ID 集合
     * @param ownership 拣配单归属映射组
     * @return 出库单 ID 到出运计划 ID 的映射
     */
    private Map<Long, Long> invoiceByOutboundId(Set<Long> outboundIds, PackingOwnership ownership) {
        Map<Long, Long> invoiceByOutboundId = new HashMap<>();
        if (outboundIds.isEmpty()) {
            return invoiceByOutboundId;
        }
        Map<Long, Long> packingIdByOutboundId = new HashMap<>();
        for (WmsOutboundDeliveryBase outbound : wmsOutboundDeliveryBaseService.listByIds(outboundIds)) {
            if (Objects.equals(outbound.getSourceBillType(), BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())) {
                invoiceByOutboundId.put(outbound.getBillId(), outbound.getSourceBillId());
            } else if (Objects.equals(outbound.getSourceBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())) {
                packingIdByOutboundId.put(outbound.getBillId(), outbound.getSourceBillId());
            }
        }
        // 拣配链路出库单来源是拣配单，需经拣配单归属映射二次回溯出运计划
        packingIdByOutboundId.forEach((outboundId, packingId) -> {
            Long invoiceId = ownership.invoiceByPackingId().get(packingId);
            if (invoiceId != null) {
                invoiceByOutboundId.put(outboundId, invoiceId);
            }
        });
        return invoiceByOutboundId;
    }

    /**
     * 收集库存事实中指定类型的分配执行锚点单据 ID。
     *
     * @param facts 库存事实集合
     * @param billType 锚点单据类型
     * @return 锚点单据 ID 集合
     */
    private Set<Long> anchorBillIds(List<OutboundExecutionInventoryRespDto> facts, Integer billType) {
        Set<Long> ids = new HashSet<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            ExecutionBillInfoDto bill = pickExecutionBill(fact);
            if (bill != null && Objects.equals(bill.getExecutionBillType(), billType)
                    && bill.getExecutionBillId() != null) {
                ids.add(bill.getExecutionBillId());
            }
        }
        return ids;
    }

    /**
     * 使用实际出库流水冻结的原始 operationId，避免普通仓和直发共用执行单据类型时误推导。
     *
     * @param fact WMS 实际出库事实
     * @return 原出库操作号
     */
    private String originalOutboundOperationId(OutboundExecutionInventoryRespDto fact) {
        if (fact.getOutboundOperationId() == null || fact.getOutboundOperationId().isBlank()) {
            throw new ServiceException(WmsErrorCode.WMS_RESPONSE_LINE_KEY_INVALID, fact.getExecutionLineId());
        }
        return fact.getOutboundOperationId();
    }

    private String lineKey(OutboundExecutionInventoryRespDto fact, Long executionLineId) {
        return fact.getSourceLineId() + ":" + fact.getSkuPdId() + ":" + fact.getStockUpType() + ":"
                + fact.getWarehouseType() + ":" + executionLineId;
    }

    private String billKey(ExecutionBillInfoDto bill) {
        return bill.getExecutionBillType() + ":" + bill.getExecutionBillId();
    }

    private BusinessBillInfoDto sourceBill(WmsInvoiceBase invoice) {
        BusinessBillInfoDto bill = new BusinessBillInfoDto();
        bill.setBusinessBillType(invoice.getSourceOrderType());
        bill.setBusinessBillId(invoice.getSourceOrderId());
        bill.setBusinessBillCode(invoice.getSourceOrderCode());
        bill.setBusinessBillCreatorId(invoice.getSourceCreateBy());
        return bill;
    }

    /**
     * 从 WMS 出库事实回带的来源业务单据身份解析源头单据身份，源头即销售订单（内销/出口）。
     *
     * <p>来源业务单据为销售订单时直接映射；为售后服务单（补发链路）时穿透取售后单记录的
     * 源销售订单；其余类型返回 null 由 WMS 按空处理，不阻断撤回计划构造。</p>
     *
     * @param sourceBill 出库事实回带的来源业务单据身份
     * @return 源头销售订单身份，无法解析时返回 null
     */
    private OriginSourceBillInfoDto toOriginSourceBill(BusinessBillInfoDto sourceBill) {
        if (sourceBill == null || sourceBill.getBusinessBillType() == null) {
            return null;
        }
        if (Objects.equals(sourceBill.getBusinessBillType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            BizAfterSalesOrder afterSales = bizAfterSalesOrderService.getById(sourceBill.getBusinessBillId());
            if (afterSales == null) {
                return null;
            }
            return originSourceBill(afterSales.getSourceBillType(), afterSales.getSourceBillId(),
                    afterSales.getSourceBillCode(), afterSales.getSourceCreateBy());
        }
        if (Objects.equals(sourceBill.getBusinessBillType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())
                || Objects.equals(sourceBill.getBusinessBillType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            return originSourceBill(sourceBill.getBusinessBillType(), sourceBill.getBusinessBillId(),
                    sourceBill.getBusinessBillCode(), sourceBill.getBusinessBillCreatorId());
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
    private OriginSourceBillInfoDto originSourceBill(Integer type, Long id, String code, Long creatorId) {
        OriginSourceBillInfoDto originSourceBill = new OriginSourceBillInfoDto();
        originSourceBill.setOriginSourceBillType(type);
        originSourceBill.setOriginSourceBillId(id);
        originSourceBill.setOriginSourceBillCode(code);
        originSourceBill.setOriginSourceBillCreatorId(creatorId);
        return originSourceBill;
    }

    private BigDecimal positive(BigDecimal value) {
        return value == null ? ZERO : value.max(ZERO);
    }

    private <T> void add(Map<String, List<T>> groups, String key, T value) {
        groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(value);
    }

    /**
     * 拣配单归属映射组：产品行到拣配单（仅未作废单，拣货操作号回溯用）与
     * 拣配单到出运计划（含已作废单，撤回事实收敛的归属判定用）。
     *
     * @param packingByProductId 拣配产品行 id -> 拣配包装单
     * @param invoiceByPackingId 拣配包装单 id -> 出运计划 id
     */
    private record PackingOwnership(Map<Long, WmsPackingBase> packingByProductId,
                                    Map<Long, Long> invoiceByPackingId) {
    }

    private record PlanLines(Map<String, List<OutboundExecutionInventoryRespDto>> shipments,
                             Map<String, List<OutboundExecutionInventoryRespDto>> allocations,
                             List<CostExpectedLine> costExpectedLines) {
        List<CostBusinessAmountLine> costBusinessAmountLines() {
            return costExpectedLines.stream().map(line -> {
                CostBusinessAmountLine amount = new CostBusinessAmountLine();
                amount.setLineKey(line.getLineKey());
                amount.setBusinessAmount(ZERO);
                return amount;
            }).toList();
        }
    }
}
