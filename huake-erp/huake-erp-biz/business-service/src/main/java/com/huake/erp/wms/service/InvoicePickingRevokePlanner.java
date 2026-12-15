package com.huake.erp.wms.service;

import com.alibaba.fastjson2.JSON;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillInfoDto;
import com.huake.erp.wms.api.dto.ExecutionBillProductInfoDto;
import com.huake.erp.wms.api.dto.OutboundExecutionInventoryRespDto;
import com.huake.erp.wms.api.dto.PickCancelItemDto;
import com.huake.erp.wms.api.dto.PickCancelReqDto;
import com.huake.erp.wms.api.dto.PickingOriginRespDto;
import com.huake.erp.wms.api.dto.ReservationBillInfoDto;
import com.huake.erp.wms.api.dto.ReservationBillProductInfoDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 根据不可变原拣货来源冻结逐笔撤拣计划，不展开出库或成本事实。
 *
 * @author kimi0614
 * @since 2026-10-18
 */
@Slf4j
@Service
public class InvoicePickingRevokePlanner {

    /**
     * 从出运计划的分配及拣货记录中，只保留当前拣配包装单可用的原拣货记录和数量，供出库及撤拣使用，不能借用其他拣配单的数量。
     *
     * @param facts     按出运计划查询的分配记录，每条分配一行
     * @param packingId 当前拣配包装单ID
     * @return 当前拣配包装单的原拣货记录及其未撤销、已出库等数量
     */
    public List<OutboundExecutionInventoryRespDto> scopeToPacking(
            List<OutboundExecutionInventoryRespDto> facts, Long packingId) {
        log.debug("收敛JP原拣货事实，packingId={}，factCount={}", packingId, facts.size());
        // 1. 先核对每条分配的完整原拣货记录与未拣、已拣、已出库数量，再筛选当前拣配单的记录。
        List<OutboundExecutionInventoryRespDto> scoped = new ArrayList<>();
        for (OutboundExecutionInventoryRespDto fact : facts) {
            BigDecimal pending = quantity(fact.getPickedPendingQty());
            BigDecimal outbound = quantity(fact.getOutboundQty());
            if (pending.add(outbound).signum() == 0) {
                continue;
            }
            List<PickingOriginRespDto> all = requireOrigins(fact, true);
            BigDecimal total = all.stream().map(PickingOriginRespDto::getRemainingQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal allPending = all.stream().map(PickingOriginRespDto::getPendingQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (total.compareTo(pending.add(outbound)) != 0 || allPending.compareTo(pending) != 0) {
                throw invalid(fact);
            }
            List<PickingOriginRespDto> origins = all.stream().filter(origin -> Objects.equals(
                    origin.getExecutionBill().getExecutionBillType(), BizSourceBillTypeEnum.PACKING_SHEET.getValue())
                    && Objects.equals(origin.getExecutionBill().getExecutionBillId(), packingId)).toList();
            if (origins.isEmpty()) {
                continue;
            }
            BigDecimal remaining = origins.stream().map(PickingOriginRespDto::getRemainingQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal scopedPending = origins.stream().map(PickingOriginRespDto::getPendingQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            // 2. 只调整内存视图的阶段量；原记录、执行行及原操作号保持WMS实际值。
            OutboundExecutionInventoryRespDto copy = new OutboundExecutionInventoryRespDto();
            BeanUtils.copyProperties(fact, copy);
            copy.setPickingOrigins(origins);
            copy.setUnpickedQty(BigDecimal.ZERO);
            copy.setPickedPendingQty(scopedPending);
            copy.setOutboundQty(remaining.subtract(scopedPending));
            copy.setPickedQty(remaining);
            scoped.add(copy);
        }
        log.debug("JP原拣货事实收敛完成，packingId={}，allocationCount={}", packingId, scoped.size());
        return scoped;
    }

    /**
     * 每个分配仅计算一次待撤量，按真实原记录拆分后按逆向表头汇总。
     *
     * @param facts 已收敛到本次出运范围的事实
     * @param closeMode 关闭只撤未出库拣货
     * @param reservationFactory 沿用原业务源头身份解析
     * @return 冻结撤拣请求
     */
    public List<PickCancelReqDto> build(List<OutboundExecutionInventoryRespDto> facts, boolean closeMode,
                                       Function<BusinessBillInfoDto, ReservationBillInfoDto> reservationFactory) {
        log.debug("开始构建逐笔撤拣计划，factCount={}，closeMode={}", facts.size(), closeMode);
        // 1. 从未经归并的事实核验每条分配的阶段量及完整原记录集合。
        Map<Long, List<OutboundExecutionInventoryRespDto>> byAllocation = facts.stream()
                .filter(f -> quantity(f.getPickedPendingQty()).add(quantity(f.getOutboundQty())).signum() > 0)
                .collect(Collectors.groupingBy(f -> allocationId(f),
                        LinkedHashMap::new, Collectors.toList()));
        Map<String, PickCancelReqDto> requests = new LinkedHashMap<>();
        for (List<OutboundExecutionInventoryRespDto> group : byAllocation.values()) {
            OutboundExecutionInventoryRespDto fact = group.get(0);
            BigDecimal pending = group.stream().map(f -> quantity(f.getPickedPendingQty()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (closeMode && pending.signum() == 0) {
                // 全部已出库的分配不再撤拣；部分出库的分配仍需核对全部原记录及其总数量。
                continue;
            }
            List<PickingOriginRespDto> origins = requireOrigins(fact, closeMode);
            if (group.stream().anyMatch(other -> !sameAllocationSource(fact, other))) {
                throw invalid(fact);
            }
            BigDecimal outbound = group.stream().map(f -> quantity(f.getOutboundQty()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal total = origins.stream().map(PickingOriginRespDto::getRemainingQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (total.compareTo(pending.add(outbound)) != 0) {
                throw invalid(fact);
            }
            if (closeMode && origins.stream().map(PickingOriginRespDto::getPendingQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(pending) != 0) {
                // 部分已出库来源不明时禁止按记录顺序猜测哪笔仍在库。
                throw invalid(fact);
            }
            // 完整撤回先冲销全部原出库，再逐笔撤拣；当前出库对原拣货的聚合引用不能用于推算逐笔待发量。
            // 这里只使用已核对的原拣货剩余数量；WMS冲销出库后，还会逐条检查实际允许撤拣的数量。
            // 2. 按每笔真实记录保留引用，出库和成本事实不跟随拣货笔数展开。
            for (PickingOriginRespDto origin : origins) {
                BigDecimal cancel = closeMode ? origin.getPendingQuantity() : origin.getRemainingQuantity();
                if (cancel.signum() > 0) {
                    append(requests, fact, origin, cancel, reservationFactory);
                }
            }
        }
        log.info("逐笔撤拣计划完成，allocationCount={}，headerCount={}，closeMode={}",
                byAllocation.size(), requests.size(), closeMode);
        return new ArrayList<>(requests.values());
    }

    /**
     * 取消指定普通库存分配时，先扣未拣货数量，仅对不足部分撤销原拣货；保留其他拣货及已出库数量。
     *
     * @param facts 本销售原分配及出库明细；每条分配的未拣、已拣数量只计一次
     * @param allocationCancellations 原分配明细ID到本次取消数量，不是该分配的原总数量
     * @param reservationFactory 按原单据关系查询销售订单及产品行的方法
     * @return 按拣配等执行单据合并的撤拣请求；仅取消未拣分配即可满足减量时为空
     * @throws ServiceException 来源缺失、重复、涉及直发或本次撤销量超过允许撤销的未出库数量时拒绝整个方案
     */
    public List<PickCancelReqDto> buildDelta(List<OutboundExecutionInventoryRespDto> facts,
                                            Map<Long, BigDecimal> allocationCancellations,
                                            Function<BusinessBillInfoDto, ReservationBillInfoDto> reservationFactory) {
        log.debug("开始计算取消分配时需要撤销的拣货数量，allocationCount={}", allocationCancellations.size());
        // 1. 按分配ID分组；出库明细不再重复提供未拣、已拣数量，同一分配下的拣货记录只计算一次。
        Map<Long, List<OutboundExecutionInventoryRespDto>> grouped = facts.stream()
                .filter(fact -> allocationCancellations.containsKey(fact.getAllocationDetailId()))
                .collect(Collectors.groupingBy(this::allocationId));
        if (!grouped.keySet().equals(allocationCancellations.keySet())) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, "差量撤拣", "指定分配来源缺失");
        }
        Map<String, PickCancelReqDto> requests = new LinkedHashMap<>();
        for (Long allocationId : grouped.keySet().stream().sorted().toList()) {
            List<OutboundExecutionInventoryRespDto> group = grouped.get(allocationId);
            OutboundExecutionInventoryRespDto fact = group.get(0);
            BigDecimal cancellation = allocationCancellations.get(allocationId);
            if (cancellation == null || cancellation.signum() <= 0 || Objects.equals(fact.getWarehouseType(), 4)
                    || fact.getWarehouseType() == null || !Set.of(1, 2, 3).contains(fact.getWarehouseType())
                    || group.stream().anyMatch(other -> !sameAllocationSource(fact, other))) {
                throw invalid(fact);
            }
            validateDisjointStages(group);
            BigDecimal unpicked = group.stream().map(row -> quantity(row.getUnpickedQty()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal pending = group.stream().map(row -> quantity(row.getPickedPendingQty()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (cancellation.compareTo(unpicked.add(pending)) > 0) {
                throw invalid(fact);
            }
            BigDecimal pickCancellation = cancellation.subtract(unpicked).max(BigDecimal.ZERO);
            if (pickCancellation.signum() == 0) {
                continue;
            }
            // 2. 撤拣只使用原拣货记录中尚未出库的数量，不能撤已出库部分。
            List<PickingOriginRespDto> origins = requireOrigins(fact, true);
            BigDecimal outbound = group.stream().map(row -> quantity(row.getOutboundQty()))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (origins.stream().map(PickingOriginRespDto::getPendingQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(pending) != 0
                    || origins.stream().map(PickingOriginRespDto::getRemainingQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(pending.add(outbound)) != 0) {
                throw invalid(fact);
            }
            for (PickingOriginRespDto origin : origins.stream()
                    .sorted(Comparator.comparing(PickingOriginRespDto::getOriginalPickingRecordId)).toList()) {
                BigDecimal cancel = pickCancellation.min(origin.getPendingQuantity());
                if (cancel.signum() > 0) {
                    append(requests, fact, origin, cancel, reservationFactory);
                    pickCancellation = pickCancellation.subtract(cancel);
                }
            }
            if (pickCancellation.signum() != 0) {
                throw invalid(fact);
            }
        }
        log.info("取消分配所需的撤拣明细已计算完成，allocationCount={}，headerCount={}", grouped.size(), requests.size());
        return new ArrayList<>(requests.values());
    }

    /**
     * 每条分配只计算一份剩余未拣、已拣数量；出库明细按原操作号和执行行区分，重复返回不能增加可撤数量。
     */
    private void validateDisjointStages(List<OutboundExecutionInventoryRespDto> group) {
        int residualCount = 0;
        Set<String> outboundIdentities = new HashSet<>();
        for (OutboundExecutionInventoryRespDto row : group) {
            if (quantity(row.getUnpickedQty()).add(quantity(row.getPickedPendingQty())).signum() > 0) {
                residualCount++;
                if (quantity(row.getOutboundQty()).signum() > 0) {
                    throw invalid(row);
                }
            }
            if (quantity(row.getOutboundQty()).signum() > 0
                    && (row.getOutboundOperationId() == null || row.getOutboundOperationId().isBlank()
                    || row.getExecutionBill() == null || !JHLongUtil.isNotNullOrZero(row.getExecutionLineId())
                    || !outboundIdentities.add(row.getOutboundOperationId() + ":"
                    + row.getExecutionBill().getExecutionBillType() + ":" + row.getExecutionBill().getExecutionBillId()
                    + ":" + row.getExecutionLineId()))) {
                throw invalid(row);
            }
        }
        if (residualCount > 1) {
            throw invalid(group.get(0));
        }
    }

    /**
     * 缺失精确分配身份时返回可诊断业务错误，不生成猜测计划。
     */
    private Long allocationId(OutboundExecutionInventoryRespDto fact) {
        if (!JHLongUtil.isNotNullOrZero(fact.getAllocationDetailId())) {
            throw invalid(fact);
        }
        return fact.getAllocationDetailId();
    }

    /**
     * 校验来源集合的唯一性、归属和数量，不接受旧版查询缺失的来源。
     */
    private List<PickingOriginRespDto> requireOrigins(OutboundExecutionInventoryRespDto fact, boolean closeMode) {
        List<PickingOriginRespDto> origins = fact.getPickingOrigins();
        if (origins == null || origins.isEmpty()
                || origins.stream().map(PickingOriginRespDto::getOriginalPickingRecordId).distinct().count() != origins.size()
                || origins.stream().anyMatch(o -> !JHLongUtil.isNotNullOrZero(o.getOriginalPickingRecordId())
                || !Objects.equals(o.getAllocationDetailId(), fact.getAllocationDetailId())
                || o.getOperationId() == null || o.getOperationId().isBlank()
                || o.getExecutionBill() == null || o.getExecutionBill().getExecutionBillType() == null
                || !JHLongUtil.isNotNullOrZero(o.getExecutionBill().getExecutionBillId())
                || !JHLongUtil.isNotNullOrZero(o.getExecutionLineId())
                || o.getRemainingQuantity() == null || o.getRemainingQuantity().signum() < 0
                || (closeMode && (o.getPendingQuantity() == null || o.getPendingQuantity().signum() < 0
                || o.getPendingQuantity().compareTo(o.getRemainingQuantity()) > 0)))) {
            throw invalid(fact);
        }
        return origins;
    }

    /**
     * 同一分配拆出的出库事实必须具有相同源头、分配锚点及原记录集合。
     */
    private boolean sameAllocationSource(OutboundExecutionInventoryRespDto first, OutboundExecutionInventoryRespDto other) {
        return Objects.equals(first.getSourceLineId(), other.getSourceLineId())
                && Objects.equals(first.getPdId(), other.getPdId()) && Objects.equals(first.getSkuPdId(), other.getSkuPdId())
                && Objects.equals(first.getWarehouseType(), other.getWarehouseType())
                && Objects.equals(first.getStockUpType(), other.getStockUpType())
                && Objects.equals(first.getInboundReceiptDetailId(), other.getInboundReceiptDetailId())
                && Objects.equals(first.getAllocationExecutionLineId(), other.getAllocationExecutionLineId())
                && Objects.equals(JSON.toJSONString(first.getSourceBill()), JSON.toJSONString(other.getSourceBill()))
                && Objects.equals(JSON.toJSONString(first.getAllocationExecutionBill()), JSON.toJSONString(other.getAllocationExecutionBill()))
                && Objects.equals(JSON.toJSONString(first.getPickingOrigins()), JSON.toJSONString(other.getPickingOrigins()));
    }

    /**
     * 不同原操作号可以共用逆向表头，来源身份保存在每笔明细上。
     */
    private void append(Map<String, PickCancelReqDto> requests, OutboundExecutionInventoryRespDto fact,
                        PickingOriginRespDto origin, BigDecimal cancel,
                        Function<BusinessBillInfoDto, ReservationBillInfoDto> reservationFactory) {
        ExecutionBillInfoDto anchor = fact.getAllocationExecutionBill() == null
                ? fact.getExecutionBill() : fact.getAllocationExecutionBill();
        if (anchor == null || fact.getSourceBill() == null) {
            throw invalid(fact);
        }
        String key = fact.getSourceBill().getBusinessBillType() + ":" + fact.getSourceBill().getBusinessBillId()
                + ":" + origin.getExecutionBill().getExecutionBillType() + ":" + origin.getExecutionBill().getExecutionBillId();
        PickCancelReqDto request = requests.computeIfAbsent(key, ignored -> {
            PickCancelReqDto value = new PickCancelReqDto();
            value.setReservationBill(reservationFactory.apply(fact.getSourceBill()));
            value.setExecutionBill(origin.getExecutionBill());
            value.setAllocationExecutionBill(anchor);
            value.setOriginalPickOperationId(origin.getOperationId());
            value.setCancelReasonCode(1);
            value.setCancelItems(new ArrayList<>());
            return value;
        });
        if (!Objects.equals(request.getAllocationExecutionBill().getExecutionBillType(), anchor.getExecutionBillType())
                || !Objects.equals(request.getAllocationExecutionBill().getExecutionBillId(), anchor.getExecutionBillId())) {
            throw invalid(fact);
        }
        PickCancelItemDto item = new PickCancelItemDto();
        item.setOriginalPickingRecordId(origin.getOriginalPickingRecordId());
        item.setOriginalPickOperationId(origin.getOperationId());
        item.setAllocationDetailId(fact.getAllocationDetailId());
        item.setAllocationExecutionLineId(fact.getAllocationExecutionLineId() == null
                ? fact.getExecutionLineId() : fact.getAllocationExecutionLineId());
        ReservationBillProductInfoDto reservation = new ReservationBillProductInfoDto();
        reservation.setReservationBillPdId(fact.getSourceLineId());
        reservation.setLineKey("PICK-REVERSE:" + origin.getOriginalPickingRecordId());
        item.setReservationBillProduct(reservation);
        ExecutionBillProductInfoDto execution = new ExecutionBillProductInfoDto();
        execution.setExecutionBillPdId(origin.getExecutionLineId());
        execution.setLineKey(reservation.getLineKey());
        item.setExecutionBillProduct(execution);
        item.setPdId(fact.getPdId());
        item.setSkuPdId(fact.getSkuPdId());
        item.setWarehouseType(fact.getWarehouseType());
        item.setStockUpType(fact.getStockUpType());
        item.setCancelQuantity(cancel);
        request.getCancelItems().add(item);
    }

    /**
     * 空阶段按零量处理，负阶段量明确拒绝。
     */
    private BigDecimal quantity(BigDecimal value) {
        if (value != null && value.signum() < 0) {
            throw new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN, "阶段量", "负数");
        }
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * 返回已有国际化事实身份错误，携带可定位的分配ID。
     */
    private ServiceException invalid(OutboundExecutionInventoryRespDto fact) {
        return new ServiceException(WmsErrorCode.WMS_LINE_IDENTITY_BROKEN,
                fact.getAllocationDetailId(), "原拣货来源或阶段预算不一致");
    }
}
