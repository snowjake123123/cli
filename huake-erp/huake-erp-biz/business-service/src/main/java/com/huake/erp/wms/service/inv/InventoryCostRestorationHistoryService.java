package com.huake.erp.wms.service.inv;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 按原出库、退料还原及退料冲销引用链计算净还原预算，不修改历史结转。
 *
 * @author kimi0614
 * @since 2026-11-03
 */
@Slf4j
@Service
public class InventoryCostRestorationHistoryService {

    @Resource
    private WmsInventoryCostSettlementService settlementService;

    /**
     * 读取原出库的有效还原进度，退料已冲销部分同时扣减数量、金额和源层进度。
     *
     * @param originalSettlementIds 原出库双账结转ID
     * @return 仅用于本次预算计算的净还原快照，禁止持久化这些计算对象
     * @throws ServiceException 冲销双账不完整或累计扣回超过原还原预算
     */
    public List<WmsInventoryCostSettlement> netRestorations(List<Long> originalSettlementIds) {
        log.debug("开始读取净还原预算，originalSettlementCount={}", originalSettlementIds.size());
        // 1. 批量读取两级引用，不能把退料冲销当成原出库的直接子结转。
        List<WmsInventoryCostSettlement> restorations = settlementService
                .findCurrentByOriginalSettlementIds(originalSettlementIds).stream()
                .filter(item -> Objects.equals(item.getSettlementType(), 3)
                        || Objects.equals(item.getSettlementType(), 5)).toList();
        List<Long> returnIds = restorations.stream().filter(item -> Objects.equals(item.getSettlementType(), 3))
                .map(WmsInventoryCostSettlement::getId).toList();
        if (returnIds.isEmpty()) {
            return restorations;
        }
        List<WmsInventoryCostSettlement> undoSettlements = settlementService
                .findCurrentByOriginalSettlementIds(returnIds).stream()
                .filter(item -> Objects.equals(item.getSettlementType(), 4)).toList();
        validateUndoPairs(undoSettlements, restorations);
        Map<Long, List<WmsInventoryCostSettlement>> reversals = undoSettlements.stream()
                .collect(Collectors.groupingBy(WmsInventoryCostSettlement::getOriginalSettlementId));
        // 2. 只生成内存净快照，原结转、引用、请求摘要及版本均保留。
        List<WmsInventoryCostSettlement> result = new ArrayList<>();
        for (WmsInventoryCostSettlement restoration : restorations) {
            List<WmsInventoryCostSettlement> undos = reversals.getOrDefault(restoration.getId(), List.of());
            result.add(undos.isEmpty() ? restoration : netRestoration(restoration, undos));
        }
        log.debug("净还原预算计算完成，restorationCount={}", result.size());
        return result;
    }

    /**
     * 对同一方法的退料还原扣回已完成冲销；不把归属转移证据解释为原层恢复。
     */
    private WmsInventoryCostSettlement netRestoration(WmsInventoryCostSettlement original,
                                                      List<WmsInventoryCostSettlement> undos) {
        if (!Objects.equals(original.getStatus(), 2) || original.getQuantity() == null || original.getQuantity().signum() <= 0
                || undos.stream().anyMatch(item -> !Objects.equals(item.getStatus(), 2)
                || !Objects.equals(item.getCostMethod(), original.getCostMethod())
                || !Objects.equals(item.getTenantId(), original.getTenantId())
                || !Objects.equals(item.getOrgId(), original.getOrgId())
                || !Objects.equals(item.getPdId(), original.getPdId())
                || !Objects.equals(item.getSkuPdId(), original.getSkuPdId()))) {
            throw invalidHistory();
        }
        WmsInventoryCostSettlement net = new WmsInventoryCostSettlement();
        BeanUtils.copyProperties(original, net);
        for (WmsInventoryCostSettlement undo : undos) {
            net.setQuantity(subtract(net.getQuantity(), undo.getQuantity()));
            net.setInventoryCostAmount(subtract(net.getInventoryCostAmount(), undo.getInventoryCostAmount()));
            net.setOriginalBusinessAmount(subtract(net.getOriginalBusinessAmount(), undo.getOriginalBusinessAmount()));
        }
        JSONObject payload = JSON.parseObject(original.getResultPayload());
        if (payload == null || Boolean.TRUE.equals(payload.getBoolean("scopeTransferred"))) {
            throw invalidHistory();
        }
        JSONArray layers = payload.getJSONArray("layerChanges");
        if (layers == null || layers.isEmpty()) {
            throw invalidHistory();
        }
        for (int index = 0; index < layers.size(); index++) {
            JSONObject layer = layers.getJSONObject(index);
            BigDecimal quantity = subtract(layer.getBigDecimal("newQuantity"), layer.getBigDecimal("oldQuantity"));
            BigDecimal amount = subtract(layer.getBigDecimal("newAmount"), layer.getBigDecimal("oldAmount"));
            layer.put("oldQuantity", BigDecimal.ZERO);
            layer.put("newQuantity", netLayerValue(quantity, original, undos));
            layer.put("oldAmount", BigDecimal.ZERO);
            layer.put("newAmount", netLayerValue(amount, original, undos));
        }
        // 跨仓退料的原消费预算保存在 sourceLayerRestores；其新层与源层身份仍各自保留。
        JSONArray sourceRestores = payload.getJSONArray("sourceLayerRestores");
        if (sourceRestores != null) {
            for (int index = 0; index < sourceRestores.size(); index++) {
                JSONObject source = sourceRestores.getJSONObject(index);
                source.put("quantity", netLayerValue(source.getBigDecimal("quantity"), original, undos));
                source.put("amount", netLayerValue(source.getBigDecimal("amount"), original, undos));
            }
        }
        net.setResultPayload(payload.toJSONString());
        return net;
    }

    /**
     * 与 undoRestoredLayers 保持相同的六位比例和逐层舍入，不按净数量重新分摊历史金额。
     */
    private BigDecimal netLayerValue(BigDecimal value, WmsInventoryCostSettlement original,
                                     List<WmsInventoryCostSettlement> undos) {
        if (value == null || value.signum() < 0) {
            throw invalidHistory();
        }
        BigDecimal net = value;
        for (WmsInventoryCostSettlement undo : undos) {
            BigDecimal ratio = undo.getQuantity().divide(original.getQuantity(), 6, RoundingMode.HALF_UP);
            net = subtract(net, value.multiply(ratio).setScale(6, RoundingMode.HALF_UP));
        }
        return net;
    }

    /**
     * 冲销必须有同事实双账，且分别引用同一退料双账，不接受单边冲销或双边数量不一致。
     */
    private void validateUndoPairs(List<WmsInventoryCostSettlement> undos, List<WmsInventoryCostSettlement> originals) {
        Map<Long, WmsInventoryCostSettlement> byId = originals.stream()
                .collect(Collectors.toMap(WmsInventoryCostSettlement::getId, item -> item));
        if (undos.stream().anyMatch(item -> item.getSettlementOrderKey() == null || item.getQuantity() == null)) {
            throw invalidHistory();
        }
        Map<String, List<WmsInventoryCostSettlement>> groups = undos.stream()
                .collect(Collectors.groupingBy(WmsInventoryCostSettlement::getSettlementOrderKey));
        for (List<WmsInventoryCostSettlement> pair : groups.values()) {
            if (pair.size() != 2 || !pair.stream().map(WmsInventoryCostSettlement::getCostMethod)
                    .collect(Collectors.toSet()).equals(Set.of(0, 1))) {
                throw invalidHistory();
            }
            WmsInventoryCostSettlement left = pair.get(0);
            WmsInventoryCostSettlement right = pair.get(1);
            WmsInventoryCostSettlement leftOriginal = byId.get(left.getOriginalSettlementId());
            WmsInventoryCostSettlement rightOriginal = byId.get(right.getOriginalSettlementId());
            if (leftOriginal == null || rightOriginal == null || left.getQuantity().compareTo(right.getQuantity()) != 0
                    || !Objects.equals(leftOriginal.getSettlementOrderKey(), rightOriginal.getSettlementOrderKey())
                    || !Objects.equals(left.getCostFactKey(), right.getCostFactKey())) {
                throw invalidHistory();
            }
        }
        log.debug("退料冲销双账核对完成，undoGroupCount={}", groups.size());
    }

    /**
     * 已冲销的预算不得成为负数，原双账不一致时继续阻断。
     */
    private BigDecimal subtract(BigDecimal value, BigDecimal reversed) {
        if (value == null || reversed == null || reversed.signum() < 0 || value.compareTo(reversed) < 0) {
            throw invalidHistory();
        }
        return value.subtract(reversed);
    }

    private ServiceException invalidHistory() {
        return new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
    }
}
