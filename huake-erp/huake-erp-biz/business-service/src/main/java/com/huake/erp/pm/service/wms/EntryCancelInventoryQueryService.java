package com.huake.erp.pm.service.wms;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.OrderCancelErrorCode;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.wms.api.dto.InboundBillInfoDto;
import com.huake.erp.wms.api.dto.InboundReceiptTraceBatchQueryReqDto;
import com.huake.erp.wms.api.dto.InboundReceiptTraceRespDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 入库作废前整单实收批次的 WMS 库存引用校验，包含超量合成行。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Service
@Slf4j
public class EntryCancelInventoryQueryService {

    private static final Set<String> REFERENCE_REASONS = Set.of(
            "ALLOCATED_BY_OTHER_BILL", "PICKED_BY_OTHER_BILL", "OUTBOUND_BY_OTHER_BILL");
    private static final Set<String> BATCH_ERROR_REASONS = Set.of(
            "SYSTEM_BATCH_MISSING", "SYSTEM_BATCH_CONFLICT");

    @Resource
    private WmsInvRemoteQueryService remoteQueryService;

    /**
     * 检查整张入库单的全部实收，ERP 原始产品行仅用于校验实收是否缺失。
     *
     * @param context 入库身份、产品行及允许排除的作废根销售单
     * @throws ServiceException 实收缺失、批次身份异常或被其他单据有效引用
     */
    public void check(EntryInventoryCheckContext context) {
        check(context, false);
    }

    /**
     * 检查整张入库单实收；销售作废的退料入库可限定到目标实收归属。
     *
     * @param context                 入库身份、产品行及允许排除的作废根销售单
     * @param receiptScopedReferences 是否只检查目标实收归属的分配引用
     * @throws ServiceException 实收缺失、批次身份异常或被其他单据有效引用
     */
    public void check(EntryInventoryCheckContext context, boolean receiptScopedReferences) {
        // 1. 原始正数量产品行用于核对实收完整性，不限制实际查询范围。
        List<Long> positiveProductIds = context.products().stream()
                .filter(product -> product.quantity() != null && product.quantity().signum() > 0)
                .map(EntryProductCheckItem::productId).filter(Objects::nonNull).distinct().toList();
        if (positiveProductIds.isEmpty()) {
            return;
        }
        InboundReceiptTraceBatchQueryReqDto request = new InboundReceiptTraceBatchQueryReqDto();
        request.setOrgId(context.orgId());
        request.setInboundBill(inboundBill(context));
        // 超量拆分会生成不在 ERP 产品表中的合成行 ID，必须按整单查全部实收，不能按原始行 ID 过滤。
        // 不限定入库类别、仓库类型或专项归属，公共、赠品及次品批次一并检查。
        request.setExcludedReservationBill(excludedReservationBill(context.cancelCommand()));
        request.setReceiptScopedReferences(receiptScopedReferences);
        log.debug("检查整单入库批次引用，entryBillType={}，entryId={}", context.entryBillType(), context.entryId());
        List<InboundReceiptTraceRespDto> traces = remoteQueryService.inboundReceiptTraceBatchQuery(request);
        if (CollUtil.isEmpty(traces)) {
            throw new ServiceException(WmsErrorCode.ENTRY_RECEIPT_NOT_FOUND);
        }
        // 2. 逐实收检查所有批次，超量合成行和原始产品行使用相同引用阻断规则。
        Set<Long> returnedProductIds = new HashSet<>();
        for (InboundReceiptTraceRespDto trace : traces) {
            returnedProductIds.add(trace.getInboundBillLineId());
            List<String> reasons = Objects.requireNonNullElse(trace.getBlockingReasons(), List.of());
            if (reasons.stream().anyMatch(BATCH_ERROR_REASONS::contains)
                    || trace.getSystemBatchNo() == null || trace.getSystemBatchNo().isBlank()) {
                throw new ServiceException(WmsErrorCode.ENTRY_RECEIPT_BATCH_INVALID);
            }
            if (reasons.stream().anyMatch(REFERENCE_REASONS::contains)) {
                throw new ServiceException(OrderCancelErrorCode.INV_REFERENCED);
            }
        }
        if (!returnedProductIds.containsAll(positiveProductIds)) {
            throw new ServiceException(WmsErrorCode.ENTRY_RECEIPT_NOT_FOUND);
        }
        log.debug("整单入库批次引用校验通过，entryId={}，receiptCount={}", context.entryId(), traces.size());
    }

    private InboundBillInfoDto inboundBill(EntryInventoryCheckContext context) {
        InboundBillInfoDto bill = new InboundBillInfoDto();
        bill.setInboundBillType(context.entryBillType());
        bill.setInboundBillId(context.entryId());
        bill.setInboundBillCode(context.entryCode());
        bill.setInboundBillCreatorId(context.entryCreatorId());
        return bill;
    }

    private ReservationBillInfoDto excludedReservationBill(EntryCancelCheckCommand command) {
        if (command == null || command.cancelSourceBillId() == null
                || (!BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue().equals(command.cancelSourceBillType())
                && !BizSourceBillTypeEnum.EXPORT_ORDER.getValue().equals(command.cancelSourceBillType()))) {
            return null;
        }
        ReservationBillInfoDto bill = new ReservationBillInfoDto();
        bill.setReservationBillType(command.cancelSourceBillType());
        bill.setReservationBillId(command.cancelSourceBillId());
        return bill;
    }

    /**
     * 一张入库单的引用校验上下文。
     *
     * @param orgId          入库组织 ID
     * @param entryBillType  入库单据类型
     * @param entryId        入库单 ID
     * @param entryCode      入库单编号
     * @param entryCreatorId 入库单制单人 ID
     * @param products       原始产品行，用于检查实收完整性
     * @param cancelCommand  作废根单据及引用排除范围
     * @author kimi0614
     * @since 2026-08-14
     */
    public record EntryInventoryCheckContext(Long orgId,
                                             Integer entryBillType,
                                             Long entryId,
                                             String entryCode,
                                             Long entryCreatorId,
                                             List<EntryProductCheckItem> products,
                                             EntryCancelCheckCommand cancelCommand) {
    }

    /**
     * 需要存在入库实收的原始产品行。
     *
     * @param productId ERP 原始入库产品行 ID
     * @param quantity  该产品行的入库数量
     * @author kimi0614
     * @since 2026-08-14
     */
    public record EntryProductCheckItem(Long productId, BigDecimal quantity) {
    }
}
