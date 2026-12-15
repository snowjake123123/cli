package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.business.service.supply.BizSupplyPlanProcessService;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.saga.SagaCoordinatorService;
import com.huake.erp.saga.SagaStepService;
import com.huake.erp.saga.entity.SagaInstance;
import com.huake.erp.saga.entity.SagaStep;
import com.huake.erp.saga.dao.SagaStepMapper;
import com.huake.erp.saga.enums.SagaBusinessEventTypeEnum;
import com.huake.erp.saga.enums.SagaInstanceStatusEnum;
import com.huake.erp.saga.enums.SagaStepStatusEnum;
import com.huake.erp.wms.api.dto.SalesInventoryRevokeReqDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.dao.WmsInvoiceBaseMapper;
import com.huake.erp.wms.dao.WmsOutboundDeliveryBaseMapper;
import com.huake.erp.wms.dao.WmsPackingBaseMapper;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsOutboundDeliveryBase;
import com.huake.erp.wms.entity.WmsPackingBase;
import com.huake.erp.wms.enums.WmsOutboundStatusEnum;
import com.huake.erp.wms.enums.WmsShipmentStatusEnum;
import com.huake.erp.wms.internal.model.InvoiceOutboundQuantityLine;
import com.huake.erp.wms.internal.model.InvoiceOutboundQuantityBackfill;
import com.huake.erp.wms.internal.model.InvoiceOutboundSagaContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 将每张出库单记入销售和供货计划的数量保存在出库处理步骤结果中，不另建数量流水表。
 *
 * @author 杨海生
 * @since 2026-11-12
 */
@Slf4j
@Service
public class InvoiceOutboundQuantityRecordService {

    @Resource
    private SagaCoordinatorService sagas;
    @Resource
    private SagaStepService steps;
    @Resource
    private SagaStepMapper stepMapper;
    @Resource
    private WmsInvoiceBaseMapper invoices;
    @Resource
    private WmsOutboundDeliveryBaseMapper outbounds;
    @Resource
    private WmsPackingBaseMapper packings;
    @Resource
    private InvoiceOutboundQuantityService quantities;
    @Resource
    private BizSupplyPlanProcessService supplyProcess;

    /**
     * 新出运单及已补记直发数量的旧混合出运单，按每张出库单分别累计；其余旧单继续使用原规则。
     *
     * @param context 即将保存到任务中的出库请求和业务信息
     * @return 是否按每张出库单分别累计数量
     */
    public boolean usePerOutbound(InvoiceOutboundSagaContext context) {
        WmsInvoiceBase root = invoices.queryDetail(context.getRootInvoiceId());
        List<WmsInvoiceBase> sources = root.getChildren() == null || root.getChildren().isEmpty()
                ? List.of(root) : root.getChildren();
        if (sources.stream().anyMatch(invoice -> !Objects.equals(invoice.getSourceOrderType(),
                BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()) && !Objects.equals(invoice.getSourceOrderType(),
                BizSourceBillTypeEnum.EXPORT_ORDER.getValue()))) {
            return false;
        }
        List<SagaInstance> history = listShipSagas(List.of(context.getRootInvoiceId()), context.getOrgId());
        Map<Long, SagaStep> recorded = completedSteps(history).stream().filter(step -> hasPayload(step))
                .collect(Collectors.toMap(SagaStep::getSagaInstanceId, step -> step));
        boolean backfilled = history.stream().anyMatch(saga -> !isPerOutbound(saga) && recorded.containsKey(saga.getId()));
        boolean enabled = history.stream().allMatch(saga -> isPerOutbound(saga) || recorded.containsKey(saga.getId())
                || (backfilled && !Objects.equals(saga.getSagaStatus(), SagaInstanceStatusEnum.COMPLETED.getValue())));
        if (!enabled) {
            log.info("旧出运计划继续按整张出运单累计销售和供货数量，invoiceId={}", context.getRootInvoiceId());
        }
        return enabled;
    }

    /**
     * 查询旧混合出运中已成功直发、但尚未记入ERP的出库数量；补记明细随销售变更方案保存，此处不写数据。
     *
     * @param sale 当前正式销售订单类型和ID
     * @param facts 本销售全部未冲销的出库明细，包含本次未变更产品
     * @return 已按原出库单、成功任务及WMS数量核对的待补记明细
     */
    public List<InvoiceOutboundQuantityBackfill> previewBackfill(ReservationBillInfoDto sale,
                                                               List<OutboundExecutionInventoryRespDto> facts) {
        Long orgId = SecurityUtil.getSimpleUser().getOrgId();
        // 1. 只处理旧混合出运因提前返回而未累计的直发出库；未完成任务、合并单和无法确认原因的数量差异不处理。
        Set<Long> ids = facts.stream().filter(fact -> fact.getExecutionBill() != null
                        && Objects.equals(fact.getExecutionBill().getExecutionBillType(), BizSourceBillTypeEnum.OUTBOUND_SHEET.getValue())
                        && fact.getOutboundQty() != null && fact.getOutboundQty().signum() > 0)
                .map(fact -> fact.getExecutionBill().getExecutionBillId()).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return List.of();
        }
        List<WmsOutboundDeliveryBase> candidates = legacyOutbounds(sale, ids, orgId);
        if (candidates.isEmpty()) {
            return List.of();
        }
        Map<Long, WmsOutboundDeliveryBase> bills = candidates.stream()
                .collect(Collectors.toMap(WmsOutboundDeliveryBase::getBillId, bill -> bill));
        List<SagaInstance> history = sagas.list(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getDeleteFlag, 0).eq(SagaInstance::getOrgId, orgId)
                .eq(SagaInstance::getBusinessType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.SHIP.getEventType())
                .eq(SagaInstance::getSagaStatus, SagaInstanceStatusEnum.COMPLETED.getValue())
                .in(SagaInstance::getBusinessId, bills.keySet())).stream().filter(saga -> !isPerOutbound(saga)).toList();
        Map<Long, SagaStep> finishes = completedSteps(history).stream().filter(step -> !hasPayload(step))
                .collect(Collectors.toMap(SagaStep::getSagaInstanceId, step -> step));
        history = history.stream().filter(saga -> finishes.containsKey(saga.getId())).toList();
        if (history.isEmpty()) {
            return List.of();
        }
        log.debug("核对旧混合出运中需补记到ERP的直发出库数量，saleId={}，outboundCount={}", sale.getReservationBillId(), history.size());
        List<InvoiceOutboundSagaContext> contexts = history.stream().map(saga -> {
            InvoiceOutboundSagaContext context = JSON.parseObject(saga.getOldStatePayload(), InvoiceOutboundSagaContext.class);
            if (!Objects.equals(context.getOutboundBillId(), saga.getBusinessId())
                    || !Objects.equals(context.getRootInvoiceId(), bills.get(saga.getBusinessId()).getSourceBillId())
                    || !Objects.equals(context.getRootInvoiceId(), saga.getRootBusinessId())
                    || !Objects.equals(context.getOrgId(), orgId)
                    || context.getExpectedLines() == null || context.getExpectedLines().isEmpty()
                    || context.getExpectedLines().stream().anyMatch(line -> !Objects.equals(line.getWarehouseType(), 4))) {
                throw new IllegalStateException("旧直发完成上下文与原单不一致，sagaId=" + saga.getId());
            }
            return context;
        }).toList();
        // 2. 调用逐张出库的数量分摊方法，批量核对全部待补记录；读取时不修改累计数量或任务成功状态。
        Map<Long, List<InvoiceOutboundQuantityLine>> byBill = quantities.previewBackfill(contexts, facts);
        return history.stream().map(saga -> new InvoiceOutboundQuantityBackfill(finishes.get(saga.getId()).getId(),
                finishes.get(saga.getId()).getVersion(), saga.getRootBusinessId(), saga.getBusinessId(), byBill.get(saga.getBusinessId())))
                .toList();
    }

    private List<WmsOutboundDeliveryBase> legacyOutbounds(ReservationBillInfoDto sale, Set<Long> ids, Long orgId) {
        List<WmsOutboundDeliveryBase> candidates = outbounds.selectList(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                .in(WmsOutboundDeliveryBase::getBillId, ids).eq(WmsOutboundDeliveryBase::getOrgId, orgId)
                .eq(WmsOutboundDeliveryBase::getBillStatus, WmsOutboundStatusEnum.ALL_OUTBOUND.getValue())
                .eq(WmsOutboundDeliveryBase::getIsFactoryDirect, true)
                .eq(WmsOutboundDeliveryBase::getSourceBillType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue()));
        if (candidates.isEmpty()) {
            return List.of();
        }
        List<Long> rootIds = candidates.stream().map(WmsOutboundDeliveryBase::getSourceBillId).distinct().toList();
        Set<Long> mixed = packings.selectList(new LambdaQueryWrapper<WmsPackingBase>()
                        .in(WmsPackingBase::getSourceOrderId, rootIds).eq(WmsPackingBase::getOrgId, orgId))
                .stream().map(WmsPackingBase::getSourceOrderId).collect(Collectors.toSet());
        Set<Long> delayed = invoices.selectList(new LambdaQueryWrapper<WmsInvoiceBase>()
                        .in(WmsInvoiceBase::getInvoiceId, rootIds).eq(WmsInvoiceBase::getOrgId, orgId)
                        .eq(WmsInvoiceBase::getParentId, 0).eq(WmsInvoiceBase::getSourceOrderId, sale.getReservationBillId())
                        .eq(WmsInvoiceBase::getSourceOrderType, sale.getReservationBillType())
                        .eq(WmsInvoiceBase::getBillStatus, BizOrderStatusEnum.EXECUTE.getValue())
                        .eq(WmsInvoiceBase::getShipmentStatus, WmsShipmentStatusEnum.PART_OUTBOUND.getStatus()))
                .stream().map(WmsInvoiceBase::getInvoiceId).filter(mixed::contains).collect(Collectors.toSet());
        return candidates.stream().filter(bill -> delayed.contains(bill.getSourceBillId())).toList();
    }

    /**
     * 销售变更最后一次事务中，在正式销售版本更新后补记历史出库数量，补记与变更完成状态一起提交或回滚。
     *
     * @param backfills 审批时保存的历史出库补记明细，旧任务中可能为空
     * @param orgId 原销售组织
     */
    public void applyBackfill(List<InvoiceOutboundQuantityBackfill> backfills, Long orgId) {
        if (backfills == null || backfills.isEmpty()) {
            return;
        }
        log.info("开始补记旧混合出运直发数量，outboundCount={}", backfills.size());
        // 1. 只给已成功但结果为空的本地步骤补记数量明细，不修改原请求、操作号和步骤成功状态。
        List<SagaStep> records = backfills.stream().map(backfill -> {
            SagaStep record = new SagaStep();
            record.setId(backfill.stepId());
            record.setVersion(backfill.stepVersion());
            record.setResultPayload(JSON.toJSONString(backfill.lines()));
            return record;
        }).toList();
        if (stepMapper.backfillInvoiceOutboundQuantities(records, orgId) != records.size()) {
            throw new IllegalStateException("旧直发数量补记凭证已变化，stepIds=" + records.stream().map(SagaStep::getId).toList());
        }
        // 2. 调用正常出库的数量回写方法补记来源数量及标品、赠品分类，不再次执行WMS出库或成本操作。
        List<InvoiceOutboundQuantityLine> lines = backfills.stream().flatMap(record -> record.lines().stream()).toList();
        quantities.apply(lines, false);
        quantities.saveCategories(lines);
        log.info("旧混合出运直发数量补记完成，outboundIds={}", backfills.stream()
                .map(InvoiceOutboundQuantityBackfill::outboundBillId).toList());
    }

    /**
     * 读取本出运计划单中ERP已完成、且尚未撤销或删除的各张出库数量回写记录。
     *
     * @param context 当前出库完成步骤使用的请求和业务信息
     * @return 此前已提交且尚未撤销的数量回写记录，不含当前事务数据
     */
    public List<InvoiceOutboundQuantityLine> completedLines(InvoiceOutboundSagaContext context) {
        List<SagaInstance> history = listShipSagas(List.of(context.getRootInvoiceId()), context.getOrgId()).stream()
                .filter(saga -> !Objects.equals(saga.getBusinessId(), context.getOutboundBillId())).toList();
        return completedLines(history, context.getOrgId(), false);
    }

    /**
     * 批量读取出运下仍然有效的直发出库数量凭证，包含本次销售变更未修改的SKU。
     *
     * @param invoiceIds 原出运计划单主键
     * @param orgId 当前组织
     * @return 已完成直发出库按原出运行和备货方式保存的数量
     */
    public List<InvoiceOutboundQuantityLine> completedDirectLines(Set<Long> invoiceIds, Long orgId) {
        if (invoiceIds.isEmpty()) {
            return List.of();
        }
        return completedLines(listShipSagas(new ArrayList<>(invoiceIds), orgId), orgId, true);
    }

    private List<InvoiceOutboundQuantityLine> completedLines(List<SagaInstance> history, Long orgId, boolean directOnly) {
        if (history.isEmpty()) {
            return new ArrayList<>();
        }
        Set<Long> activeIds = outbounds.selectList(new LambdaQueryWrapper<WmsOutboundDeliveryBase>()
                        .in(WmsOutboundDeliveryBase::getBillId, history.stream().map(SagaInstance::getBusinessId).toList())
                        .eq(WmsOutboundDeliveryBase::getOrgId, orgId)
                        .eq(directOnly, WmsOutboundDeliveryBase::getIsFactoryDirect, true)
                        .eq(WmsOutboundDeliveryBase::getBillStatus, WmsOutboundStatusEnum.ALL_OUTBOUND.getValue()))
                .stream().map(WmsOutboundDeliveryBase::getBillId).collect(Collectors.toSet());
        return readLines(history.stream().filter(saga -> activeIds.contains(saga.getBusinessId())).toList());
    }

    /**
     * WMS出库冲销（动作40）成功后，只扣回请求中实际冲销的出库单数量；关闭请求未冲销出库时不扣数量。
     *
     * @param remoteStep 已成功的WMS出库冲销步骤，包含登记时保存的原请求
     */
    public void reverse(SagaStep remoteStep) {
        SalesInventoryRevokeReqDto request = JSON.parseObject(remoteStep.getRequestPayload())
                .getObject("data", SalesInventoryRevokeReqDto.class);
        if (request.getShipmentReversals() == null || request.getShipmentReversals().isEmpty()) {
            return;
        }
        List<Long> outboundIds = request.getShipmentReversals().stream()
                .map(item -> item.getExecutionBill().getExecutionBillId()).distinct().toList();
        List<SagaInstance> history = sagas.list(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getDeleteFlag, 0)
                .eq(SagaInstance::getBusinessType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.SHIP.getEventType())
                .eq(SagaInstance::getOrgId, remoteStep.getOrgId())
                .in(SagaInstance::getBusinessId, outboundIds));
        List<InvoiceOutboundQuantityLine> lines = readLines(history);
        quantities.apply(lines, true);
        if (!lines.isEmpty()) {
            Set<Long> recorded = completedSteps(history).stream().filter(step -> hasPayload(step))
                    .map(SagaStep::getSagaInstanceId).collect(Collectors.toSet());
            List<Long> rootIds = history.stream().filter(saga -> recorded.contains(saga.getId()))
                    .map(SagaInstance::getRootBusinessId).distinct().toList();
            invoices.update(null, new LambdaUpdateWrapper<WmsInvoiceBase>()
                    .set(WmsInvoiceBase::getShipmentStatus, WmsShipmentStatusEnum.NO_OUTBOUND.getStatus())
                    .eq(WmsInvoiceBase::getOrgId, remoteStep.getOrgId())
                    .and(wrapper -> wrapper.in(WmsInvoiceBase::getInvoiceId, rootIds).or().in(WmsInvoiceBase::getParentId, rootIds)));
            Map<Long, InvoiceOutboundQuantityLine> sales = lines.stream().collect(Collectors.toMap(
                    InvoiceOutboundQuantityLine::saleId, line -> line, (left, right) -> left));
            sales.values().forEach(line -> {
                WmsInvoiceBase source = new WmsInvoiceBase();
                source.setSaleId(line.saleId());
                source.setSaleType(line.saleType());
                supplyProcess.refreshShippingOrderStatus(source);
            });
        }
        log.info("已按冲销出库单扣回销售及供货计划的累计出库数量，operationId={}，sourceCount={}", remoteStep.getOperationId(), lines.size());
    }

    private List<SagaInstance> listShipSagas(List<Long> invoiceIds, Long orgId) {
        return sagas.list(new LambdaQueryWrapper<SagaInstance>()
                .eq(SagaInstance::getDeleteFlag, 0)
                .eq(SagaInstance::getBusinessType, BizSourceBillTypeEnum.WMS_INVOICE_SHEET.getValue())
                .eq(SagaInstance::getBusinessEventType, SagaBusinessEventTypeEnum.SHIP.getEventType())
                .in(SagaInstance::getRootBusinessId, invoiceIds).eq(SagaInstance::getOrgId, orgId));
    }

    private List<InvoiceOutboundQuantityLine> readLines(List<SagaInstance> history) {
        List<SagaStep> completed = completedSteps(history);
        Set<Long> recorded = completed.stream().filter(step -> hasPayload(step))
                .map(SagaStep::getSagaInstanceId).collect(Collectors.toSet());
        Map<Long, SagaInstance> current = history.stream().filter(saga -> isPerOutbound(saga) || recorded.contains(saga.getId()))
                .collect(Collectors.toMap(SagaInstance::getId, saga -> saga));
        if (current.isEmpty()) {
            return new ArrayList<>();
        }
        completed = completed.stream().filter(step -> current.containsKey(step.getSagaInstanceId())).toList();
        Set<Long> expectedBills = current.values().stream().map(SagaInstance::getBusinessId).collect(Collectors.toSet());
        Set<Long> recordedBills = completed.stream().map(step -> current.get(step.getSagaInstanceId()).getBusinessId())
                .collect(Collectors.toSet());
        if (!recordedBills.equals(expectedBills) || recordedBills.size() != completed.size()) {
            throw new IllegalStateException("出库数量回写缺失或重复，sagaIds=" + current.keySet());
        }
        List<InvoiceOutboundQuantityLine> result = new ArrayList<>();
        for (SagaStep step : completed) {
            if (step.getResultPayload() == null || step.getResultPayload().isBlank()) {
                throw new IllegalStateException("逐张出库完成记录缺失，stepId=" + step.getId());
            }
            result.addAll(JSON.parseArray(step.getResultPayload(), InvoiceOutboundQuantityLine.class));
        }
        return result;
    }

    private List<SagaStep> completedSteps(List<SagaInstance> history) {
        if (history.isEmpty()) {
            return List.of();
        }
        return steps.list(new LambdaQueryWrapper<SagaStep>().eq(SagaStep::getDeleteFlag, 0)
                .in(SagaStep::getSagaInstanceId, history.stream().map(SagaInstance::getId).toList())
                .eq(SagaStep::getHandlerKey, InvoiceOutboundFinishSagaHandler.HANDLER_KEY)
                .eq(SagaStep::getStepPhase, 1).eq(SagaStep::getStepStatus, SagaStepStatusEnum.SUCCEEDED.getValue()));
    }

    private boolean hasPayload(SagaStep step) {
        return step.getResultPayload() != null && !step.getResultPayload().isBlank();
    }

    private boolean isPerOutbound(SagaInstance saga) {
        return Boolean.TRUE.equals(JSON.parseObject(saga.getOldStatePayload(), InvoiceOutboundSagaContext.class).getPerOutboundQuantity());
    }
}
