package com.huake.erp.wms.service.wms;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.huake.erp.business.dao.BizDomesticOrderProductMapper;
import com.huake.erp.business.dao.BizExportOrderProductMapper;
import com.huake.erp.business.dao.BizPurchaseOrderBaseMapper;
import com.huake.erp.business.entity.BizAfterSalesOrderProductSpu;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.BizAfterSalesOrderProductSpuService;
import com.huake.erp.business.service.BizPurchaseOrderProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanService;
import com.huake.erp.business.service.wms.common.InTransitRelatedOrderResolver;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.response.ErrorCodeModel;
import com.huake.erp.product.service.wms.InventorySkuSnapshotAssembler;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.InboundAndSupplementReservationItemDto;
import com.huake.erp.wms.api.dto.InboundAndSupplementReservationItemRespDto;
import com.huake.erp.wms.api.dto.InboundAndSupplementReservationReqDto;
import com.huake.erp.wms.api.dto.InboundAndSupplementReservationRespDto;
import com.huake.erp.wms.api.dto.InboundBillInfoDto;
import com.huake.erp.wms.api.dto.InboundBillProductInfoDto;
import com.huake.erp.wms.api.dto.InboundExternalBatchItemDto;
import com.huake.erp.wms.api.dto.InboundPositionItemDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmItemRespDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmReqDto;
import com.huake.erp.wms.api.dto.InboundReceiptConfirmRespDto;
import com.huake.erp.wms.api.dto.InboundReceiptItemDto;
import com.huake.erp.wms.api.dto.InboundReceiptReverseItemDto;
import com.huake.erp.wms.api.dto.InboundReceiptReverseItemRespDto;
import com.huake.erp.wms.api.dto.InboundReceiptReverseReqDto;
import com.huake.erp.wms.api.dto.InboundReceiptReverseRespDto;
import com.huake.erp.wms.api.dto.OperationGuardCancelReqDto;
import com.huake.erp.wms.api.dto.OperationGuardCommitReqDto;
import com.huake.erp.wms.api.dto.OperationGuardPrepareItemDto;
import com.huake.erp.wms.api.dto.OperationGuardPrepareReqDto;
import com.huake.erp.wms.api.dto.OriginSourceBillInfoDto;
import com.huake.erp.wms.api.dto.ProtectedBillInfoDto;
import com.huake.erp.wms.api.dto.RelatedOrderInfoDto;
import com.huake.erp.wms.api.dto.SourceBillProductInfoDto;
import com.huake.erp.wms.api.dto.SupplyPlanInfoDto;
import com.huake.erp.wms.api.dto.WarehouseOperationReqDto;
import com.huake.erp.wms.api.enums.InboundBatchResolveMode;
import com.huake.erp.wms.api.feign.RemoteWmsOperateService;
import com.huake.erp.wms.entity.WmsEntryBase;
import com.huake.erp.wms.entity.WmsEntryPositionSel;
import com.huake.erp.wms.entity.WmsEntryProduct;
import com.huake.erp.wms.enums.WmsActionTypeEnum;
import com.huake.erp.wms.enums.WmsEntryTypeEnum;
import com.huake.erp.wms.internal.model.EntryConfirmResult;
import com.huake.erp.wms.service.EntryConfirmFactService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 采购入库 WMS 远程调用适配层。
 */
@Service
public class WmsEntryRemoteService {

    private static final int RECEIPT_CATEGORY_PLANNED = 0;
    public static final int RECEIPT_CATEGORY_INVENTORY_PROFIT = 3;
    private static final int GUARD_REASON_CANCEL_OR_CLOSE = 0;
    private static final int REVERSE_REASON_CANCEL = 0;
    private static final int EXPIRY_NOT_APPLICABLE = 0;
    private static final int EXPIRY_KNOWN = 1;
    private static final int EXPIRY_UNKNOWN = 2;
    private static final int RECEIPT_CATEGORY_ORDINARY = 1;
    /** 超量实收行行键后缀：行键为 "实际行ID:OVER"，完成回执折叠与冻结事实解析共用。 */
    private static final String OVER_LINE_KEY_SUFFIX = EntryConfirmFactService.OVER_LINE_KEY_SUFFIX;
    /**
     * 消耗来源在途余量的入库单状态：执行中（已审核未完成）、已完成（已确认）、
     * 作废中（冲销事实可能尚未回退）。余量口径由登记链路共用。
     */
    public static final List<Integer> TRANSIT_CONSUMING_STATUSES = List.of(
            BizOrderStatusEnum.TO_CANCEL.getValue(), BizOrderStatusEnum.EXECUTE.getValue(),
            BizOrderStatusEnum.COMPLETED.getValue());

    @Resource
    private RemoteWmsOperateService remoteWmsOperateService;
    @Resource
    private InventorySkuSnapshotAssembler skuSnapshotAssembler;
    @Resource
    private BizPurchaseOrderBaseMapper purchaseOrderBaseMapper;
    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private BizDomesticOrderProductMapper domesticOrderProductMapper;
    @Resource
    private BizExportOrderProductMapper exportOrderProductMapper;
    @Resource
    private BizAfterSalesOrderProductSpuService afterSalesOrderProductSpuService;
    @Resource
    private BizSupplyPlanService supplyPlanService;
    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;
    @Resource
    private InboundBatchModeResolver inboundBatchModeResolver;
    @Resource
    private InTransitRelatedOrderResolver inTransitRelatedOrderResolver;

    public EntryConfirmResult confirm(EntryInboundCommand command) {
        EntryConfirmOperation operation = prepareConfirm(command);
        return executeConfirm(operation, command);
    }

    /**
     * 只构建确认入库的冻结远程请求，不发送 WMS；Saga 登记与同步直调共用本构建逻辑。
     *
     * <p>操作号为"ERP-ENTRY-CONFIRM-{entryId}-{事件雪花序号}"：每次审核登记独立取号，
     * 避免单据修正后重审与 WMS 已存请求摘要冲突；同一 Saga 重试仍复用冻结报文中的同一操作号。</p>
     *
     * @param command ERP 入库请求
     * @return 动作类型与完整冻结请求
     */
    public EntryConfirmOperation prepareConfirm(EntryInboundCommand command) {
        EntryInboundCommand effective = normalize(command);
        WmsEntryBase base = effective.entryBase();
        String operationId = confirmOperationId(base);
        if (supportsTransitOffset(effective)) {
            Map<Long, LineSplit> splits = planOverQuantitySplits(effective);
            InboundAndSupplementReservationReqDto data = new InboundAndSupplementReservationReqDto();
            data.setInboundBill(inboundBill(base, effective.entryBillType()));
            data.setSourceBill(sourceBill(effective));
            // 源头单据优先来源上下文携带的覆盖身份（生产=关联销售订单），缺省沿用来源订单身份（采购=采购订单）
            data.setOriginSourceBill(originSourceBill(effective));
            data.setReceiptItems(directReceiptItems(effective, splits));
            data.setExternalBatchItems(externalBatchItems(effective, splits));
            data.setPositionItems(positionItems(effective, splits));
            data.setSkuSnapshotItems(skuSnapshotAssembler.assemble(base.getOrgId(), skuIds(effective.products())));
            return new EntryConfirmOperation(WmsActionTypeEnum.INBOUND_AND_SUPPLEMENT_RESERVATION,
                    operation(operationId, base.getOrgId(), base.getEntryDate(), data));
        }
        InboundReceiptConfirmReqDto data = new InboundReceiptConfirmReqDto();
        data.setInboundBill(inboundBill(base, effective.entryBillType()));
        data.setSourceBill(sourceBill(effective));
        // 源头单据优先来源上下文携带的覆盖身份（生产=关联销售订单），缺省沿用来源订单身份（采购=采购订单）
        data.setOriginSourceBill(originSourceBill(effective));
        data.setReceiptItems(receiptItems(effective));
        data.setExternalBatchItems(externalBatchItems(effective, Map.of()));
        data.setPositionItems(positionItems(effective, Map.of()));
        data.setSkuSnapshotItems(skuSnapshotAssembler.assemble(base.getOrgId(), skuIds(effective.products())));
        return new EntryConfirmOperation(WmsActionTypeEnum.INBOUND,
                operation(operationId, base.getOrgId(), base.getEntryDate(), data));
    }

    /**
     * 把 WMS 确认回执转换为 ERP 入库确认结果；Saga 完成步骤从固化回执 JSON 还原时共用。
     *
     * <p>操作号取回执回显而非重新计算：确认操作号已事件化取号，成本结转等下游
     * 必须使用 WMS 实际执行的操作号。</p>
     *
     * @param command ERP 入库请求
     * @param action 冻结动作类型
     * @param responseData WMS 回执对象或回执 JSON 反序列化对象
     * @return 入库确认结果
     */
    public EntryConfirmResult toConfirmResult(EntryInboundCommand command, WmsActionTypeEnum action,
                                              Object responseData) {
        WmsEntryBase base = command.entryBase();
        if (WmsActionTypeEnum.INBOUND_AND_SUPPLEMENT_RESERVATION.equals(action)) {
            InboundAndSupplementReservationRespDto response = responseData instanceof
                    InboundAndSupplementReservationRespDto value ? value
                    : JSON.parseObject(JSON.toJSONString(responseData),
                    InboundAndSupplementReservationRespDto.class);
            return result(response.getOperationId(), base,
                    directSystemBatchNos(command.products(), response.getItems()));
        }
        InboundReceiptConfirmRespDto response = responseData instanceof InboundReceiptConfirmRespDto value
                ? value : JSON.parseObject(JSON.toJSONString(responseData), InboundReceiptConfirmRespDto.class);
        return result(response.getOperationId(), base, systemBatchNos(command.products(), response.getItems(),
                Objects.equals(command.receiptCategory(), RECEIPT_CATEGORY_INVENTORY_PROFIT)));
    }

    /**
     * 确认入库的事件级操作号：同一入库单每次审核登记独立取号，Saga 重试复用冻结报文原号。
     */
    public String confirmOperationId(WmsEntryBase base) {
        return "ERP-ENTRY-CONFIRM-" + base.getEntryId() + "-" + IdWorker.getId();
    }

    /**
     * 校验请求前置条件并补全采购订单默认补占上下文。
     */
    private EntryInboundCommand normalize(EntryInboundCommand command) {
        requireEntry(command.entryBase());
        if (command.entryBase().getEntryDate() == null) {
            throw invalid("入库单缺少业务生效时间");
        }
        if (command.reservationContext() == null
                && Objects.equals(command.entryBase().getSourceBillType(), BizSourceBillTypeEnum.PURCHASE_ORDER.getValue())) {
            BizPurchaseOrderBase purchase = purchaseOrderBaseMapper.selectById(command.entryBase().getSourceBillId());
            if (purchase == null) {
                throw invalid("采购订单不存在");
            }
            return command.withContext(new EntryReservationContext(
                    purchase.getFreezeRelOrderType(), purchase.getFreezeRelOrderId(), purchase.getFreezeRelOrderCode(),
                    purchase.getFreezeRelCreateBy(), purchase.getSourceOrderId(), purchase.getSourceOrderType(),
                    BizPdStockUpEnum.PURCHASE.getStockUp()));
        }
        return command;
    }

    /**
     * 同步执行冻结的确认入库请求并校验回执行完整性。
     */
    @SuppressWarnings("unchecked")
    private EntryConfirmResult executeConfirm(EntryConfirmOperation operation, EntryInboundCommand command) {
        if (WmsActionTypeEnum.INBOUND_AND_SUPPLEMENT_RESERVATION.equals(operation.action())) {
            WarehouseOperationReqDto<InboundAndSupplementReservationReqDto> request =
                    (WarehouseOperationReqDto<InboundAndSupplementReservationReqDto>) operation.request();
            InboundAndSupplementReservationRespDto response = requireSuccess(
                    remoteWmsOperateService.confirmReceiptAndSupplementReservation(request));
            EntryConfirmResult confirmResult = toConfirmResult(command, operation.action(), response);
            validateLineKeys(confirmResult.getOperationId(), response.getOperationId(), response.getItems().stream()
                    .map(InboundAndSupplementReservationItemRespDto::getLineKey).collect(Collectors.toList()),
                    command.products());
            return confirmResult;
        }
        WarehouseOperationReqDto<InboundReceiptConfirmReqDto> request =
                (WarehouseOperationReqDto<InboundReceiptConfirmReqDto>) operation.request();
        InboundReceiptConfirmRespDto response = requireSuccess(remoteWmsOperateService.confirmReceipt(request));
        EntryConfirmResult confirmResult = toConfirmResult(command, operation.action(), response);
        validateLineKeys(confirmResult.getOperationId(), response.getOperationId(), response.getItems().stream()
                .map(InboundReceiptConfirmItemRespDto::getLineKey).collect(Collectors.toList()),
                command.products());
        return confirmResult;
    }

    /**
     * 只构建门禁准备的冻结远程请求，不发送 WMS；操作号按入库单稳定，冲销 Saga 重试复用。
     *
     * <p>保护行优先按确认 Saga 冻结实收行组装：超量拆分行的合成行身份只在冻结报文中，
     * WMS 按行 ID 匹配实收，单行总量报文恒缺超量段致动作 18 库存不足（TX-144）；
     * 无冻结记录的历史单据回退按单据产品行组装。</p>
     *
     * @param command 入库门禁命令
     * @return 完整冻结请求
     */
    public WarehouseOperationReqDto<OperationGuardPrepareReqDto> prepareGuardRequest(EntryGuardCommand command) {
        requireEntry(command.entryBase());
        WmsEntryBase base = command.entryBase();
        String operationId = operationId(base.getWmsGuardPrepareOperationId(),
                "ERP-ENTRY-GUARD-" + command.entryBillType() + "-" + base.getEntryId());
        OperationGuardPrepareReqDto data = new OperationGuardPrepareReqDto();
        data.setProtectedBill(protectedBill(base, command.entryBillType()));
        data.setReasonCode(GUARD_REASON_CANCEL_OR_CLOSE);
        data.setProducts(guardItems(command));
        return operation(operationId, base.getOrgId(), base.getEntryDate(), data);
    }

    /**
     * 只构建门禁取消的冻结远程请求，不发送 WMS；操作号按入库单稳定，供历史同步解冻和
     * 冲销 Saga 在动作 4 明确拒绝时释放动作 18 锁量。
     *
     * @param command 入库门禁命令
     * @return 完整冻结请求
     */
    public WarehouseOperationReqDto<OperationGuardCancelReqDto> prepareGuardCancel(EntryGuardCommand command) {
        String prepareOperationId = requiredText(command.entryBase().getWmsGuardPrepareOperationId(),
                "入库单不存在操作保护记录");
        OperationGuardCancelReqDto data = new OperationGuardCancelReqDto();
        data.setProtectedBill(protectedBill(command.entryBase(), command.entryBillType()));
        data.setPrepareOperationId(prepareOperationId);
        data.setCancelReasonCode(GUARD_REASON_CANCEL_OR_CLOSE);
        String operationId = "ERP-ENTRY-GUARD-CANCEL-" + command.entryBillType() + "-"
                + command.entryBase().getEntryId();
        return operation(operationId, command.entryBase().getOrgId(), command.entryBase().getEntryDate(), data);
    }

    public void cancelGuard(EntryGuardCommand command) {
        requireSuccess(remoteWmsOperateService.cancelGuard(prepareGuardCancel(command)));
        command.entryBase().setWmsGuardPrepareOperationId(null);
    }

    /**
     * 冲销已完成入库，并返回本次 WMS 逆向操作号供成本结转查询实际事实。
     *
     * @param command 入库冲销命令
     * @return WMS 逆向操作号
     */
    public String reverse(EntryReverseCommand command) {
        WarehouseOperationReqDto<InboundReceiptReverseReqDto> request = prepareReverse(command);
        InboundReceiptReverseRespDto response = requireSuccess(remoteWmsOperateService.reverseReceipt(request));
        validateReverseResponse(request.getOperationId(), request.getData().getReverseItems(), response);
        return response.getOperationId();
    }

    /**
     * 只构建冲销入库的冻结远程请求，不发送 WMS；操作号沿用"ERP-ENTRY-REVERSE-{类型}-{entryId}"稳定不变。
     *
     * @param command 入库冲销命令
     * @return 完整冻结请求
     */
    public WarehouseOperationReqDto<InboundReceiptReverseReqDto> prepareReverse(EntryReverseCommand command) {
        requireEntry(command.entryBase());
        String prepareOperationId = requiredText(command.entryBase().getWmsGuardPrepareOperationId(),
                "冲销入库前必须先建立操作保护");
        InboundReceiptReverseReqDto data = new InboundReceiptReverseReqDto();
        data.setInboundBill(inboundBill(command.entryBase(), command.entryBillType()));
        data.setSourceBill(reverseSourceBill(command));
        // 在途冲销沿用确认入库时的源头单据身份（来源上下文覆盖身份或来源订单）
        data.setOriginSourceBill(originSourceBill(command.sourceContext()));
        List<InboundReceiptReverseItemDto> reverseItems = reverseItems(command);
        data.setReverseItems(reverseItems);
        data.setPrepareOperationId(prepareOperationId);
        data.setReverseReasonCode(REVERSE_REASON_CANCEL);
        String operationId = "ERP-ENTRY-REVERSE-" + command.entryBillType() + "-"
                + command.entryBase().getEntryId();
        return operation(operationId, command.entryBase().getOrgId(), command.entryBase().getEntryDate(), data);
    }

    private void validateReverseResponse(String operationId, List<InboundReceiptReverseItemDto> expected,
                                         InboundReceiptReverseRespDto response) {
        validateOperationId(operationId, response.getOperationId());
        if (response.getItems() == null || response.getItems().size() != expected.size()) {
            throw invalid("WMS冲销入库返回明细不完整");
        }
        Map<String, InboundReceiptReverseItemRespDto> results = response.getItems().stream()
                .collect(Collectors.toMap(InboundReceiptReverseItemRespDto::getLineKey, item -> item,
                        (left, right) -> {
                            throw invalid("WMS冲销入库返回重复产品行");
                        }));
        for (InboundReceiptReverseItemDto item : expected) {
            String lineKey = item.getInboundBillProduct().getLineKey();
            InboundReceiptReverseItemRespDto result = results.get(lineKey);
            if (result == null || !Objects.equals(result.getStatus(), 1)
                    || result.getReversedQuantity() == null
                    || item.getReverseQuantity().compareTo(result.getReversedQuantity()) != 0) {
                throw invalid("WMS冲销入库返回数量不一致");
            }
        }
    }

    /**
     * 只构建门禁提交的冻结远程请求，不发送 WMS；操作号按入库单稳定，冲销 Saga 重试复用。
     *
     * @param command 入库门禁命令
     * @return 完整冻结请求
     */
    public WarehouseOperationReqDto<OperationGuardCommitReqDto> prepareGuardCommit(EntryGuardCommand command) {
        String prepareOperationId = requiredText(command.entryBase().getWmsGuardPrepareOperationId(),
                "入库单不存在操作保护记录");
        OperationGuardCommitReqDto data = new OperationGuardCommitReqDto();
        data.setProtectedBill(protectedBill(command.entryBase(), command.entryBillType()));
        data.setPrepareOperationId(prepareOperationId);
        String operationId = "ERP-ENTRY-GUARD-COMMIT-" + command.entryBillType() + "-"
                + command.entryBase().getEntryId();
        return operation(operationId, command.entryBase().getOrgId(), command.entryBase().getEntryDate(), data);
    }

    private EntryConfirmResult result(String operationId, WmsEntryBase base, Map<Long, String> systemBatchNos) {
        EntryConfirmResult result = new EntryConfirmResult();
        result.setOperationId(operationId);
        result.setEffectiveAt(toLocalDateTime(base));
        result.setSystemBatchNos(systemBatchNos);
        return result;
    }

    private List<InboundReceiptItemDto> receiptItems(EntryInboundCommand command) {
        boolean transitOffsetSupported = supportsTransitOffset(command);
        return command.products().stream().map(product -> {
            InboundReceiptItemDto item = new InboundReceiptItemDto();
            item.setInboundBillProduct(inboundLine(product));
            item.setSourceBillProduct(sourceLine(command.sourceContext(), product));
            item.setPdId(product.getPdId());
            item.setSkuPdId(product.getSkuPdId());
            item.setReceivedQuantity(receivedQuantity(product));
            item.setReceiptCategory(command.receiptCategory() == null
                    ? transitOffsetSupported ? RECEIPT_CATEGORY_PLANNED : 1 : command.receiptCategory());
            item.setBatchResolveMode(inboundBatchModeResolver.resolve(command.entryBase(), item.getReceiptCategory()));
            // 盘盈按落位判断：有原批次则继承，无原批次的零账面盘盈由 WMS 新建批次。
            if (Objects.equals(item.getReceiptCategory(), RECEIPT_CATEGORY_INVENTORY_PROFIT)) {
                item.setBatchResolveMode(null);
            }
            item.setInTransitOffsetQuantity(transitOffsetSupported ? receivedQuantity(product) : BigDecimal.ZERO);
            item.setBusinessTime(toLocalDateTime(command.entryBase()));
            return item;
        }).collect(Collectors.toList());
    }

    /**
     * 按来源在途余量把超量产品行拆成"计划内 + 超量"两条实收行的拆分计划。
     *
     * <p>余量 = 来源行计划量 − 已确认入库 − 执行中入库（不含本单），由采购/生产/委外
     * 登记链路计算并随命令传入；未提供余量的行不拆分，保持原"全额冲销"报文。
     * 同一来源行的多个执行行按命令顺序共享余量预算。
     * 超过余量的部分统一拆为超量行（类别 1，offset=0）下发 WMS，不冲减在途，
     * 保持与 release 现网行为一致（不阻断审核，超量部分作为普通可用库存/赠品入库；
     * 工厂直发例外——超量行随行补占关联订单专项归属，见
     * {@link #factoryDirectOverSupplement(EntryInboundCommand, EntryReservationContext)}）。</p>
     */
    private Map<Long, LineSplit> planOverQuantitySplits(EntryInboundCommand command) {
        Map<Long, BigDecimal> remainingByLine = command.transitRemainingByExecutionLine();
        if (remainingByLine == null || remainingByLine.isEmpty()) {
            return Map.of();
        }
        Map<Long, LineSplit> splits = new LinkedHashMap<>();
        Map<Long, BigDecimal> budgetBySourceLine = new HashMap<>();
        for (WmsEntryProduct product : command.products()) {
            BigDecimal remaining = remainingByLine.get(product.getId());
            if (remaining == null) {
                continue;
            }
            BigDecimal quantity = receivedQuantity(product);
            Long sourceLineId = command.sourceContext() == null ? null
                    : command.sourceContext().sourceLineByExecutionLine().get(product.getId());
            BigDecimal budget = sourceLineId == null ? remaining
                    : budgetBySourceLine.computeIfAbsent(sourceLineId, key -> remaining);
            if (budget.compareTo(quantity) >= 0) {
                if (sourceLineId != null) {
                    budgetBySourceLine.put(sourceLineId, budget.subtract(quantity));
                }
                continue;
            }
            BigDecimal planned = budget.max(BigDecimal.ZERO);
            // 计划内为 0 时超量行沿用真实行身份，无需合成行
            splits.put(product.getId(), new LineSplit(planned, quantity.subtract(planned),
                    planned.signum() > 0 ? IdWorker.getId() : null));
            if (sourceLineId != null) {
                budgetBySourceLine.put(sourceLineId, BigDecimal.ZERO);
            }
        }
        return splits;
    }

    /**
     * 单行超量拆分结果：计划内数量与超量数量；计划内数量大于 0 时超量行使用合成行 ID。
     *
     * @param plannedQuantity 计划内数量（冲销在途的部分）
     * @param overQuantity 超量数量（普通实收、不冲在途的部分）
     * @param overLineId 超量行合成行 ID；计划内数量为 0 时为 null（沿用真实行身份）
     */
    private record LineSplit(BigDecimal plannedQuantity, BigDecimal overQuantity, Long overLineId) {
    }

    private List<InboundAndSupplementReservationItemDto> directReceiptItems(EntryInboundCommand command,
                                                                            Map<Long, LineSplit> splits) {
        EntryReservationContext context = command.reservationContext();
        // 工厂直发（关联内销/出口/售后订单）全量补占：直发货不进仓、到货即发客户，入库量就是发货能力，
        // 不受 needFreezeNum（供货计划需冻结量）预算封顶；非直发仍按需冻结量补占
        boolean factoryDirectFullSupplement = factoryDirectOverSupplement(command, context);
        List<InboundAndSupplementReservationItemDto> items = new ArrayList<>();
        for (WmsEntryProduct product : command.products()) {
            LineSplit split = splits.get(product.getId());
            BigDecimal quantity = receivedQuantity(product);
            BigDecimal supplement = Objects.requireNonNullElse(product.getNeedFreezeNum(), BigDecimal.ZERO)
                    .max(BigDecimal.ZERO).min(quantity);
            if (split == null) {
                items.add(directItem(command, context, product, product.getId(),
                        String.valueOf(product.getId()), quantity, RECEIPT_CATEGORY_PLANNED, quantity,
                        factoryDirectFullSupplement ? quantity : supplement));
                continue;
            }
            // 计划内行：真实行身份，冲销量=计划内数量；补占量只随计划内行；直发全量补占不受需冻结量封顶
            if (split.plannedQuantity().signum() > 0) {
                items.add(directItem(command, context, product, product.getId(),
                        String.valueOf(product.getId()), split.plannedQuantity(), RECEIPT_CATEGORY_PLANNED,
                        split.plannedQuantity(), factoryDirectFullSupplement
                                ? split.plannedQuantity()
                                : supplement.min(split.plannedQuantity())));
            }
            // 超量行：普通实收（类别 1，不冲销在途）；直发全量补占时超量部分同样补占关联订单，
            // 归属到同一销售/售后订单的采购专项桶，保证出运计划单备货量与拣配能力覆盖实际到货量
            if (split.overQuantity().signum() > 0) {
                boolean synthetic = split.overLineId() != null;
                items.add(directItem(command, context, product,
                        synthetic ? split.overLineId() : product.getId(),
                        synthetic ? product.getId() + OVER_LINE_KEY_SUFFIX : String.valueOf(product.getId()),
                        split.overQuantity(), RECEIPT_CATEGORY_ORDINARY, BigDecimal.ZERO,
                        factoryDirectFullSupplement ? split.overQuantity() : BigDecimal.ZERO));
            }
        }
        return items;
    }

    /**
     * 工厂直发全量补占判定。
     *
     * <p>工厂直发业务允许超收超发：直发到货不进仓、入库即发客户，实收量就是拣配发货能力，
     * 因此工厂直发入库的实收全量（计划内与超量部分）均补占关联订单，归属到同一销售/售后
     * 订单的采购专项桶，不再落入 needFreezeNum（供货计划需冻结量）预算封顶——直发分批到货
     * 累计超过需冻结量时，超出部分仍能建立承诺，保证出运计划单备货量覆盖实际到货量。
     * 非直发（含手工采购、赠品等其他关联类型）维持按需冻结量补占、超量落无主公共库存的行为。</p>
     *
     * @param command ERP 入库请求
     * @param context 采购订单默认补占上下文
     * @return 是否按实收全量补占关联订单
     */
    private boolean factoryDirectOverSupplement(EntryInboundCommand command, EntryReservationContext context) {
        return Boolean.TRUE.equals(command.entryBase().getIsFactoryDirect())
                && context != null
                && (Objects.equals(context.relatedOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())
                || Objects.equals(context.relatedOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue())
                || Objects.equals(context.relatedOrderType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue()));
    }

    private InboundAndSupplementReservationItemDto directItem(EntryInboundCommand command,
                                                              EntryReservationContext context,
                                                              WmsEntryProduct product, Long lineId, String lineKey,
                                                              BigDecimal quantity, int receiptCategory,
                                                              BigDecimal offsetQuantity, BigDecimal supplement) {
        InboundAndSupplementReservationItemDto item = new InboundAndSupplementReservationItemDto();
        InboundBillProductInfoDto line = new InboundBillProductInfoDto();
        line.setInboundBillPdId(lineId);
        line.setLineKey(lineKey);
        item.setInboundBillProduct(line);
        item.setSourceBillProduct(sourceLine(command.sourceContext(), product));
        if (supplement.signum() > 0) {
            if (context == null) {
                throw invalid("入库需补占但缺少关联单据上下文");
            }
            item.setRelatedOrder(relatedOrder(context, product));
            item.setSupplyPlan(supplyPlan(context, product));
            item.setStockUpType(context.stockUp());
        }
        item.setPdId(product.getPdId());
        item.setSkuPdId(product.getSkuPdId());
        item.setReceivedQuantity(quantity);
        item.setReceiptCategory(receiptCategory);
        item.setBatchResolveMode(inboundBatchModeResolver.resolve(command.entryBase(), receiptCategory));
        item.setInTransitOffsetQuantity(offsetQuantity);
        item.setSupplementReservationQuantity(supplement);
        item.setBusinessTime(toLocalDateTime(command.entryBase()));
        return item;
    }

    /**
     * 根据采购订单和实际入库产品行建立来源订单上下文。
     *
     * <p>采购订单由供货计划转单生成时（订单冻结关联销售订单快照），入库、在途冲销与
     * 入库补占流水的源头单据与在途形成同口径取该销售订单；手工采购无关联快照时
     * 源头回落为采购订单本身。</p>
     *
     * @param entryBase 入库单基础信息
     * @param products 实际入库产品行
     * @return 来源订单上下文
     */
    public EntrySourceContext purchaseSourceContext(WmsEntryBase entryBase, List<WmsEntryProduct> products) {
        BizPurchaseOrderBase purchase = purchaseOrderBaseMapper.selectById(entryBase.getSourceBillId());
        if (purchase == null) {
            throw invalid("采购订单不存在");
        }
        Map<Long, Long> sourceLineByExecutionLine = new HashMap<>();
        List<BizPurchaseOrderProduct> sourceProducts = purchaseOrderProductService
                .findProductByOrderIds(List.of(purchase.getOrderId()));
        for (WmsEntryProduct product : products) {
            List<BizPurchaseOrderProduct> matches = sourceProducts.stream()
                    .filter(source -> Objects.equals(source.getPdId(), product.getPdId())
                            && Objects.equals(source.getSkuPdId(), product.getSkuPdId()))
                    .toList();
            if (matches.size() != 1) {
                throw invalid("采购订单产品行不存在或不唯一");
            }
            sourceLineByExecutionLine.put(product.getId(), matches.get(0).getId());
        }
        BusinessBillInfoDto sourceBill = new BusinessBillInfoDto();
        sourceBill.setBusinessBillType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        sourceBill.setBusinessBillId(purchase.getOrderId());
        sourceBill.setBusinessBillCode(purchase.getOrderCode());
        sourceBill.setBusinessBillCreatorId(purchase.getPreparedBy());
        OriginSourceBillInfoDto originSourceBill = inTransitRelatedOrderResolver.resolveOriginSourceBill(
                purchase.getFreezeRelOrderType(), purchase.getFreezeRelOrderId(),
                purchase.getFreezeRelOrderCode(), purchase.getFreezeRelCreateBy());
        return new EntrySourceContext(sourceBill, sourceLineByExecutionLine, originSourceBill);
    }

    private List<InboundExternalBatchItemDto> externalBatchItems(EntryInboundCommand command,
                                                                 Map<Long, LineSplit> splits) {
        WmsEntryBase base = command.entryBase();
        List<WmsEntryProduct> products = command.products();
        Map<Long, Integer> expiryStatusMap = skuSnapshotAssembler.assemble(base.getOrgId(), skuIds(products)).stream()
                .collect(Collectors.toMap(item -> item.getSkuPdId(), item -> item.getExpiryEnabled()));
        return allocatePositions(products, splits).stream().map(slice -> {
            WmsEntryProduct product = slice.product();
            WmsEntryPositionSel position = slice.position();
            InboundExternalBatchItemDto item = new InboundExternalBatchItemDto();
            item.setDetailKey(detailKey(slice));
            item.setInboundBillProduct(sliceLine(product, splits.get(product.getId()), slice.overSide()));
            item.setExternalBatchDraftKey(externalBatchKey(slice));
            item.setExternalBatchNo(Objects.toString(position.getExternalBatchNo(), ""));
            item.setProductionDate(position.getProductionDate());
            item.setExpiryDate(position.getExpiryDate());
            item.setExpiryDataStatus(expiryDataStatus(expiryStatusMap.get(product.getSkuPdId()), position));
            item.setQuantity(requiredPositive(slice.quantity(), "仓位入库数量必须大于0"));
            return item;
        }).collect(Collectors.toList());
    }

    /**
     * 组装仓位落位报文。
     *
     * <p>新建批次模式（CREATE）下仓位行不得携带系统批次字段——WMS 新建型入库禁止指定系统批次号；
     * TX-097 继承契约下线前生成的存量质检拆分草稿仓位行可能残留继承批次预填字段，
     * 发送前统一清洗，避免确认请求被 WMS 终态拒绝。盘盈等继承模式仍原样传输。</p>
     *
     * @param command ERP 入库请求
     * @param splits   超量拆分计划
     * @return 仓位落位明细
     */
    private List<InboundPositionItemDto> positionItems(EntryInboundCommand command, Map<Long, LineSplit> splits) {
        WmsEntryBase base = command.entryBase();
        boolean createBatchMode = InboundBatchResolveMode.CREATE.getCode()
                .equals(inboundBatchModeResolver.resolve(base, command.receiptCategory()));
        return allocatePositions(command.products(), splits).stream().map(slice -> {
            WmsEntryProduct product = slice.product();
            WmsEntryPositionSel position = slice.position();
            InboundPositionItemDto item = new InboundPositionItemDto();
            item.setDetailKey(detailKey(slice));
            item.setWarehouseId(base.getWarehouseId());
            item.setPositionId(position.getPositionId());
            item.setExternalBatchDraftKey(externalBatchKey(slice));
            if (createBatchMode) {
                // 新建批次模式不携带系统批次字段，系统批次由 WMS 收货时生成
                item.setSystemBatchNo("");
                item.setSourceReceiptBatchKey(null);
            } else {
                item.setSystemBatchNo(position.getSystemBatchNo());
                item.setSystemBatchType(position.getSystemBatchType());
                item.setSourceReceiptBatchKey(position.getSourceReceiptBatchKey());
            }
            item.setExternalBatchNo(Objects.toString(position.getExternalBatchNo(), ""));
            item.setQuantity(requiredPositive(slice.quantity(), "仓位入库数量必须大于0"));
            return item;
        }).collect(Collectors.toList());
    }

    /**
     * 落位按行拆分：未拆分行一比一保留；拆分行先填满计划内数量，余量归超量行。
     * 跨拆分边界的落位拆成两段，超量段使用带 ":OVER" 后缀的稳定键，
     * 避免计划内行与超量行共用同一批次草稿键导致 WMS 落位互相串行。
     */
    private List<PositionSlice> allocatePositions(List<WmsEntryProduct> products, Map<Long, LineSplit> splits) {
        List<PositionSlice> slices = new ArrayList<>();
        for (WmsEntryProduct product : products) {
            List<WmsEntryPositionSel> positions = product.getFreightSpaceList();
            if (CollUtil.isEmpty(positions)) {
                throw invalid("入库产品缺少仓位批次明细");
            }
            LineSplit split = splits.get(product.getId());
            if (split == null) {
                positions.forEach(position -> slices.add(
                        new PositionSlice(product, position, position.getCount(), false, false)));
                continue;
            }
            BigDecimal plannedLeft = split.plannedQuantity();
            for (WmsEntryPositionSel position : positions) {
                BigDecimal count = requiredPositive(position.getCount(), "仓位入库数量必须大于0");
                if (plannedLeft.signum() <= 0) {
                    slices.add(new PositionSlice(product, position, count, true, false));
                } else if (plannedLeft.compareTo(count) >= 0) {
                    slices.add(new PositionSlice(product, position, count, false, false));
                    plannedLeft = plannedLeft.subtract(count);
                } else {
                    slices.add(new PositionSlice(product, position, plannedLeft, false, true));
                    slices.add(new PositionSlice(product, position, count.subtract(plannedLeft), true, true));
                    plannedLeft = BigDecimal.ZERO;
                }
            }
        }
        if (slices.isEmpty()) {
            throw invalid("入库单缺少仓位批次明细");
        }
        return slices;
    }

    /**
     * 落位拆分片段：quantity 为本段数量；boundary 表示跨计划/超量边界拆出的段。
     *
     * @param product 所属实际入库产品行
     * @param position 原落位明细
     * @param quantity 本段数量
     * @param overSide 是否归属超量行
     * @param boundary 是否为跨边界拆出的段
     */
    private record PositionSlice(WmsEntryProduct product, WmsEntryPositionSel position, BigDecimal quantity,
                                 boolean overSide, boolean boundary) {
    }

    /**
     * 批次/落位稳定键：超量侧行只有跨边界段需要后缀，整段归超量行的落位沿用原键。
     */
    private String detailKey(PositionSlice slice) {
        String key = detailKey(slice.position());
        return slice.overSide() && slice.boundary() ? key + OVER_LINE_KEY_SUFFIX : key;
    }

    private String externalBatchKey(PositionSlice slice) {
        String key = externalBatchKey(slice.position());
        return slice.overSide() && slice.boundary() ? key + OVER_LINE_KEY_SUFFIX : key;
    }

    /**
     * 落位所属实收行身份：计划内段用真实行；超量段在存在计划内行时用合成行，
     * 纯超量行（计划内为 0）沿用真实行身份。
     */
    private InboundBillProductInfoDto sliceLine(WmsEntryProduct product, LineSplit split, boolean overSide) {
        InboundBillProductInfoDto line = new InboundBillProductInfoDto();
        if (overSide && split != null && split.overLineId() != null) {
            line.setInboundBillPdId(split.overLineId());
            line.setLineKey(product.getId() + OVER_LINE_KEY_SUFFIX);
        } else {
            line.setInboundBillPdId(product.getId());
            line.setLineKey(String.valueOf(product.getId()));
        }
        return line;
    }

    private List<InboundReceiptReverseItemDto> reverseItems(EntryReverseCommand command) {
        List<InboundReceiptReverseItemDto> frozen = command.frozenReverseItems();
        if (frozen != null) {
            validateFrozenReverseItems(frozen, command.products());
            return frozen.stream()
                    .filter(item -> item.getReverseQuantity() != null
                            && item.getReverseQuantity().compareTo(BigDecimal.ZERO) > 0)
                    .collect(Collectors.toList());
        }
        return command.products().stream().filter(product -> receivedQuantity(product).compareTo(BigDecimal.ZERO) > 0).map(product -> {
            InboundReceiptReverseItemDto item = new InboundReceiptReverseItemDto();
            item.setInboundBillProduct(inboundLine(product));
            item.setSourceBillProduct(sourceLine(command.sourceContext(), product));
            item.setPdId(product.getPdId());
            item.setSkuPdId(product.getSkuPdId());
            item.setReverseQuantity(receivedQuantity(product));
            return item;
        }).collect(Collectors.toList());
    }

    /**
     * 冲销行必须与确认冻结行一致：超量拆分行的合成行身份只存在于冻结报文中，
     * 数量与单据不一致说明确认事实与单据数据偏离，直接拒绝而不是冲错行。
     */
    private void validateFrozenReverseItems(List<InboundReceiptReverseItemDto> frozen,
                                            List<WmsEntryProduct> products) {
        Map<Long, BigDecimal> frozenQuantityByProduct = new HashMap<>();
        for (InboundReceiptReverseItemDto item : frozen) {
            frozenQuantityByProduct.merge(parseExecutionLineId(item.getInboundBillProduct().getLineKey()),
                    item.getReverseQuantity(), BigDecimal::add);
        }
        for (WmsEntryProduct product : products) {
            if (product.getWarehouseEntryCount() == null || product.getWarehouseEntryCount().signum() <= 0) {
                continue;
            }
            BigDecimal frozenQuantity = frozenQuantityByProduct.get(product.getId());
            if (frozenQuantity == null || product.getWarehouseEntryCount().compareTo(frozenQuantity) != 0) {
                throw invalid("冲销行与确认冻结行数量不一致: " + product.getId());
            }
        }
    }

    /**
     * 从冻结行键还原实际入库产品行：计划内行是纯行 ID，超量行是 "行ID:OVER"。
     */
    private Long parseExecutionLineId(String lineKey) {
        int suffixIndex = lineKey.indexOf(OVER_LINE_KEY_SUFFIX);
        return Long.parseLong(suffixIndex > 0 ? lineKey.substring(0, suffixIndex) : lineKey);
    }

    private List<OperationGuardPrepareItemDto> guardItems(List<WmsEntryProduct> products) {
        return products.stream().filter(product -> receivedQuantity(product).compareTo(BigDecimal.ZERO) > 0).map(product -> {
            OperationGuardPrepareItemDto item = new OperationGuardPrepareItemDto();
            item.setProtectedBillProduct(line(product));
            item.setPdId(product.getPdId());
            item.setSkuPdId(product.getSkuPdId());
            item.setGuardedQuantity(receivedQuantity(product));
            return item;
        }).collect(Collectors.toList());
    }

    /**
     * 组装保护明细行：有确认冻结行时按冻结行组装，无冻结记录回退单据产品行总量。
     *
     * <p>冻结行由冲销 Saga 登记侧从最近一次确认 Saga 报文提取；计划内行与超量合成行
     * 各自成行、各带分段实收量，与 WMS 入库实收的行身份一一对应。</p>
     *
     * @param command 入库门禁命令
     * @return 保护明细行
     */
    private List<OperationGuardPrepareItemDto> guardItems(EntryGuardCommand command) {
        List<OperationGuardPrepareItemDto> frozen = command.frozenGuardItems();
        if (frozen != null) {
            validateFrozenGuardItems(frozen, command.products());
            return frozen.stream()
                    .filter(item -> item.getGuardedQuantity() != null
                            && item.getGuardedQuantity().compareTo(BigDecimal.ZERO) > 0)
                    .collect(Collectors.toList());
        }
        return guardItems(command.products());
    }

    /**
     * 保护行必须与确认冻结行一致：超量拆分行的合成行身份只存在于冻结报文中，
     * 数量与单据不一致说明确认事实与单据数据偏离，直接拒绝而不是锁错行。
     */
    private void validateFrozenGuardItems(List<OperationGuardPrepareItemDto> frozen,
                                          List<WmsEntryProduct> products) {
        Map<Long, BigDecimal> frozenQuantityByProduct = new HashMap<>();
        for (OperationGuardPrepareItemDto item : frozen) {
            frozenQuantityByProduct.merge(parseExecutionLineId(item.getProtectedBillProduct().getLineKey()),
                    item.getGuardedQuantity(), BigDecimal::add);
        }
        for (WmsEntryProduct product : products) {
            if (product.getWarehouseEntryCount() == null || product.getWarehouseEntryCount().signum() <= 0) {
                continue;
            }
            BigDecimal frozenQuantity = frozenQuantityByProduct.get(product.getId());
            if (frozenQuantity == null || product.getWarehouseEntryCount().compareTo(frozenQuantity) != 0) {
                throw invalid("保护行与确认冻结行数量不一致: " + product.getId());
            }
        }
    }

    private RelatedOrderInfoDto relatedOrder(EntryReservationContext context, WmsEntryProduct product) {
        Integer type = context.relatedOrderType();
        Long orderId = context.relatedOrderId();
        if (type == null || orderId == null) {
            throw invalid("直发采购缺少关联销售或售后订单");
        }
        Long lineId;
        if (Objects.equals(type, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue())) {
            List<BizDomesticOrderProduct> matched = domesticOrderProductMapper.selectProductByOrderPdId(List.of(orderId), List.of(product.getPdId()));
            lineId = uniqueLineId(matched.stream().map(BizDomesticOrderProduct::getId).collect(Collectors.toList()));
        } else if (Objects.equals(type, BizSourceBillTypeEnum.EXPORT_ORDER.getValue())) {
            List<BizExportOrderProduct> matched = exportOrderProductMapper.selectProductByOrderPdId(List.of(orderId), List.of(product.getPdId()));
            lineId = uniqueLineId(matched.stream().map(BizExportOrderProduct::getId).collect(Collectors.toList()));
        } else if (Objects.equals(type, BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue())) {
            // 售后单产品明细为 SPU/SKU 两级新表；补占归属的行身份取 SPU 行 id（SPU 表冗余 pd_id，按 pdId 匹配），
            // 与库存备货预留、出运计划承诺查询、拣配分配的源单行口径一致，SKU 粒度由归属桶键 sku_pd_id 区分；
            // 在途形成的关联行仍按 SKU 维度解析（InTransitRelatedOrderResolver），在途冲销按采购订单行匹配，与本归属互不引用
            List<BizAfterSalesOrderProductSpu> matched = afterSalesOrderProductSpuService.list(
                    new LambdaQueryWrapper<BizAfterSalesOrderProductSpu>()
                            .eq(BizAfterSalesOrderProductSpu::getBillId, orderId)
                            .eq(BizAfterSalesOrderProductSpu::getPdId, product.getPdId()));
            lineId = uniqueLineId(matched.stream().map(BizAfterSalesOrderProductSpu::getId)
                    .collect(Collectors.toList()));
        } else {
            throw invalid("直发采购关联订单类型不支持: " + type);
        }
        RelatedOrderInfoDto result = new RelatedOrderInfoDto();
        result.setRelatedOrderType(type);
        result.setRelatedOrderId(orderId);
        result.setRelatedOrderLineId(lineId);
        result.setRelatedOrderCode(requiredText(context.relatedOrderCode(), "入库需补占缺少关联订单编号"));
        result.setRelatedOrderCreatorId(Objects.requireNonNull(context.relatedOrderCreatorId(), "入库需补占缺少关联订单制单人"));
        return result;
    }

    private SupplyPlanInfoDto supplyPlan(EntryReservationContext context, WmsEntryProduct product) {
        if (context.supplyPlanId() == null) {
            throw invalid("入库需补占缺少供货计划来源");
        }
        BizSupplyPlanBase plan = supplyPlanService.getById(context.supplyPlanId());
        if (plan == null) {
            throw invalid("供货计划单不存在");
        }
        List<BizSupplyPlanProductSku> matches = supplyPlanProductService.getProductBySupplyPlanId(plan.getId()).stream()
                .flatMap(item -> item.getSkuList() == null ? java.util.stream.Stream.empty() : item.getSkuList().stream())
                .filter(item -> Objects.equals(item.getSkuPdId(), product.getSkuPdId())
                        && Objects.equals(item.getStockUp(), context.stockUp()))
                .collect(Collectors.toList());
        if (matches.size() != 1) {
            throw invalid("供货计划SKU映射不存在或不唯一");
        }
        SupplyPlanInfoDto result = new SupplyPlanInfoDto();
        result.setSupplyPlanId(plan.getId());
        result.setSupplyPlanProductId(matches.get(0).getProductId());
        result.setSupplyPlanCode(plan.getCode());
        result.setSupplyPlanCreatorId(plan.getPreparedBy());
        return result;
    }

    private InboundBillInfoDto inboundBill(WmsEntryBase base, Integer entryBillType) {
        InboundBillInfoDto bill = new InboundBillInfoDto();
        bill.setInboundBillType(entryBillType);
        bill.setInboundBillId(base.getEntryId());
        bill.setInboundBillCode(base.getBillCode());
        bill.setInboundBillCreatorId(base.getPreparedBy());
        return bill;
    }

    /**
     * 入库的来源单据。采购、生产、委外入库必须使用订单身份，以便匹配订单形成的在途。
     */
    private BusinessBillInfoDto sourceBill(EntryInboundCommand command) {
        return command.sourceContext() == null ? null : command.sourceContext().sourceBill();
    }

    /**
     * 冲销仍沿用确认入库时的来源单据身份。
     */
    private BusinessBillInfoDto sourceBill(EntryReverseCommand command) {
        return command.sourceContext() == null ? null : command.sourceContext().sourceBill();
    }

    /**
     * 冲销入库的业务单据身份：优先沿用来源上下文，作废等链路未携带时按入库单兜底。
     *
     * <p>补占释放（动作 1）流水直接以该身份落业务单据，缺失时与补占创建（动作 0）、
     * 冲销（动作 4）的入库单口径不一致，兜底保证三条流水身份可配对溯源。</p>
     */
    private BusinessBillInfoDto reverseSourceBill(EntryReverseCommand command) {
        BusinessBillInfoDto source = sourceBill(command);
        if (source != null) {
            return source;
        }
        BusinessBillInfoDto fallback = new BusinessBillInfoDto();
        fallback.setBusinessBillType(command.entryBillType());
        fallback.setBusinessBillId(command.entryBase().getEntryId());
        fallback.setBusinessBillCode(command.entryBase().getBillCode());
        fallback.setBusinessBillCreatorId(command.entryBase().getPreparedBy());
        return fallback;
    }

    /**
     * 入库的源头单据身份：优先来源上下文携带的覆盖身份（生产入库=关联销售订单），
     * 缺省复用来源订单身份（采购入库=采购订单）。
     *
     * @param command 入库命令
     * @return 源头单据身份
     */
    private OriginSourceBillInfoDto originSourceBill(EntryInboundCommand command) {
        return originSourceBill(command.sourceContext());
    }

    /**
     * 来源上下文携带的源头单据身份；无覆盖身份时复用来源订单身份。
     *
     * @param sourceContext 来源订单上下文；可为 null
     * @return 源头单据身份
     */
    private OriginSourceBillInfoDto originSourceBill(EntrySourceContext sourceContext) {
        if (sourceContext != null && sourceContext.originSourceBill() != null) {
            return sourceContext.originSourceBill();
        }
        return originSourceBill(sourceContext == null ? null : sourceContext.sourceBill());
    }

    /**
     * 按来源业务单据身份复用为源头单据。
     *
     * @param sourceBill 来源业务单据（采购订单身份）；无来源订单时返回 null
     * @return 源头单据身份
     */
    private OriginSourceBillInfoDto originSourceBill(BusinessBillInfoDto sourceBill) {
        if (sourceBill == null) {
            return null;
        }
        OriginSourceBillInfoDto origin = new OriginSourceBillInfoDto();
        origin.setOriginSourceBillType(sourceBill.getBusinessBillType());
        origin.setOriginSourceBillId(sourceBill.getBusinessBillId());
        origin.setOriginSourceBillCode(sourceBill.getBusinessBillCode());
        origin.setOriginSourceBillCreatorId(sourceBill.getBusinessBillCreatorId());
        return origin;
    }

    private ProtectedBillInfoDto protectedBill(WmsEntryBase base, Integer entryBillType) {
        ProtectedBillInfoDto bill = new ProtectedBillInfoDto();
        bill.setProtectedBillType(entryBillType);
        bill.setProtectedBillId(base.getEntryId());
        bill.setProtectedBillCode(base.getBillCode());
        bill.setProtectedBillCreatorId(base.getPreparedBy());
        return bill;
    }

    private SourceBillProductInfoDto line(WmsEntryProduct product) {
        SourceBillProductInfoDto line = new SourceBillProductInfoDto();
        line.setSourceBillPdId(product.getId());
        line.setLineKey(String.valueOf(product.getId()));
        return line;
    }

    private InboundBillProductInfoDto inboundLine(WmsEntryProduct product) {
        InboundBillProductInfoDto line = new InboundBillProductInfoDto();
        line.setInboundBillPdId(product.getId());
        line.setLineKey(String.valueOf(product.getId()));
        return line;
    }

    /**
     * 用实际入库行作为请求稳定键；未提供来源上下文的历史场景保持原行身份。
     */
    private SourceBillProductInfoDto sourceLine(EntrySourceContext sourceContext, WmsEntryProduct product) {
        // 其他入库只覆盖源头（如盘点单），没有来源订单产品行，保留原入库行匹配身份。
        if (sourceContext == null || sourceContext.sourceBill() == null && sourceContext.originSourceBill() != null
                && sourceContext.sourceLineByExecutionLine().isEmpty()) {
            return null;
        }
        Long sourceLineId = sourceContext.sourceLineByExecutionLine().get(product.getId());
        if (sourceLineId == null || sourceLineId <= 0) {
            throw invalid("入库产品缺少唯一来源订单产品行");
        }
        SourceBillProductInfoDto line = new SourceBillProductInfoDto();
        line.setSourceBillPdId(sourceLineId);
        line.setLineKey(String.valueOf(product.getId()));
        return line;
    }

    private <T> WarehouseOperationReqDto<T> operation(String operationId, Long orgId, java.util.Date effectiveAt, T data) {
        WarehouseOperationReqDto<T> request = new WarehouseOperationReqDto<>();
        request.setOperationId(operationId);
        request.setOrgId(orgId);
        request.setEffectiveAt(requireLocalDateTime(effectiveAt));
        request.setData(data);
        return request;
    }

    private <T> T requireSuccess(BaseResult<T> result) {
        if (result == null) {
            throw invalid("WMS返回结果为空");
        }
        if (!result.isSuccess()) {
            throw new ServiceException(new ErrorCodeModel(result.getCode(), result.getMsg()));
        }
        if (result.getData() == null) {
            throw invalid("WMS返回数据为空");
        }
        return result.getData();
    }

    private void validateLineKeys(String operationId, String responseOperationId,
                                  Collection<String> responseLineKeys, List<WmsEntryProduct> products) {
        validateOperationId(operationId, responseOperationId);
        Set<String> expected = products.stream().map(product -> String.valueOf(product.getId())).collect(Collectors.toSet());
        Set<String> actual = responseLineKeys == null ? Set.of() : Set.copyOf(responseLineKeys);
        if (!actual.containsAll(expected)) {
            throw invalid("WMS入库返回明细不完整");
        }
    }

    private Map<Long, String> systemBatchNos(List<WmsEntryProduct> products,
                                             List<? extends InboundReceiptConfirmItemRespDto> items,
                                             boolean allowMultiple) {
        Map<String, Set<String>> batchNoMap = new HashMap<>();
        for (InboundReceiptConfirmItemRespDto item : items) {
            if (item.getSystemBatchNo() != null && !item.getSystemBatchNo().isBlank()) {
                batchNoMap.computeIfAbsent(item.getLineKey(), ignored -> new java.util.HashSet<>()).add(item.getSystemBatchNo());
            }
        }
        List<WmsEntryProduct> updates = new ArrayList<>();
        for (WmsEntryProduct product : products) {
            Set<String> batchNos = foldedBatchNos(batchNoMap, product);
            if (batchNos != null && batchNos.size() == 1) {
                WmsEntryProduct update = new WmsEntryProduct();
                update.setId(product.getId());
                update.setSystemBatchNo(batchNos.iterator().next());
                updates.add(update);
            } else if (batchNos != null && batchNos.size() > 1 && !allowMultiple) {
                throw invalid("同一入库产品行返回多个系统批次号");
            }
        }
        return updates.stream().collect(Collectors.toMap(WmsEntryProduct::getId, WmsEntryProduct::getSystemBatchNo));
    }

    private Map<Long, String> directSystemBatchNos(List<WmsEntryProduct> products,
                                           List<InboundAndSupplementReservationItemRespDto> items) {
        Map<String, Set<String>> batchNoMap = new HashMap<>();
        for (InboundAndSupplementReservationItemRespDto item : items) {
            if (item.getSystemBatchNo() != null && !item.getSystemBatchNo().isBlank()) {
                batchNoMap.computeIfAbsent(item.getLineKey(), ignored -> new java.util.HashSet<>()).add(item.getSystemBatchNo());
            }
        }
        List<WmsEntryProduct> updates = new ArrayList<>();
        for (WmsEntryProduct product : products) {
            Set<String> batchNos = foldedBatchNos(batchNoMap, product);
            if (batchNos != null && batchNos.size() == 1) {
                WmsEntryProduct update = new WmsEntryProduct();
                update.setId(product.getId());
                update.setSystemBatchNo(batchNos.iterator().next());
                updates.add(update);
            } else if (batchNos != null && batchNos.size() > 1) {
                throw invalid("同一入库产品行返回多个系统批次号");
            }
        }
        return updates.stream().collect(Collectors.toMap(WmsEntryProduct::getId, WmsEntryProduct::getSystemBatchNo));
    }

    /**
     * 完成回执按行键回填系统批次：超量行行键带 ":OVER" 后缀，折叠回实际行后合并去重。
     * 同 SKU 同单 WMS 只生成一个系统批次，折叠后仍应唯一。
     */
    private Set<String> foldedBatchNos(Map<String, Set<String>> batchNoMap, WmsEntryProduct product) {
        String lineKey = String.valueOf(product.getId());
        Set<String> batchNos = batchNoMap.get(lineKey);
        Set<String> overLineBatchNos = batchNoMap.get(lineKey + OVER_LINE_KEY_SUFFIX);
        if (overLineBatchNos == null) {
            return batchNos;
        }
        Set<String> folded = new java.util.HashSet<>(Objects.requireNonNullElse(batchNos, Set.of()));
        folded.addAll(overLineBatchNos);
        return folded;
    }

    private void validateOperationId(String expected, String actual) {
        if (!Objects.equals(expected, actual)) {
            throw invalid("WMS返回操作号不一致");
        }
    }

    private List<Long> skuIds(Collection<WmsEntryProduct> products) {
        return products.stream().map(WmsEntryProduct::getSkuPdId).collect(Collectors.toList());
    }

    private String detailKey(WmsEntryPositionSel position) {
        return "ENTRY-POS-" + requiredId(position.getPositionSelId(), "仓位明细ID不能为空");
    }

    private String externalBatchKey(WmsEntryPositionSel position) {
        return "ENTRY-BATCH-" + requiredId(position.getPositionSelId(), "仓位明细ID不能为空");
    }

    private int expiryDataStatus(Integer expiryEnabled, WmsEntryPositionSel position) {
        if (!Objects.equals(expiryEnabled, 1)) {
            return EXPIRY_NOT_APPLICABLE;
        }
        return position.getProductionDate() != null && position.getExpiryDate() != null ? EXPIRY_KNOWN : EXPIRY_UNKNOWN;
    }

    private BigDecimal receivedQuantity(WmsEntryProduct product) {
        return requiredPositive(product.getWarehouseEntryCount(), "入库数量必须大于0");
    }

    private BigDecimal requiredPositive(BigDecimal value, String message) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
            throw invalid(message);
        }
        return value;
    }

    private Long uniqueLineId(List<Long> lineIds) {
        if (lineIds.size() != 1) {
            throw invalid("关联订单产品行不存在或不唯一");
        }
        return lineIds.get(0);
    }

    private String operationId(String prefix) {
        return prefix + IdWorker.getId();
    }

    private String operationId(String existing, String prefix) {
        return existing == null || existing.isBlank() ? operationId(prefix) : existing;
    }

    private Long requiredId(Long value, String message) {
        if (value == null || value <= 0) {
            throw invalid(message);
        }
        return value;
    }

    private String requiredText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw invalid(message);
        }
        return value;
    }

    private LocalDateTime toLocalDateTime(WmsEntryBase base) {
        return requireLocalDateTime(base.getEntryDate());
    }

    private LocalDateTime requireLocalDateTime(java.util.Date value) {
        if (value == null) {
            throw invalid("入库单业务日期不能为空");
        }
        return LocalDateTime.ofInstant(value.toInstant(), ZoneId.systemDefault());
    }

    /**
     * 把日期粒度的单据业务日期固化为确认当时的库存生效时间。
     *
     * <p>单据业务日期（entryDate/billDate）由前端按日期粒度提交，落库后为当天零点。
     * 库存生效时间与流水时间按"实际发生时间"口径一律取确认当时时刻，不再沿用单据
     * 业务日期：未来业务日期会使流水 {@code effective_at} 被
     * {@code effective_at <= 当前时间} 的查询上界隐藏，出现"余额已生效、流水不可见"
     * （TX-103，RK-260917-004 实证）；历史业务日期会使流水、FIFO（fifo_received_at）、
     * 成本层与对账期间归属一同回到过去，偏离库存动作的实际发生时间。</p>
     *
     * <p>已带时分秒且不晚于当前时刻的业务日期视为既往已固化的生效时间，原样返回。</p>
     *
     * <p>调用方需在单据审核/登记事务内调用，并把返回值回写单据业务日期字段，
     * 保证同一单据重复组装报文时读取同一落库值、请求摘要保持稳定。</p>
     *
     * @param businessDate 单据业务日期
     * @return 确认当时的生效时间；入参已带时分秒且不晚于当前时刻时返回原对象
     */
    public static Date ensureTimeOfDay(Date businessDate) {
        LocalDateTime dateTime = LocalDateTime.ofInstant(businessDate.toInstant(), ZoneId.systemDefault());
        LocalDateTime now = LocalDateTime.now();
        // 已固化（带时分秒）且不晚于当前时刻的生效时间原样返回，重复组装报文摘要稳定
        if (!dateTime.toLocalTime().equals(LocalTime.MIDNIGHT) && !dateTime.isAfter(now)) {
            return businessDate;
        }
        // 日期粒度业务日期（无论历史还是未来）与晚于当前时刻的残留值，一律按确认当时时间固化
        return Date.from(now.atZone(ZoneId.systemDefault()).toInstant());
    }

    private void requireEntry(WmsEntryBase base) {
        if (base == null || base.getEntryId() == null) {
            throw invalid("入库单不能为空");
        }
    }

    private ServiceException invalid(String message) {
        return new ServiceException(new ErrorCodeModel(500, message));
    }

    private boolean supportsTransitOffset(EntryInboundCommand command) {
        if (Objects.equals(command.entryBase().getEntryType(), WmsEntryTypeEnum.GIFT.getEntryType())
                || Objects.equals(command.entryBase().getEntryType(), WmsEntryTypeEnum.INFERIOR.getEntryType())) {
            return false;
        }
        return Set.of(BizSourceBillTypeEnum.ENTRY_SHEET.getValue(),
                BizSourceBillTypeEnum.PRODUCTION_ENTRY_SHEET.getValue(),
                BizSourceBillTypeEnum.OUTSOURCING_ENTRY_SHEET.getValue(), 21)
                .contains(command.entryBillType());
    }

    /**
     * 冻结的确认入库远程操作：动作类型（3 或 36）与完整请求报文。
     *
     * @param action 确认入库动作类型
     * @param request 冻结的完整请求报文
     */
    public record EntryConfirmOperation(WmsActionTypeEnum action, WarehouseOperationReqDto<?> request) {
    }

    /**
     * ERP 入库请求命令。
     *
     * @param entryBase 入库单基础信息
     * @param products 实际入库产品行
     * @param entryBillType 入库单业务类型
     * @param reservationContext 补占上下文
     * @param sourceContext 来源订单与行映射
     * @param receiptCategory 指定实收类别；null 时按单据类型推导
     * @param transitRemainingByExecutionLine 各执行行可冲销的来源在途余量
     *        （来源行计划量 − 已确认入库 − 执行中入库，不含本单）；null 表示未提供，不拆分超量行
     */
    public record EntryInboundCommand(WmsEntryBase entryBase, List<WmsEntryProduct> products,
                                      Integer entryBillType, EntryReservationContext reservationContext,
                                      EntrySourceContext sourceContext, Integer receiptCategory,
                                      Map<Long, BigDecimal> transitRemainingByExecutionLine) {
        public EntryInboundCommand(WmsEntryBase entryBase, List<WmsEntryProduct> products, Integer entryBillType) {
            this(entryBase, products, entryBillType, null, null, null, null);
        }

        public EntryInboundCommand(WmsEntryBase entryBase, List<WmsEntryProduct> products, Integer entryBillType,
                                   EntryReservationContext reservationContext) {
            this(entryBase, products, entryBillType, reservationContext, null, null, null);
        }

        public EntryInboundCommand(WmsEntryBase entryBase, List<WmsEntryProduct> products, Integer entryBillType,
                                   EntryReservationContext reservationContext, EntrySourceContext sourceContext) {
            this(entryBase, products, entryBillType, reservationContext, sourceContext, null, null);
        }

        public EntryInboundCommand(WmsEntryBase entryBase, List<WmsEntryProduct> products, Integer entryBillType,
                                   Integer receiptCategory) {
            this(entryBase, products, entryBillType, null, null, receiptCategory, null);
        }

        public EntryInboundCommand withProducts(List<WmsEntryProduct> products) {
            return new EntryInboundCommand(entryBase, products, entryBillType, reservationContext, sourceContext,
                    receiptCategory, transitRemainingByExecutionLine);
        }

        public EntryInboundCommand withContext(EntryReservationContext context) {
            return new EntryInboundCommand(entryBase, products, entryBillType, context, sourceContext,
                    receiptCategory, transitRemainingByExecutionLine);
        }

        public EntryInboundCommand withTransitRemaining(Map<Long, BigDecimal> transitRemaining) {
            return new EntryInboundCommand(entryBase, products, entryBillType, reservationContext, sourceContext,
                    receiptCategory, transitRemaining);
        }
    }

    public record EntryReservationContext(Integer relatedOrderType, Long relatedOrderId, String relatedOrderCode,
                                           Long relatedOrderCreatorId, Long supplyPlanId, Integer supplyPlanSourceType,
                                           Integer stockUp) {
    }

    /**
     * 来源订单与实际入库产品行映射，只在调用 WMS 的本次命令中存在，不落 ERP 入库表。
     *
     * @param sourceBill                来源订单身份
     * @param sourceLineByExecutionLine 以实际入库产品行索引的来源订单产品行
     * @param originSourceBill          源头单据身份；为空时沿用来源订单身份（采购=采购订单）
     */
    public record EntrySourceContext(BusinessBillInfoDto sourceBill, Map<Long, Long> sourceLineByExecutionLine,
                                     OriginSourceBillInfoDto originSourceBill) {

        /**
         * 兼容无源头覆盖身份的来源订单上下文。
         *
         * @param sourceBill                来源订单身份
         * @param sourceLineByExecutionLine 以实际入库产品行索引的来源订单产品行
         */
        public EntrySourceContext(BusinessBillInfoDto sourceBill, Map<Long, Long> sourceLineByExecutionLine) {
            this(sourceBill, sourceLineByExecutionLine, null);
        }
    }

    /**
     * ERP 入库门禁命令。
     *
     * @param entryBase 入库单基础信息
     * @param products 实际入库产品行
     * @param entryBillType 入库单业务类型
     * @param frozenGuardItems 确认冻结实收行组装的保护行（超量拆分行身份来自冻结报文）；
     *                           null 时按单据行组装
     * @author 杨海生
     * @since 2026-10-08
     */
    public record EntryGuardCommand(WmsEntryBase entryBase, List<WmsEntryProduct> products, Integer entryBillType,
                                    List<OperationGuardPrepareItemDto> frozenGuardItems) {
        public EntryGuardCommand(WmsEntryBase entryBase, List<WmsEntryProduct> products, Integer entryBillType) {
            this(entryBase, products, entryBillType, null);
        }

        /**
         * 附加确认冻结实收行组装的保护行，返回新命令。
         *
         * @param frozenItems 冻结实收行保护项；null 表示回退单据行组装
         * @return 携带冻结保护行的门禁命令
         */
        public EntryGuardCommand withFrozenGuardItems(List<OperationGuardPrepareItemDto> frozenItems) {
            return new EntryGuardCommand(entryBase, products, entryBillType, frozenItems);
        }
    }

    /**
     * ERP 入库冲销命令。
     *
     * @param entryBase 入库单基础信息
     * @param products 实际入库产品行
     * @param entryBillType 入库单业务类型
     * @param sourceContext 来源订单与行映射
     * @param frozenReverseItems 确认冻结实收行组装的冲销行（超量拆分行身份来自冻结报文）；
     *                           null 时按单据行组装
     */
    public record EntryReverseCommand(WmsEntryBase entryBase, List<WmsEntryProduct> products, Integer entryBillType,
                                      EntrySourceContext sourceContext,
                                      List<InboundReceiptReverseItemDto> frozenReverseItems) {
        public EntryReverseCommand(WmsEntryBase entryBase, List<WmsEntryProduct> products, Integer entryBillType) {
            this(entryBase, products, entryBillType, null, null);
        }

        public EntryReverseCommand(WmsEntryBase entryBase, List<WmsEntryProduct> products, Integer entryBillType,
                                   EntrySourceContext sourceContext) {
            this(entryBase, products, entryBillType, sourceContext, null);
        }

        public EntryReverseCommand withFrozenReverseItems(List<InboundReceiptReverseItemDto> frozenItems) {
            return new EntryReverseCommand(entryBase, products, entryBillType, sourceContext, frozenItems);
        }
    }
}
