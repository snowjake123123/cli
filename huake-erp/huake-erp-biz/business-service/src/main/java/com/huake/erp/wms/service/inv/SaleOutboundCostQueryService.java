package com.huake.erp.wms.service.inv;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.wms.api.dto.ActualShipmentBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualShipmentQueryItemDto;
import com.huake.erp.wms.api.dto.ActualShipmentRespDto;
import com.huake.erp.wms.api.dto.BusinessBillInfoDto;
import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import com.huake.erp.wms.vo.resp.WmsSaleOutboundCostRowVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 销售订单维度的公共库存实际出库与成本统一查询服务。
 * 数量与出库事实经 {@link WmsInvRemoteQueryService#actualShipmentBatchQuery} 从 WMS 批量取得，
 * 成本金额取 ERP 本地 wms_inventory_cost_settlement 中当前有效且业务选用的已完成结转，
 * 冲销按动作方向做差，供业务对账、销售利润等财务报表共用，替代旧冻结记录乘旧入库单价的取数口径。
 *
 * @author 杨海生
 * @since 2026-08-19
 */
@Slf4j
@Service
public class SaleOutboundCostQueryService {

    /**
     * WMS 批量查询每批订单数上限，遵守报表改造契约的每批最多 500 个稳定键约束。
     */
    private static final int ORDER_BATCH_SIZE = 500;

    /**
     * 成本结转稳定键每批 IN 查询上限，避免单条 SQL 的 IN 条件过长。
     */
    private static final int SETTLEMENT_KEY_BATCH_SIZE = 1000;

    /**
     * WMS 动作类型：9 出库。
     */
    private static final int ACTION_TYPE_OUTBOUND = 9;

    /**
     * WMS 动作类型：10 冲销出库。
     */
    private static final int ACTION_TYPE_OUTBOUND_REVERSE = 10;

    /**
     * 成本结转状态：2 已完成。
     */
    private static final int SETTLEMENT_STATUS_COMPLETED = 2;

    /**
     * 业务选用结转标志：1 选用（业务发生时 COST_CAL_TYPE 选用的成本方法结果）。
     */
    private static final int SELECTED_FLAG_YES = 1;

    /**
     * 成本范围：0 公共库存。
     */
    private static final int COST_SCOPE_PUBLIC = 0;

    /**
     * 成本范围：1 订单专项库存，沿用采购、生产等供货单金额。
     */
    private static final int COST_SCOPE_SPECIAL = 1;

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;

    @Resource
    private WmsInventoryCostSettlementService wmsInventoryCostSettlementService;

    /**
     * 查询销售订单维度的公共库存实际出库净量与已结转成本净额。
     * 订单专项库存已由采购、生产等供货单计价，不再追加到库存供货中。
     * 行粒度为（销售订单 × 实际出库单）；净量 = 出库数量 - 冲销出库数量，
     * 成本净额 = 出库结转金额 - 冲销结转金额；存在出库事实但无已完成选用结转的数量计入待核算，
     * 不计入成本金额，避免把缺失金额当 0 掩盖。
     *
     * @param orgId      业务组织 ID
     * @param saleOrders 销售订单身份列表（类型/ID/编号/制单人），复用 WMS 来源单据契约字段
     * @return 按（销售订单 × 实际出库单）汇总的净出库数量与成本行
     */
    public List<WmsSaleOutboundCostRowVo> queryOutboundCostBySaleOrders(Long orgId, List<BusinessBillInfoDto> saleOrders) {
        if (!JHLongUtil.isNotNullOrZero(orgId) || CollUtil.isEmpty(saleOrders)) {
            return new ArrayList<>();
        }
        // 1. 过滤身份不完整的订单，按（类型 + ID）去重，并以订单 ID 字符串（即 WMS 请求稳定键）建回配映射
        Map<String, BusinessBillInfoDto> uniqueOrders = new LinkedHashMap<>();
        for (BusinessBillInfoDto saleOrder : saleOrders) {
            if (saleOrder == null || saleOrder.getBusinessBillType() == null
                    || !JHLongUtil.isNotNullOrZero(saleOrder.getBusinessBillId())
                    || ObjectUtil.isEmpty(saleOrder.getBusinessBillCode())
                    || !JHLongUtil.isNotNullOrZero(saleOrder.getBusinessBillCreatorId())) {
                log.warn("销售订单出库成本查询跳过身份不完整订单，sourceBill={}", saleOrder);
                continue;
            }
            uniqueOrders.putIfAbsent(saleOrder.getBusinessBillType() + ":" + saleOrder.getBusinessBillId(), saleOrder);
        }
        if (uniqueOrders.isEmpty()) {
            return new ArrayList<>();
        }
        Map<String, BusinessBillInfoDto> orderByRequestKey = new HashMap<>();
        for (BusinessBillInfoDto saleOrder : uniqueOrders.values()) {
            orderByRequestKey.put(String.valueOf(saleOrder.getBusinessBillId()), saleOrder);
        }
        // 2. 分批查询 WMS 实际出库事实
        List<ActualShipmentRespDto> facts = queryShipmentFacts(orgId, new ArrayList<>(uniqueOrders.values()));
        if (CollUtil.isEmpty(facts)) {
            log.info("销售订单出库成本查询完成，订单数={}，出库事实=0，汇总行=0，待核算事实=0", uniqueOrders.size());
            return new ArrayList<>();
        }
        // 3. 按稳定结转键批量查询 ERP 当前有效的成本结转
        Map<String, WmsInventoryCostSettlement> settlementMap = queryCurrentSettlements(facts);
        // 4. 按（销售订单 × 实际出库单）聚合净出库数量与成本净额
        return aggregateRows(orderByRequestKey, facts, settlementMap);
    }

    /**
     * 分批调用 WMS 实际出库批量查询，仅保留公共库存事实。
     * requestKey 使用销售订单 ID 以便响应回配订单。
     *
     * @param orgId      业务组织 ID
     * @param saleOrders 已校验的销售订单身份列表
     * @return WMS 返回的实际出库事实
     */
    private List<ActualShipmentRespDto> queryShipmentFacts(Long orgId, List<BusinessBillInfoDto> saleOrders) {
        List<ActualShipmentRespDto> facts = new ArrayList<>();
        for (List<BusinessBillInfoDto> batch : CollUtil.split(saleOrders, ORDER_BATCH_SIZE)) {
            ActualShipmentBatchQueryReqDto request = new ActualShipmentBatchQueryReqDto();
            request.setOrgId(orgId);
            List<ActualShipmentQueryItemDto> items = new ArrayList<>(batch.size());
            for (BusinessBillInfoDto saleOrder : batch) {
                ActualShipmentQueryItemDto item = new ActualShipmentQueryItemDto();
                item.setRequestKey(String.valueOf(saleOrder.getBusinessBillId()));
                item.setSourceBill(saleOrder);
                items.add(item);
            }
            request.setItems(items);
            List<ActualShipmentRespDto> batchFacts = wmsInvRemoteQueryService.actualShipmentBatchQuery(request);
            if (CollUtil.isNotEmpty(batchFacts)) {
                // 在按出库单聚合前区分货源，同单混合供货仅补入公共库存及其冲销。
                batchFacts.stream().filter(this::isPublicInventoryShipment).forEach(facts::add);
            }
        }
        return facts;
    }

    /**
     * 识别公共库存出库事实，缺少货源维度时拒绝计算，避免将专项成本重复计入或漏计公共库存。
     *
     * @param fact WMS 实际出库或冲销事实
     * @return 是否属于公共库存供货
     */
    private boolean isPublicInventoryShipment(ActualShipmentRespDto fact) {
        if (fact == null || !Boolean.TRUE.equals(fact.getFound())) {
            return false;
        }
        if (!Objects.equals(fact.getCostScopeType(), COST_SCOPE_PUBLIC)
                && !Objects.equals(fact.getCostScopeType(), COST_SCOPE_SPECIAL)) {
            log.warn("销售订单库存供货缺少有效成本范围，requestKey={}，costFactKey={}，costScopeType={}",
                    fact.getRequestKey(), fact.getCostFactKey(), fact.getCostScopeType());
            throw new ServiceException(CommonErrorCode.OPERATION_ERROR);
        }
        return Objects.equals(fact.getCostScopeType(), COST_SCOPE_PUBLIC);
    }

    /**
     * 按出库事实的稳定结转键（操作号 + 成本事实键）分批查询 ERP 成本结转，
     * 仅保留业务选用且已完成的当前有效结转，每个稳定键取一条选用结果。
     *
     * @param facts WMS 实际出库事实
     * @return 稳定结转键到选用结转的映射
     */
    private Map<String, WmsInventoryCostSettlement> queryCurrentSettlements(List<ActualShipmentRespDto> facts) {
        List<String> orderKeys = facts.stream()
                .filter(fact -> ObjectUtil.isNotEmpty(fact.getOperationId())
                        && ObjectUtil.isNotEmpty(fact.getCostFactKey()))
                .flatMap(fact -> wmsInventoryCostSettlementService.settlementOrderKeyCandidates(
                        fact.getOperationId(), fact.getCostFactKey()).stream())
                .distinct()
                .toList();
        Map<String, WmsInventoryCostSettlement> settlementMap = new HashMap<>();
        for (List<String> batch : CollUtil.split(orderKeys, SETTLEMENT_KEY_BATCH_SIZE)) {
            for (WmsInventoryCostSettlement settlement : wmsInventoryCostSettlementService.findCurrentByOrderKeys(batch)) {
                if (Objects.equals(settlement.getSelectedFlag(), SELECTED_FLAG_YES)
                        && Objects.equals(settlement.getStatus(), SETTLEMENT_STATUS_COMPLETED)) {
                    settlementMap.put(settlement.getSettlementOrderKey(), settlement);
                }
            }
        }
        return settlementMap;
    }

    /**
     * 按（销售订单 × 实际出库单）聚合出库净量与成本净额。
     * 出库（动作 9）计正方向，冲销出库（动作 10）计负方向；结转金额为非负存值，随事实方向做差。
     *
     * @param orderByRequestKey 请求稳定键（订单 ID 字符串）到销售订单身份的映射
     * @param facts             WMS 实际出库事实
     * @param settlementMap     稳定结转键到选用结转的映射
     * @return 汇总结果行
     */
    private List<WmsSaleOutboundCostRowVo> aggregateRows(Map<String, BusinessBillInfoDto> orderByRequestKey,
                                                        List<ActualShipmentRespDto> facts,
                                                        Map<String, WmsInventoryCostSettlement> settlementMap) {
        Map<String, WmsSaleOutboundCostRowVo> rowMap = new LinkedHashMap<>();
        int unsettledFactCount = 0;
        for (ActualShipmentRespDto fact : facts) {
            if (!Boolean.TRUE.equals(fact.getFound())) {
                continue;
            }
            int direction = resolveDirection(fact.getActionType());
            if (direction == 0) {
                log.warn("销售订单出库成本查询忽略未知动作类型，requestKey={}，actionType={}",
                        fact.getRequestKey(), fact.getActionType());
                continue;
            }
            BusinessBillInfoDto saleOrder = orderByRequestKey.get(fact.getRequestKey());
            if (saleOrder == null) {
                log.warn("销售订单出库成本查询无法回配订单，requestKey={}", fact.getRequestKey());
                continue;
            }
            WmsInventoryCostSettlement settlement = wmsInventoryCostSettlementService
                    .settlementOrderKeyCandidates(fact.getOperationId(), fact.getCostFactKey()).stream()
                    .map(settlementMap::get).filter(Objects::nonNull).findFirst().orElse(null);
            if (settlement == null) {
                unsettledFactCount++;
            }
            WmsSaleOutboundCostRowVo row = rowMap.computeIfAbsent(rowKey(saleOrder, fact), key -> {
                WmsSaleOutboundCostRowVo newRow = new WmsSaleOutboundCostRowVo();
                newRow.setSaleOrderType(saleOrder.getBusinessBillType());
                newRow.setSaleOrderId(saleOrder.getBusinessBillId());
                if (fact.getExecutionBill() != null) {
                    newRow.setExecutionBillType(fact.getExecutionBill().getExecutionBillType());
                    newRow.setExecutionBillId(fact.getExecutionBill().getExecutionBillId());
                    newRow.setExecutionBillCode(fact.getExecutionBill().getExecutionBillCode());
                    newRow.setExecutionBillCreatorId(fact.getExecutionBill().getExecutionBillCreatorId());
                }
                newRow.setNetOutboundQty(BigDecimal.ZERO);
                newRow.setCostAmount(BigDecimal.ZERO);
                newRow.setUnsettledQty(BigDecimal.ZERO);
                return newRow;
            });
            BigDecimal factQty = ObjectUtil.defaultIfNull(fact.getQuantity(), BigDecimal.ZERO).abs()
                    .multiply(BigDecimal.valueOf(direction));
            row.setNetOutboundQty(row.getNetOutboundQty().add(factQty));
            if (settlement == null) {
                // 无已完成选用结转的事实仅计入待核算数量，不按 0 金额掩盖
                row.setUnsettledQty(row.getUnsettledQty().add(factQty));
            } else {
                BigDecimal costAmount = ObjectUtil.defaultIfNull(settlement.getInventoryCostAmount(), BigDecimal.ZERO)
                        .multiply(BigDecimal.valueOf(direction));
                row.setCostAmount(row.getCostAmount().add(costAmount));
            }
        }
        log.info("销售订单出库成本查询完成，订单数={}，出库事实={}，汇总行={}，待核算事实={}",
                orderByRequestKey.size(), facts.size(), rowMap.size(), unsettledFactCount);
        return new ArrayList<>(rowMap.values());
    }

    /**
     * 解析事实方向：出库计正方向，冲销出库计负方向，其他动作不参与报表口径。
     *
     * @param actionType WMS 动作类型
     * @return 1 正方向、-1 负方向、0 不参与
     */
    private int resolveDirection(Integer actionType) {
        if (Objects.equals(actionType, ACTION_TYPE_OUTBOUND)) {
            return 1;
        }
        if (Objects.equals(actionType, ACTION_TYPE_OUTBOUND_REVERSE)) {
            return -1;
        }
        return 0;
    }

    /**
     * 生成聚合行键：订单类型 + 订单 ID + 出库单类型 + 出库单 ID。
     *
     * @param saleOrder 销售订单身份
     * @param fact      WMS 实际出库事实
     * @return 聚合行键
     */
    private String rowKey(BusinessBillInfoDto saleOrder, ActualShipmentRespDto fact) {
        String executionKey = fact.getExecutionBill() == null ? "none"
                : fact.getExecutionBill().getExecutionBillType() + ":" + fact.getExecutionBill().getExecutionBillId();
        return saleOrder.getBusinessBillType() + ":" + saleOrder.getBusinessBillId() + ":" + executionKey;
    }
}
