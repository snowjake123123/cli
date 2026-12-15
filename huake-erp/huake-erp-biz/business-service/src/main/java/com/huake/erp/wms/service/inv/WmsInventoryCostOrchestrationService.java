package com.huake.erp.wms.service.inv;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.business.service.currency.BaseCurrencyFreezeService;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.model.system.enums.SysParamKeyEnum;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.system.service.SysParamSettingService;
import com.huake.erp.wms.api.dto.ActualReceiptBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualReceiptQueryItemDto;
import com.huake.erp.wms.api.dto.ActualReceiptRespDto;
import com.huake.erp.wms.api.dto.ActualShipmentBatchQueryReqDto;
import com.huake.erp.wms.api.dto.ActualShipmentQueryItemDto;
import com.huake.erp.wms.api.dto.ActualShipmentRespDto;
import com.huake.erp.wms.api.dto.InventoryOwnershipChangeRespDto;
import com.huake.erp.wms.entity.WmsInventoryCostLayer;
import com.huake.erp.wms.entity.WmsInventoryCostPool;
import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import com.huake.erp.wms.service.inv.model.CostActualFact;
import com.huake.erp.wms.service.inv.model.CostBusinessAmountLine;
import com.huake.erp.wms.service.inv.model.CostEventCommand;
import com.huake.erp.wms.service.inv.model.CostEventType;
import com.huake.erp.wms.service.inv.model.CostExpectedLine;
import com.huake.erp.wms.service.inv.model.CostLineResult;
import com.huake.erp.wms.service.inv.model.CostRestorationContext;
import com.huake.erp.wms.service.inv.model.CostRestorationProgress;
import com.huake.erp.wms.service.inv.model.CostSettlementBuildContext;
import com.huake.erp.wms.service.inv.model.CostSettlementResult;
import com.huake.erp.wms.service.inv.model.InventoryCostDimension;
import com.huake.erp.wms.service.inv.model.InventoryCostLayerChange;
import com.huake.erp.wms.service.inv.model.InventoryCostLayerConsumption;
import com.huake.erp.wms.service.inv.model.InventoryCostPoolChange;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 统一库存成本编排服务。
 *
 * <p>业务入口只提交 WMS 成功后的成本事件，本服务以 WMS 实际收发事实为唯一输入，
 * 在一个 ERP 本地事务内同步维护 FIFO、MWAM、成本层和成本结转。</p>
 *
 * @author kimi0614
 * @since 2026-08-17
 */
@Slf4j
@Service
public class WmsInventoryCostOrchestrationService {

    private static final int COST_METHOD_MWAM = 0;
    private static final int COST_METHOD_FIFO = 1;
    private static final int SETTLEMENT_INBOUND = 0;
    private static final int SETTLEMENT_OUTBOUND = 1;
    private static final int SETTLEMENT_RETURN_INBOUND = 3;
    private static final int SETTLEMENT_REVERSE_INBOUND = 4;
    private static final int SETTLEMENT_REVERSE_OUTBOUND = 5;
    /**
     * 归属转移结转类型：与专项转公共归属变化结转（WmsInventoryOwnershipCostTransferService）同类型，
     * 退货还原后的维度转移也落该类型，对账可统一按转移口径追溯。
     */
    private static final int SETTLEMENT_OWNERSHIP_TRANSFER = 6;
    /** 成本范围：公共库存。 */
    private static final int COST_SCOPE_PUBLIC = 0;
    /** 成本范围：订单专项库存。 */
    private static final int COST_SCOPE_SPECIAL = 1;
    private static final int SCALE = 6;
    private static final DateTimeFormatter PERIOD_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;

    @Resource
    private WmsInventoryCostPoolService costPoolService;

    @Resource
    private WmsInventoryCostLayerService costLayerService;

    @Resource
    private InventoryCostConsumptionEvidenceService consumptionEvidenceService;

    @Resource
    private WmsInventoryCostSettlementService settlementService;

    @Resource
    private InventoryCostRestorationHistoryService restorationHistoryService;

    @Resource
    private BaseCurrencyFreezeService baseCurrencyFreezeService;

    @Resource
    private WmsInventoryOwnershipCostTransferService ownershipCostTransferService;

    @Resource
    private SysParamSettingService sysParamSettingService;

    /**
     * 处理 WMS 销售专项释放后返回的成本归属转移事实。
     *
     * @param operationId 销售变更或关闭的稳定操作号
     * @param changes WMS 归属变化事实
     */
    @Transactional(rollbackFor = Exception.class)
    public void settleOwnershipTransfers(String operationId,
                                         List<InventoryOwnershipChangeRespDto> changes) {
        ownershipCostTransferService.settle(operationId, changes);
    }

    /**
     * 结转普通入库成本。
     *
     * @param command 成本事件命令
     * @return 双账成本结果
     */
    @Transactional(rollbackFor = Exception.class)
    public CostSettlementResult settleInbound(CostEventCommand command) {
        validateCommand(command, CostEventType.INBOUND);
        List<CostActualFact> facts = loadFacts(command);
        validateFacts(command, facts);
        return settleForward(command, facts, SETTLEMENT_INBOUND, true);
    }

    /**
     * 结转普通出库成本。
     *
     * @param command 成本事件命令
     * @return 双账成本结果
     */
    @Transactional(rollbackFor = Exception.class)
    public CostSettlementResult settleOutbound(CostEventCommand command) {
        validateCommand(command, CostEventType.OUTBOUND);
        List<CostActualFact> facts = loadFacts(command);
        validateFacts(command, facts);
        return settleForward(command, facts, SETTLEMENT_OUTBOUND, false);
    }

    /**
     * 恢复销售退货或生产、委外退料的原成本。
     *
     * @param command 退货入库成本命令
     * @return 双账逆向结转结果
     */
    @Transactional(rollbackFor = Exception.class)
    public CostSettlementResult settleReturnInbound(CostEventCommand command) {
        validateCommand(command, CostEventType.RETURN_INBOUND);
        List<CostActualFact> facts = loadFacts(command);
        validateFacts(command, facts);
        return settleRestoration(command, facts, SETTLEMENT_RETURN_INBOUND);
    }

    /**
     * 处理允许的入库或出库冲销。
     *
     * @param command 冲销成本命令
     * @return 双账逆向结转结果
     */
    @Transactional(rollbackFor = Exception.class)
    public CostSettlementResult settleReverse(CostEventCommand command) {
        if (command == null || (command.getEventType() != CostEventType.REVERSE_INBOUND
                && command.getEventType() != CostEventType.REVERSE_OUTBOUND)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        validateCommand(command, command.getEventType());
        List<CostActualFact> facts = loadFacts(command);
        validateFacts(command, facts);
        int settlementType = command.getEventType() == CostEventType.REVERSE_INBOUND
                ? SETTLEMENT_REVERSE_INBOUND : SETTLEMENT_REVERSE_OUTBOUND;
        if (command.getEventType() == CostEventType.REVERSE_INBOUND) {
            Map<String, List<WmsInventoryCostSettlement>> originals =
                    findOriginalInboundSettlements(facts);
            if (originals.values().stream().allMatch(items -> items.stream()
                    .allMatch(item -> Objects.equals(item.getSettlementType(), SETTLEMENT_RETURN_INBOUND)))) {
                return settleUndoRestoration(command, facts, originals);
            }
            if (originals.values().stream().anyMatch(items -> items.stream()
                    .anyMatch(item -> !Objects.equals(item.getSettlementType(), SETTLEMENT_INBOUND)))) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            validateReverseBusinessAmounts(command, facts, originals);
            return settleForward(command, facts, settlementType, false, originals);
        }
        return settleRestoration(command, facts, settlementType);
    }

    private CostSettlementResult settleUndoRestoration(
            CostEventCommand command, List<CostActualFact> facts,
            Map<String, List<WmsInventoryCostSettlement>> originalsByFact) {
        int selectedCostMethod = selectedMethod(command);
        Map<String, BigDecimal> amountByLine = businessAmounts(command);
        Map<String, BigDecimal> amountByFact = allocateBusinessAmounts(command, facts, amountByLine);
        CostSettlementResult existingResult = findExistingResult(command, facts, amountByLine, selectedCostMethod);
        if (existingResult != null) {
            return existingResult;
        }
        Map<Long, InventoryCostLayerChange> layerChanges = new LinkedHashMap<>();
        Map<Long, InventoryCostPoolChange> poolChanges = new LinkedHashMap<>();
        List<WmsInventoryCostSettlement> settlements = new ArrayList<>();
        Map<String, CostLineResult> results = new LinkedHashMap<>();
        for (CostActualFact fact : facts) {
            List<WmsInventoryCostSettlement> originals = originalsByFact.get(fact.getCostFactKey());
            if (originals.size() != 2 || originals.stream()
                    .anyMatch(item -> !Objects.equals(item.getSettlementType(), SETTLEMENT_RETURN_INBOUND))) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            // TX-169：维度已转移到公共池的退货还原，还原增量落在公共层而非原层，
            // 按原层口径冲销回退会把原层扣成负数；此类退货不支持冲销，须按受控调整口径处理
            if (originals.stream().anyMatch(item -> Boolean.TRUE.equals(
                    JSON.parseObject(item.getResultPayload()).getBoolean("scopeTransferred")))) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            WmsInventoryCostSettlement fifo = originals.stream()
                    .filter(item -> item.getCostMethod() == COST_METHOD_FIFO).findFirst().orElseThrow();
            WmsInventoryCostSettlement mwam = originals.stream()
                    .filter(item -> item.getCostMethod() == COST_METHOD_MWAM).findFirst().orElseThrow();
            BigDecimal ratio = fact.getQuantity().divide(fifo.getQuantity(), SCALE, RoundingMode.HALF_UP);
            BigDecimal fifoAmount = fifo.getInventoryCostAmount().multiply(ratio).setScale(SCALE, RoundingMode.HALF_UP);
            BigDecimal mwamAmount = mwam.getInventoryCostAmount().multiply(ratio).setScale(SCALE, RoundingMode.HALF_UP);
            verifyCostAmount(fifoAmount, undoRestoredLayers(fifo, ratio, layerChanges));
            InventoryCostDimension dimension = new InventoryCostDimension(fifo.getPdId(), fifo.getSkuPdId(),
                    fifo.getWarehouseType(), fifo.getCostScopeType(), fifo.getRelatedOrderType(),
                    fifo.getRelatedOrderId(), fifo.getRelatedOrderLineId());
            List<WmsInventoryCostPool> pools = costPoolService.findOrInitializeDualPools(dimension,
                    command.getCurrency());
            WmsInventoryCostPool fifoPool = findPool(pools, COST_METHOD_FIFO);
            WmsInventoryCostPool mwamPool = findPool(pools, COST_METHOD_MWAM);
            addPoolChange(poolChanges, fifoPool, fact.getQuantity().negate(), fifoAmount.negate(),
                    command.getOperationId());
            addPoolChange(poolChanges, mwamPool, fact.getQuantity().negate(), mwamAmount.negate(),
                    command.getOperationId());
            CostSettlementBuildContext context = new CostSettlementBuildContext();
            context.setCommand(command);
            context.setFact(fact);
            context.setDimension(dimension);
            context.setSettlementType(SETTLEMENT_REVERSE_INBOUND);
            context.setLineKey(resolveLineKey(command.getExpectedLines(), fact));
            context.setFifoAmount(fifoAmount);
            context.setMwamAmount(mwamAmount);
            context.setBusinessAmount(amountByFact.get(fact.getCostFactKey()));
            context.setResultPayload(JSON.toJSONString(Map.of("undoRestoration", true)));
            context.setCostPostingAt(LocalDateTime.now());
            context.setSelectedCostMethod(selectedCostMethod);
            settlements.add(buildInverseSettlement(context, fifo));
            settlements.add(buildInverseSettlement(context, mwam));
            addLineResult(results, resolveLineKey(command.getExpectedLines(), fact), fact,
                    fifoAmount, mwamAmount, selectedCostMethod);
        }
        costLayerService.consumeLayersByPlan(new ArrayList<>(layerChanges.values()));
        costPoolService.changeBalances(new ArrayList<>(poolChanges.values()));
        List<WmsInventoryCostSettlement> saved = settlementService.saveDualSettlementGroups(settlements);
        return buildResult(command, facts, saved, results, amountByLine);
    }

    /**
     * 按原退货快照扣回成本层，返回实际扣层合计供结转与池增量核对。
     */
    private BigDecimal undoRestoredLayers(WmsInventoryCostSettlement fifo, BigDecimal ratio,
                                          Map<Long, InventoryCostLayerChange> changes) {
        JSONObject payload = JSON.parseObject(fifo.getResultPayload());
        List<InventoryCostLayerChange> restored = payload.getJSONArray("layerChanges") == null
                ? List.of() : payload.getJSONArray("layerChanges").toJavaList(InventoryCostLayerChange.class);
        Map<Long, WmsInventoryCostLayer> current = costLayerService.findCurrentLayers(restored.stream()
                        .map(InventoryCostLayerChange::getLayerId).toList()).stream()
                .collect(Collectors.toMap(WmsInventoryCostLayer::getId, item -> item));
        BigDecimal totalAmount = BigDecimal.ZERO;
        for (InventoryCostLayerChange restoredItem : restored) {
            WmsInventoryCostLayer layer = current.get(restoredItem.getLayerId());
            if (layer == null) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
            }
            BigDecimal quantity = restoredItem.getNewQuantity().subtract(restoredItem.getOldQuantity())
                    .multiply(ratio).setScale(SCALE, RoundingMode.HALF_UP);
            BigDecimal amount = restoredItem.getNewAmount().subtract(restoredItem.getOldAmount())
                    .multiply(ratio).setScale(SCALE, RoundingMode.HALF_UP);
            totalAmount = totalAmount.add(amount);
            InventoryCostLayerChange change = changes.computeIfAbsent(layer.getId(), ignored -> {
                InventoryCostLayerChange item = new InventoryCostLayerChange();
                item.setLayerId(layer.getId());
                item.setOldQuantity(layer.getRemainingQty());
                item.setOldAmount(layer.getRemainingAmount());
                item.setOldStatus(layer.getStatus());
                item.setOldVersion(Objects.requireNonNullElse(layer.getVersion(), 0L));
                item.setNewQuantity(layer.getRemainingQty());
                item.setNewAmount(layer.getRemainingAmount());
                return item;
            });
            change.setNewQuantity(change.getNewQuantity().subtract(quantity));
            change.setNewAmount(change.getNewAmount().subtract(amount));
            change.setNewStatus(change.getNewQuantity().signum() == 0 ? 1 : 0);
        }
        return totalAmount;
    }

    private WmsInventoryCostPool findPool(List<WmsInventoryCostPool> pools, int costMethod) {
        return pools.stream().filter(item -> Objects.equals(item.getCostMethod(), costMethod)).findFirst()
                .orElseThrow(() -> new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID));
    }

    private CostSettlementResult settleForward(CostEventCommand command, List<CostActualFact> facts,
                                                int settlementType, boolean inbound) {
        return settleForward(command, facts, settlementType, inbound, Map.of());
    }

    private CostSettlementResult settleForward(CostEventCommand command, List<CostActualFact> facts,
                                               int settlementType, boolean inbound,
                                               Map<String, List<WmsInventoryCostSettlement>> originalsByFact) {
        Map<String, BigDecimal> amountByLine = businessAmounts(command);
        Map<String, BigDecimal> amountByFact = allocateBusinessAmounts(command, facts, amountByLine);
        int selectedCostMethod = selectedMethod(command);
        CostSettlementResult existingResult = findExistingResult(command, facts, amountByLine, selectedCostMethod);
        if (existingResult != null) {
            return existingResult;
        }
        Map<Long, WmsInventoryCostPool> pools = new LinkedHashMap<>();
        Map<Long, InventoryCostPoolChange> poolChanges = new LinkedHashMap<>();
        Map<Long, WmsInventoryCostLayer> layers = new LinkedHashMap<>();
        List<InventoryCostLayerChange> layerChanges = new ArrayList<>();
        List<WmsInventoryCostLayer> newLayers = new ArrayList<>();
        List<WmsInventoryCostSettlement> settlements = new ArrayList<>();
        Map<String, CostLineResult> lineResults = new LinkedHashMap<>();

        // 1. 按 WMS 事实逐行计算，池和层状态在内存中连续推进，最后批量 CAS 落库。
        for (CostActualFact fact : facts) {
            String lineKey = resolveLineKey(command.getExpectedLines(), fact);
            BigDecimal amount = amountByFact.get(fact.getCostFactKey());
            InventoryCostDimension dimension = buildDimension(fact);
            boolean zeroCostOutbound = isZeroCostOutbound(command, fact, inbound);
            List<WmsInventoryCostPool> dualPools = loadDualPools(dimension, command.getCurrency(),
                    zeroCostOutbound);
            costPoolService.validatePoolBalance(dualPools);
            WmsInventoryCostPool mwamPool = dualPools.stream()
                    .filter(pool -> Objects.equals(pool.getCostMethod(), COST_METHOD_MWAM)).findFirst()
                    .orElseThrow(() -> new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID));
            WmsInventoryCostPool fifoPool = dualPools.stream()
                    .filter(pool -> Objects.equals(pool.getCostMethod(), COST_METHOD_FIFO)).findFirst()
                    .orElseThrow(() -> new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID));
            pools.putIfAbsent(mwamPool.getId(), mwamPool);
            pools.putIfAbsent(fifoPool.getId(), fifoPool);
            mwamPool = pools.get(mwamPool.getId());
            fifoPool = pools.get(fifoPool.getId());
            BigDecimal fifoAmount;
            BigDecimal mwamAmount;
            List<InventoryCostLayerChange> factLayerChanges = new ArrayList<>();
            if (inbound) {
                fifoAmount = amount;
                mwamAmount = amount;
                addPoolChange(poolChanges, fifoPool, fact.getQuantity(), fifoAmount, command.getOperationId());
                addPoolChange(poolChanges, mwamPool, fact.getQuantity(), amount, command.getOperationId());
                newLayers.add(buildReceiptLayer(fact, dimension, amount, command));
            } else {
                if (zeroCostOutbound) {
                    validateZeroCostPools(fifoPool, mwamPool, fact.getQuantity());
                    fifoAmount = consumeZeroCostFifo(dimension, fact, layers, layerChanges, factLayerChanges);
                    mwamAmount = BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);
                } else if (Objects.equals(dimension.costScopeType(), 1)) {
                    // 专项库存沿用原口径：专项范围内加权平均；成本层仅按比例扣减用于余额和追溯，不能按层顺序定价。
                    mwamAmount = calculateMwamOutbound(mwamPool, fact.getQuantity());
                    fifoAmount = mwamAmount;
                    consumeSpecialAverageLayers(dimension, fact, layers, layerChanges, factLayerChanges);
                } else {
                    mwamAmount = calculateMwamOutbound(mwamPool, fact.getQuantity());
                    fifoAmount = consumeFifo(dimension, fact, layers, layerChanges, factLayerChanges);
                }
                addPoolChange(poolChanges, fifoPool, fact.getQuantity().negate(), fifoAmount.negate(),
                        command.getOperationId());
                addPoolChange(poolChanges, mwamPool, fact.getQuantity().negate(), mwamAmount.negate(),
                        command.getOperationId());
                amount = amount == null ? BigDecimal.ZERO : amount;
                addLineResult(lineResults, lineKey, fact, fifoAmount, mwamAmount, selectedCostMethod);
            }
            CostSettlementBuildContext buildContext = new CostSettlementBuildContext();
            buildContext.setCommand(command);
            buildContext.setFact(fact);
            buildContext.setDimension(dimension);
            buildContext.setSettlementType(settlementType);
            buildContext.setLineKey(lineKey);
            buildContext.setFifoAmount(fifoAmount);
            buildContext.setMwamAmount(mwamAmount);
            buildContext.setBusinessAmount(amount);
            buildContext.setResultPayload(buildPayload(command, fact, factLayerChanges));
            buildContext.setCostPostingAt(LocalDateTime.now());
            buildContext.setSelectedCostMethod(selectedCostMethod);
            List<WmsInventoryCostSettlement> dualSettlements = buildDualSettlements(buildContext);
            attachOriginalSettlements(dualSettlements, originalsByFact.get(fact.getCostFactKey()));
            settlements.addAll(dualSettlements);
            if (inbound) {
                addLineResult(lineResults, lineKey, fact, fifoAmount, amount, selectedCostMethod);
            }
        }
        // 2. 批量写成本层和成本池，任一 CAS 不成功则整个本地事务回滚。
        if (!newLayers.isEmpty()) {
            costLayerService.saveReceiptLayers(newLayers);
        }
        if (!layerChanges.isEmpty()) {
            costLayerService.consumeLayersByPlan(layerChanges);
        }
        if (!poolChanges.isEmpty()) {
            costPoolService.changeBalances(new ArrayList<>(poolChanges.values()));
        }
        List<WmsInventoryCostSettlement> saved = settlementService.saveDualSettlementGroups(settlements);
        log.info("统一库存成本结转完成，operationId={}，factCount={}，settlementCount={}", command.getOperationId(),
                facts.size(), saved.size());
        return buildResult(command, facts, saved, lineResults, amountByLine);
    }

    private void attachOriginalSettlements(List<WmsInventoryCostSettlement> settlements,
                                           List<WmsInventoryCostSettlement> originals) {
        if (originals == null || originals.size() != 2) {
            if (settlements.stream().anyMatch(item -> Objects.equals(item.getSettlementType(),
                    SETTLEMENT_REVERSE_INBOUND))) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            return;
        }
        for (WmsInventoryCostSettlement settlement : settlements) {
            WmsInventoryCostSettlement original = originals.stream()
                    .filter(item -> Objects.equals(item.getCostMethod(), settlement.getCostMethod()))
                    .findFirst().orElseThrow(() ->
                            new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID));
            settlement.setOriginalSettlementId(original.getId());
        }
    }

    /**
     * 按专项范围平均成本出库，并按数量比例更新 FIFO 层余额，保持层与成本池总量一致。
     * 层余额更新仅用于后续追溯和逆向，不代表本次按 FIFO 层顺序计价。
     */
    private void consumeSpecialAverageLayers(InventoryCostDimension dimension, CostActualFact fact,
                                             Map<Long, WmsInventoryCostLayer> layers,
                                             List<InventoryCostLayerChange> changes,
                                             List<InventoryCostLayerChange> factChanges) {
        List<WmsInventoryCostLayer> candidates = layers.values().stream()
                .filter(layer -> sameDimension(layer, dimension) && layer.getRemainingQty().signum() > 0)
                .toList();
        if (candidates.isEmpty()) {
            candidates = costLayerService.listConsumableLayers(dimension);
        }
        candidates.forEach(layer -> layers.putIfAbsent(layer.getId(), layer));
        candidates = candidates.stream().map(layer -> layers.get(layer.getId()))
                .filter(layer -> layer.getRemainingQty().signum() > 0).toList();
        BigDecimal totalQuantity = candidates.stream().map(WmsInventoryCostLayer::getRemainingQty)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (totalQuantity.compareTo(fact.getQuantity()) < 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
        }
        BigDecimal remaining = fact.getQuantity();
        for (int index = 0; index < candidates.size() && remaining.signum() > 0; index++) {
            WmsInventoryCostLayer layer = candidates.get(index);
            BigDecimal used = index == candidates.size() - 1
                    ? remaining
                    : fact.getQuantity().multiply(layer.getRemainingQty())
                    .divide(totalQuantity, SCALE, RoundingMode.HALF_UP).min(remaining);
            if (used.signum() <= 0) {
                continue;
            }
            // 整层清空直接取层全部剩余金额，避免 unit_cost 进位反乘使剩余金额变负（与 consumeFifo 同口径）
            BigDecimal amount = used.compareTo(layer.getRemainingQty()) == 0
                    ? layer.getRemainingAmount()
                    : used.multiply(layer.getUnitCost()).setScale(SCALE, RoundingMode.HALF_UP);
            addLayerChange(changes, factChanges, layer, used.negate(), amount.negate());
            remaining = remaining.subtract(used);
        }
        if (remaining.signum() > 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
        }
    }

    private CostSettlementResult settleRestoration(CostEventCommand command, List<CostActualFact> facts,
                                                   int settlementType) {
        int selectedCostMethod = selectedMethod(command);
        Map<String, List<WmsInventoryCostSettlement>> originalsByFact = null;
        List<WmsInventoryCostSettlement> previousRestorations = List.of();
        Map<String, BigDecimal> amountByLine = businessAmounts(command);
        if (settlementType == SETTLEMENT_REVERSE_OUTBOUND) {
            originalsByFact = findOriginalRestorationSettlements(facts);
            // 完整成功结果先按持久化双账回放，不能用包含自身或后来退货的预算重算历史金额。
            CostSettlementResult replay = existingReverseOutboundResult(command, facts, originalsByFact, selectedCostMethod);
            if (replay != null) {
                return replay;
            }
            List<Long> originalSettlementIds = originalsByFact.values().stream().flatMap(List::stream)
                    .map(WmsInventoryCostSettlement::getId).distinct().toList();
            previousRestorations = new ArrayList<>(restorationHistoryService.netRestorations(originalSettlementIds));
            amountByLine = deriveRestorationBusinessAmounts(command, facts, originalsByFact, previousRestorations);
        }
        Map<String, BigDecimal> amountByFact = allocateBusinessAmounts(command, facts, amountByLine);
        CostSettlementResult existingResult = findExistingResult(command, facts, amountByLine, selectedCostMethod);
        if (existingResult != null) {
            return existingResult;
        }
        if (originalsByFact == null) {
            originalsByFact = findOriginalRestorationSettlements(facts);
            List<Long> originalSettlementIds = originalsByFact.values().stream().flatMap(List::stream)
                    .map(WmsInventoryCostSettlement::getId).distinct().toList();
            previousRestorations = new ArrayList<>(restorationHistoryService.netRestorations(originalSettlementIds));
        }
        List<WmsInventoryCostSettlement> inverseSettlements = new ArrayList<>();
        Map<String, CostLineResult> results = new LinkedHashMap<>();
        Map<Long, InventoryCostLayerChange> layerChanges = new LinkedHashMap<>();
        Map<Long, InventoryCostPoolChange> poolChanges = new LinkedHashMap<>();
        // 逆向严格读取原双账结果：同仓还原恢复原 FIFO 层，跨仓退货在实际入库仓新建层，不建立返库新层的口径仅同仓适用。
        for (CostActualFact fact : facts) {
            List<WmsInventoryCostSettlement> originals = originalsByFact.get(fact.getCostFactKey());
            WmsInventoryCostSettlement fifo = originals.stream()
                    .filter(item -> Objects.equals(item.getCostMethod(), COST_METHOD_FIFO)).findFirst().orElseThrow();
            WmsInventoryCostSettlement mwam = originals.stream()
                    .filter(item -> Objects.equals(item.getCostMethod(), COST_METHOD_MWAM)).findFirst().orElseThrow();
            CostRestorationProgress progress = restorationProgress(fact, fifo, mwam, previousRestorations);
            CostRestorationContext restoration = new CostRestorationContext();
            restoration.setOriginalFifoSettlement(fifo);
            restoration.setFact(fact);
            restoration.setRatio(progress.getRatio());
            restoration.setFinalRestoration(progress.isFinalRestoration());
            restoration.setFifoAmount(progress.getFifoAmount());
            restoration.setMwamAmount(progress.getMwamAmount());
            restoration.setLayerChanges(layerChanges);
            restoration.setPoolChanges(poolChanges);
            restoration.setCommand(command);
            restoration.setFactLayerChanges(new ArrayList<>());
            restoration.setRestoredLayerQuantities(progress.getRestoredLayerQuantities());
            restoration.setRestoredLayerAmounts(progress.getRestoredLayerAmounts());
            // 跨仓退货（实际入库仓 ≠ 原出库结转仓）在实际入库仓落位；同仓与出库作废维持原层恢复口径
            boolean crossWarehouse = isCrossWarehouseReturn(settlementType, fact, fifo);
            if (crossWarehouse) {
                restoreToReturnWarehouseBalances(restoration, previousRestorations.stream()
                        .filter(item -> Objects.equals(item.getOriginalSettlementId(), fifo.getId())).toList());
            } else {
                restoreOriginalBalances(restoration);
            }
            InventoryCostDimension restoredDimension = restoreDimension(fact, fifo, crossWarehouse);
            CostSettlementBuildContext buildContext = new CostSettlementBuildContext();
            buildContext.setCommand(command);
            buildContext.setFact(fact);
            buildContext.setDimension(restoredDimension);
            buildContext.setSettlementType(settlementType);
            buildContext.setLineKey(resolveLineKey(command.getExpectedLines(), fact));
            buildContext.setFifoAmount(progress.getFifoAmount());
            buildContext.setMwamAmount(progress.getMwamAmount());
            buildContext.setBusinessAmount(amountByFact.get(fact.getCostFactKey()));
            buildContext.setResultPayload(crossWarehouse
                    ? crossWarehousePayload(restoration, mwam)
                    : JSON.toJSONString(Map.of("originalFifoSettlementId", fifo.getId(),
                    "originalMwamSettlementId", mwam.getId(), "fifoAmount", progress.getFifoAmount(),
                    "mwamAmount", progress.getMwamAmount(), "layerChanges", restoration.getFactLayerChanges())));
            buildContext.setCostPostingAt(LocalDateTime.now());
            buildContext.setSelectedCostMethod(selectedCostMethod);
            WmsInventoryCostSettlement fifoInverse = buildInverseSettlement(buildContext, fifo);
            WmsInventoryCostSettlement mwamInverse = buildInverseSettlement(buildContext, mwam);
            inverseSettlements.add(fifoInverse);
            inverseSettlements.add(mwamInverse);
            // TX-169：退货入库实物归属已转公共而原出库结转为专项维度时，还原量随即转移到公共维度，
            // 避免成本留在专项池与实物归属分裂（后续出库按公共维度报账错价或 44933 卡单）。
            if (settlementType == SETTLEMENT_RETURN_INBOUND && ownershipScopeTransferred(fact, fifo)) {
                transferRestoredScopeToPublic(restoration, restoredDimension, mwam, selectedCostMethod,
                        inverseSettlements);
                // 还原结转报文标记维度已转移：冲销回退（undoRestoration）按原层口径回退会把
                // 已净额回扣的原层扣成负数，须按受控调整口径处理，此处显式阻断
                JSONObject restoredPayload = JSON.parseObject(fifoInverse.getResultPayload());
                restoredPayload.put("scopeTransferred", true);
                String markedPayload = restoredPayload.toJSONString();
                fifoInverse.setResultPayload(markedPayload);
                mwamInverse.setResultPayload(markedPayload);
            }
            // 同一命令内若多个事实引用同一原结转，后续事实必须包含当前尚未落库的恢复进度。
            previousRestorations.add(fifoInverse);
            previousRestorations.add(mwamInverse);
            addLineResult(results, resolveLineKey(command.getExpectedLines(), fact), fact,
                    progress.getFifoAmount(), progress.getMwamAmount(), selectedCostMethod);
        }
        costLayerService.restoreLayersByPlan(new ArrayList<>(layerChanges.values()));
        costPoolService.changeBalances(new ArrayList<>(poolChanges.values()));
        List<WmsInventoryCostSettlement> saved = settlementService.saveDualSettlementGroups(inverseSettlements);
        return buildResult(command, facts, saved, results, amountByLine);
    }

    /**
     * 判断退货入库事实的实物归属是否已从专项转公共：原出库结转为专项维度、
     * 而 WMS 按实际入库归属回传公共维度（销售退货入库实收一律建公共归属）。
     *
     * @param fact 退货事实（成本维度取自 WMS 库存归属）
     * @param fifo 原出库 FIFO 结转
     * @return 归属已转公共时返回 true
     */
    private boolean ownershipScopeTransferred(CostActualFact fact, WmsInventoryCostSettlement fifo) {
        return Objects.equals(fifo.getCostScopeType(), COST_SCOPE_SPECIAL)
                && Objects.equals(fact.getCostScopeType(), COST_SCOPE_PUBLIC);
    }

    /**
     * 退货还原后把本事实还原量从专项还原维度转移到实际入库仓公共维度（TX-169）。
     *
     * <p>销售退货入库在 WMS 侧建立公共归属，原出库结转为专项维度时，还原成本若留在专项池，
     * 实物（公共）与成本（专项）维度分裂：后续按公共维度报账的出库结转轻则错价、重则公共池
     * 无余额 44933 卡单。转移口径与专项转公共归属变化结转一致：同仓还原增量直接从共享层变更
     * 净额回扣（原层保持消耗态）、跨仓还原的新建层整层清零，并按各源层还原量在公共维度新建
     * FIFO 层、专项/公共四池对倒，同时追加一对转移结转供对账追溯。</p>
     *
     * @param restoration       还原上下文（层/池计划与本事实层明细已填充）
     * @param restoredDimension 专项还原维度
     * @param originalMwam      原出库 MWAM 结转（转移结转引用）
     * @param selectedCostMethod 当前选中成本方法
     * @param settlements       结转收集列表（转移对追加在还原对之后，保持成对连续）
     */
    private void transferRestoredScopeToPublic(CostRestorationContext restoration,
                                               InventoryCostDimension restoredDimension,
                                               WmsInventoryCostSettlement originalMwam,
                                               int selectedCostMethod,
                                               List<WmsInventoryCostSettlement> settlements) {
        CostActualFact fact = restoration.getFact();
        CostEventCommand command = restoration.getCommand();
        // 1. 汇总本事实各源层的还原增量：跨仓取源层还原报文，同仓取本事实层变化净增。
        List<Map<String, Object>> transfers = restoration.getSourceLayerRestores() == null
                ? sameWarehouseLayerTransfers(restoration.getFactLayerChanges())
                : restoration.getSourceLayerRestores();
        if (transfers.isEmpty()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        // 2. 专项维度层回扣/清零：同仓在共享层计划上净额回扣（还原量实际不再落到原层），
        //    跨仓对已落库新建层补整层清零计划（层行保留为零余额追溯记录）。
        for (Map<String, Object> transfer : transfers) {
            Long layerId = transfer.get("restoredLayerId") instanceof Long newLayerId
                    ? newLayerId : (Long) transfer.get("layerId");
            BigDecimal quantity = (BigDecimal) transfer.get("quantity");
            BigDecimal amount = (BigDecimal) transfer.get("amount");
            if (layerId == null || quantity == null || amount == null || quantity.signum() <= 0) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            InventoryCostLayerChange plan = restoration.getLayerChanges().computeIfAbsent(layerId, ignored -> {
                InventoryCostLayerChange item = new InventoryCostLayerChange();
                item.setLayerId(layerId);
                // 跨仓取 restoredLayerId 指向的新建层（刚落库：version=0、status=ACTIVE、剩余量即还原量）；
                // 同仓沿用原源层 ID，其共享计划在同仓还原阶段必已存在，不会走到本分支
                item.setOldQuantity(quantity);
                item.setOldAmount(amount);
                item.setOldStatus(0);
                item.setOldVersion(0L);
                item.setNewQuantity(quantity);
                item.setNewAmount(amount);
                return item;
            });
            plan.setNewQuantity(plan.getNewQuantity().subtract(quantity));
            plan.setNewAmount(plan.getNewAmount().subtract(amount));
            if (plan.getNewQuantity().signum() < 0 || plan.getNewAmount().signum() < 0) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
            }
            plan.setNewStatus(plan.getNewQuantity().signum() == 0 ? 1 : 0);
        }
        // 3. 公共维度按各源层还原量新建 FIFO 层，沿用原入库/批次追溯与生效时间；
        //    来源键加 PUBLIC 后缀，避免与跨仓还原刚建的专项层撞键。
        List<WmsInventoryCostLayer> publicLayers = new ArrayList<>();
        for (Map<String, Object> transfer : transfers) {
            WmsInventoryCostLayer publicLayer = buildReturnReceiptLayer(restoration.getOriginalFifoSettlement(),
                    fact, command, (Long) transfer.get("layerId"),
                    (BigDecimal) transfer.get("quantity"), (BigDecimal) transfer.get("amount"));
            publicLayer.setCostScopeType(COST_SCOPE_PUBLIC);
            publicLayer.setRelatedOrderType(0);
            publicLayer.setRelatedOrderId(0L);
            publicLayer.setRelatedOrderLineId(0L);
            publicLayer.setSourceKey(publicLayer.getSourceKey() + ":PUBLIC");
            publicLayers.add(publicLayer);
        }
        List<WmsInventoryCostLayer> savedPublicLayers = costLayerService.saveReceiptLayers(publicLayers);
        // 4. 专项双池出、公共双池进：与还原记账反向对倒，专项池净额回到还原前，公共池承接成本。
        InventoryCostDimension publicDimension = new InventoryCostDimension(restoredDimension.pdId(),
                restoredDimension.skuPdId(), restoredDimension.warehouseType(), COST_SCOPE_PUBLIC, 0, 0L, 0L);
        transferPoolBalances(restoration, restoredDimension, fact.getQuantity().negate(),
                restoration.getFifoAmount().negate(), restoration.getMwamAmount().negate());
        transferPoolBalances(restoration, publicDimension, fact.getQuantity(),
                restoration.getFifoAmount(), restoration.getMwamAmount());
        // 5. 追加一对转移结转（FIFO/MWAM），结转键与还原结转区分，报文携带源层与公共层映射。
        CostSettlementBuildContext transferContext = new CostSettlementBuildContext();
        transferContext.setCommand(command);
        transferContext.setFact(fact);
        transferContext.setDimension(restoredDimension);
        transferContext.setSettlementType(SETTLEMENT_OWNERSHIP_TRANSFER);
        transferContext.setLineKey(resolveLineKey(command.getExpectedLines(), fact));
        transferContext.setFifoAmount(restoration.getFifoAmount());
        transferContext.setMwamAmount(restoration.getMwamAmount());
        transferContext.setBusinessAmount(BigDecimal.ZERO);
        transferContext.setResultPayload(scopeTransferPayload(restoredDimension, publicDimension,
                transfers, savedPublicLayers));
        transferContext.setCostPostingAt(LocalDateTime.now());
        transferContext.setSelectedCostMethod(selectedCostMethod);
        List<WmsInventoryCostSettlement> transferSettlements = buildDualSettlements(transferContext);
        // 转移结转键直接用全局唯一的 WMS 事实键（前缀区分）：还原结转键本身已贴近 varchar(128) 上限，
        // 再拼操作号后缀会确定性超长截断（与专项转公共转移结转同教训）
        for (int index = 0; index < transferSettlements.size(); index++) {
            WmsInventoryCostSettlement item = transferSettlements.get(index);
            item.setSettlementOrderKey("SCOPETRF:" + fact.getCostFactKey());
            item.setCostFactKey("RETURN_SCOPE_TRANSFER:" + fact.getCostFactKey());
            // 转移结转引用原出库结转，保持与还原结转相同的追溯链
            item.setOriginalSettlementId(Objects.equals(item.getCostMethod(), COST_METHOD_FIFO)
                    ? restoration.getOriginalFifoSettlement().getId()
                    : originalMwam.getId());
        }
        settlements.addAll(transferSettlements);
    }

    /**
     * 汇总同仓还原在本事实中各源层的净增量，跳过比例进位后增量为零的层。
     *
     * @param factLayerChanges 本事实层变化明细（同仓还原引用原出库源层 ID）
     * @return 源层 ID 到还原数量、金额的映射列表
     */
    private List<Map<String, Object>> sameWarehouseLayerTransfers(List<InventoryCostLayerChange> factLayerChanges) {
        List<Map<String, Object>> transfers = new ArrayList<>();
        for (InventoryCostLayerChange change : factLayerChanges) {
            BigDecimal quantity = change.getNewQuantity().subtract(change.getOldQuantity());
            if (quantity.signum() <= 0) {
                continue;
            }
            Map<String, Object> transfer = new LinkedHashMap<>();
            transfer.put("layerId", change.getLayerId());
            transfer.put("quantity", quantity);
            transfer.put("amount", change.getNewAmount().subtract(change.getOldAmount()));
            transfers.add(transfer);
        }
        return transfers;
    }

    /**
     * 按维度对倒转移双成本池余额，汇入共享池变更计划。
     *
     * @param restoration   还原上下文（池计划已填充）
     * @param dimension     目标成本维度
     * @param quantityDelta 数量变化量（转出为负、转入为正）
     * @param fifoAmount    FIFO 金额变化量
     * @param mwamAmount    MWAM 金额变化量
     */
    private void transferPoolBalances(CostRestorationContext restoration, InventoryCostDimension dimension,
                                      BigDecimal quantityDelta, BigDecimal fifoAmount, BigDecimal mwamAmount) {
        List<WmsInventoryCostPool> dualPools = costPoolService.findOrInitializeDualPools(dimension,
                restoration.getCommand().getCurrency());
        WmsInventoryCostPool mwamPool = dualPools.stream()
                .filter(item -> Objects.equals(item.getCostMethod(), COST_METHOD_MWAM)).findFirst()
                .orElseThrow(() -> new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID));
        WmsInventoryCostPool fifoPool = dualPools.stream()
                .filter(item -> Objects.equals(item.getCostMethod(), COST_METHOD_FIFO)).findFirst()
                .orElseThrow(() -> new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID));
        addPoolChange(restoration.getPoolChanges(), fifoPool, quantityDelta, fifoAmount,
                restoration.getCommand().getOperationId());
        addPoolChange(restoration.getPoolChanges(), mwamPool, quantityDelta, mwamAmount,
                restoration.getCommand().getOperationId());
    }

    /**
     * 构造维度转移结转报文：记录源/目标维度与各源层到公共层的映射。
     *
     * @param sourceDimension 专项还原维度
     * @param targetDimension 公共承接维度
     * @param transfers       各源层转移量
     * @param publicLayers    已落库的公共层
     * @return 结转报文 JSON
     */
    private String scopeTransferPayload(InventoryCostDimension sourceDimension,
                                        InventoryCostDimension targetDimension,
                                        List<Map<String, Object>> transfers,
                                        List<WmsInventoryCostLayer> publicLayers) {
        List<Map<String, Object>> layerMappings = new ArrayList<>();
        for (int index = 0; index < transfers.size(); index++) {
            Map<String, Object> mapping = new LinkedHashMap<>();
            mapping.put("sourceLayerId", transfers.get(index).get("layerId"));
            // 跨仓转移被整层清零的专项新建层主键，同仓报文无此键
            if (transfers.get(index).get("restoredLayerId") != null) {
                mapping.put("restoredLayerId", transfers.get(index).get("restoredLayerId"));
            }
            mapping.put("quantity", transfers.get(index).get("quantity"));
            mapping.put("amount", transfers.get(index).get("amount"));
            mapping.put("publicLayerId", publicLayers.get(index).getId());
            layerMappings.add(mapping);
        }
        JSONObject payload = new JSONObject();
        payload.put("scopeTransfer", true);
        payload.put("sourceCostScopeType", sourceDimension.costScopeType());
        payload.put("sourceRelatedOrderType", sourceDimension.relatedOrderType());
        payload.put("sourceRelatedOrderId", sourceDimension.relatedOrderId());
        payload.put("sourceRelatedOrderLineId", sourceDimension.relatedOrderLineId());
        payload.put("targetCostScopeType", targetDimension.costScopeType());
        payload.put("layerTransfers", layerMappings);
        return payload.toJSONString();
    }

    private CostRestorationProgress restorationProgress(CostActualFact fact,
                                                        WmsInventoryCostSettlement fifo,
                                                        WmsInventoryCostSettlement mwam,
                                                        List<WmsInventoryCostSettlement> previous) {
        if (!decimalEquals(fifo.getQuantity(), mwam.getQuantity()) || fifo.getQuantity().signum() <= 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        List<WmsInventoryCostSettlement> previousFifo = previous.stream()
                .filter(item -> Objects.equals(item.getOriginalSettlementId(), fifo.getId())).toList();
        List<WmsInventoryCostSettlement> previousMwam = previous.stream()
                .filter(item -> Objects.equals(item.getOriginalSettlementId(), mwam.getId())).toList();
        BigDecimal restoredFifoQty = sumSettlementQuantity(previousFifo);
        BigDecimal restoredMwamQty = sumSettlementQuantity(previousMwam);
        BigDecimal restoredQuantity = restoredFifoQty.add(fact.getQuantity());
        if (!decimalEquals(restoredFifoQty, restoredMwamQty)
                || restoredQuantity.compareTo(fifo.getQuantity()) > 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        boolean finalRestoration = restoredQuantity.compareTo(fifo.getQuantity()) == 0;
        CostRestorationProgress progress = new CostRestorationProgress();
        progress.setRatio(fact.getQuantity().divide(fifo.getQuantity(), SCALE, RoundingMode.HALF_UP));
        progress.setFinalRestoration(finalRestoration);
        progress.setFifoAmount(restorationAmount(fifo, previousFifo, fact.getQuantity(), finalRestoration));
        progress.setMwamAmount(restorationAmount(mwam, previousMwam, fact.getQuantity(), finalRestoration));
        // 同仓层增量与跨仓 sourceLayerRestores 共用原消费预算；跨仓新层不冒充原出库源层。
        List<InventoryCostLayerConsumption> originalConsumptions = consumptionEvidenceService.read(fifo);
        progress.setRestoredLayerQuantities(restoredSourceLayerValues(previousFifo, originalConsumptions, true));
        progress.setRestoredLayerAmounts(restoredSourceLayerValues(previousFifo, originalConsumptions, false));
        return progress;
    }

    private BigDecimal sumSettlementQuantity(List<WmsInventoryCostSettlement> settlements) {
        return settlements.stream().map(WmsInventoryCostSettlement::getQuantity)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal restorationAmount(WmsInventoryCostSettlement original,
                                         List<WmsInventoryCostSettlement> previous,
                                         BigDecimal quantity, boolean finalRestoration) {
        return restorationAmount(original.getInventoryCostAmount(), original.getQuantity(), previous,
                quantity, finalRestoration);
    }

    private BigDecimal restorationAmount(BigDecimal originalAmount, BigDecimal originalQuantity,
                                         List<WmsInventoryCostSettlement> previous,
                                         BigDecimal quantity, boolean finalRestoration) {
        BigDecimal restoredAmount = previous.stream().map(WmsInventoryCostSettlement::getInventoryCostAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal amount = finalRestoration ? originalAmount.subtract(restoredAmount)
                : originalAmount.multiply(quantity).divide(originalQuantity, SCALE, RoundingMode.HALF_UP);
        if (amount.signum() < 0 || restoredAmount.add(amount).compareTo(originalAmount) > 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        return amount;
    }

    private Map<String, BigDecimal> deriveRestorationBusinessAmounts(
            CostEventCommand command, List<CostActualFact> facts,
            Map<String, List<WmsInventoryCostSettlement>> originalsByFact,
            List<WmsInventoryCostSettlement> previousRestorations) {
        Map<String, BigDecimal> amounts = new LinkedHashMap<>();
        List<WmsInventoryCostSettlement> restorationHistory = new ArrayList<>(previousRestorations);
        for (CostActualFact fact : facts) {
            WmsInventoryCostSettlement fifo = originalsByFact.get(fact.getCostFactKey()).stream()
                    .filter(item -> Objects.equals(item.getCostMethod(), COST_METHOD_FIFO)).findFirst().orElseThrow();
            List<WmsInventoryCostSettlement> previous = restorationHistory.stream()
                    .filter(item -> Objects.equals(item.getOriginalSettlementId(), fifo.getId())).toList();
            BigDecimal previousQuantity = sumSettlementQuantity(previous);
            BigDecimal cumulativeQuantity = previousQuantity.add(fact.getQuantity());
            if (cumulativeQuantity.compareTo(fifo.getQuantity()) > 0) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            BigDecimal amount = restorationBusinessAmount(fifo, previous, fact.getQuantity(),
                    cumulativeQuantity.compareTo(fifo.getQuantity()) == 0);
            amounts.merge(resolveLineKey(command.getExpectedLines(), fact), amount, BigDecimal::add);
            WmsInventoryCostSettlement planned = new WmsInventoryCostSettlement();
            planned.setOriginalSettlementId(fifo.getId());
            planned.setQuantity(fact.getQuantity());
            planned.setOriginalBusinessAmount(amount);
            restorationHistory.add(planned);
        }
        return amounts;
    }

    /**
     * 校验既有逆向双账与原账引用，回放当次固化业务金额，不改变层、池或历史预算。
     */
    private CostSettlementResult existingReverseOutboundResult(CostEventCommand command, List<CostActualFact> facts,
                                                               Map<String, List<WmsInventoryCostSettlement>> originalsByFact,
                                                               int selectedCostMethod) {
        List<String> keys = facts.stream().flatMap(f -> settlementService.settlementOrderKeyCandidates(
                        command.getOperationId(), f.getCostFactKey()).stream())
                .distinct().toList();
        List<WmsInventoryCostSettlement> existing = settlementService.findCurrentByOrderKeys(keys);
        if (existing.isEmpty()) {
            return null;
        }
        if (existing.size() != facts.size() * 2) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        Map<String, List<WmsInventoryCostSettlement>> byKey = existing.stream()
                .collect(Collectors.groupingBy(WmsInventoryCostSettlement::getSettlementOrderKey));
        Map<String, BigDecimal> amounts = new LinkedHashMap<>();
        Map<String, CostLineResult> results = new LinkedHashMap<>();
        for (CostActualFact fact : facts) {
            List<WmsInventoryCostSettlement> pair = findExistingPair(command, fact, byKey);
            List<WmsInventoryCostSettlement> originals = originalsByFact.get(fact.getCostFactKey());
            if (pair == null || pair.size() != 2 || pair.stream().map(WmsInventoryCostSettlement::getCostMethod).distinct().count() != 2
                    || pair.stream().anyMatch(current -> !List.of(COST_METHOD_FIFO, COST_METHOD_MWAM).contains(current.getCostMethod())
                    || !Objects.equals(current.getSelectedFlag(), current.getCostMethod() == selectedCostMethod ? 1 : 0)
                    || !Objects.equals(current.getSettlementType(), SETTLEMENT_REVERSE_OUTBOUND)
                    || !Objects.equals(current.getInventoryFactDigest(), digest(fact))
                    || !decimalEquals(current.getQuantity(), fact.getQuantity()) || current.getInventoryCostAmount() == null
                    || current.getInventoryCostAmount().signum() < 0 || current.getOriginalBusinessAmount() == null
                    || current.getOriginalBusinessAmount().signum() < 0
                    || !decimalEquals(current.getOriginalBusinessAmount(), pair.get(0).getOriginalBusinessAmount())
                    || originals.stream().noneMatch(original -> Objects.equals(current.getOriginalSettlementId(), original.getId())
                    && Objects.equals(current.getCostMethod(), original.getCostMethod())))) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            String lineKey = resolveLineKey(command.getExpectedLines(), fact);
            amounts.merge(lineKey, pair.get(0).getOriginalBusinessAmount(), BigDecimal::add);
            BigDecimal fifoAmount = pair.stream().filter(item -> Objects.equals(item.getCostMethod(), COST_METHOD_FIFO))
                    .map(WmsInventoryCostSettlement::getInventoryCostAmount).findFirst().orElseThrow();
            BigDecimal mwamAmount = pair.stream().filter(item -> Objects.equals(item.getCostMethod(), COST_METHOD_MWAM))
                    .map(WmsInventoryCostSettlement::getInventoryCostAmount).findFirst().orElseThrow();
            // 当次每事实金额直接取已存账，不按同一业务行总额再次分摊，避免重试改变历史分摊尾差。
            addLineResult(results, lineKey, fact, fifoAmount, mwamAmount, selectedCostMethod);
        }
        log.info("在线出库冲销成本幂等命中，operationId={}，settlementCount={}", command.getOperationId(), existing.size());
        return buildResult(command, facts, existing, results, amounts);
    }

    private BigDecimal restorationBusinessAmount(WmsInventoryCostSettlement original,
                                                 List<WmsInventoryCostSettlement> previous,
                                                 BigDecimal quantity, boolean finalRestoration) {
        BigDecimal restoredAmount = previous.stream()
                .map(item -> Objects.requireNonNullElse(item.getOriginalBusinessAmount(), BigDecimal.ZERO))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal originalAmount = Objects.requireNonNullElse(original.getOriginalBusinessAmount(), BigDecimal.ZERO);
        BigDecimal amount = finalRestoration ? originalAmount.subtract(restoredAmount)
                : originalAmount.multiply(quantity).divide(original.getQuantity(), SCALE, RoundingMode.HALF_UP);
        if (amount.signum() < 0 || restoredAmount.add(amount).compareTo(originalAmount) > 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        return amount;
    }

    /**
     * 按原出库源层汇总此前同仓还原的数量或金额：只统计源层的层变化，
     * 跨仓还原报文里的新建层（不属于原出库源层）不占用同仓还原预算。
     */
    private Map<Long, BigDecimal> restoredLayerValues(List<WmsInventoryCostSettlement> previous,
                                                      List<InventoryCostLayerConsumption> originalConsumptions,
                                                      boolean quantity) {
        Set<Long> sourceLayerIds = originalConsumptions.stream().map(InventoryCostLayerConsumption::layerId)
                .collect(Collectors.toSet());
        Map<Long, BigDecimal> values = new LinkedHashMap<>();
        for (WmsInventoryCostSettlement settlement : previous) {
            JSONObject payload = JSON.parseObject(settlement.getResultPayload());
            List<InventoryCostLayerChange> changes = payload.getJSONArray("layerChanges") == null
                    ? List.of() : payload.getJSONArray("layerChanges").toJavaList(InventoryCostLayerChange.class);
            for (InventoryCostLayerChange change : changes) {
                if (change.getLayerId() == null || !sourceLayerIds.contains(change.getLayerId())) {
                    continue;
                }
                BigDecimal delta = quantity ? change.getNewQuantity().subtract(change.getOldQuantity())
                        : change.getNewAmount().subtract(change.getOldAmount());
                if (delta.signum() < 0) {
                    throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
                }
                values.merge(change.getLayerId(), delta, BigDecimal::add);
            }
        }
        return values;
    }

    private CostSettlementResult findExistingResult(CostEventCommand command, List<CostActualFact> facts,
                                                     Map<String, BigDecimal> businessAmounts,
                                                     int selectedCostMethod) {
        Map<String, BigDecimal> amountByFact = allocateBusinessAmounts(command, facts, businessAmounts);
        List<String> keys = facts.stream().flatMap(fact -> settlementService.settlementOrderKeyCandidates(
                        command.getOperationId(), fact.getCostFactKey()).stream())
                .distinct().toList();
        List<WmsInventoryCostSettlement> existing = settlementService.findCurrentByOrderKeys(keys);
        if (existing.isEmpty()) {
            return null;
        }
        if (existing.size() != facts.size() * 2) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        Map<String, List<WmsInventoryCostSettlement>> byKey = existing.stream()
                .collect(Collectors.groupingBy(WmsInventoryCostSettlement::getSettlementOrderKey));
        Map<String, CostLineResult> lineResults = new LinkedHashMap<>();
        for (CostActualFact fact : facts) {
            List<WmsInventoryCostSettlement> pair = findExistingPair(command, fact, byKey);
            if (pair == null || pair.size() != 2 || pair.stream()
                    .anyMatch(item -> !Objects.equals(item.getInventoryFactDigest(), digest(fact))
                            || !decimalEquals(item.getQuantity(), fact.getQuantity())
                            || !validExistingBusinessAmount(item, pair,
                            amountByFact.get(fact.getCostFactKey())))) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            BigDecimal fifoAmount = pair.stream().filter(item -> item.getCostMethod() == COST_METHOD_FIFO)
                    .map(WmsInventoryCostSettlement::getInventoryCostAmount).findFirst().orElseThrow();
            BigDecimal mwamAmount = pair.stream().filter(item -> item.getCostMethod() == COST_METHOD_MWAM)
                    .map(WmsInventoryCostSettlement::getInventoryCostAmount).findFirst().orElseThrow();
            addLineResult(lineResults, resolveLineKey(command.getExpectedLines(), fact), fact,
                    fifoAmount, mwamAmount, selectedCostMethod);
        }
        log.info("统一库存成本结转幂等命中，operationId={}，settlementCount={}", command.getOperationId(),
                existing.size());
        return buildResult(command, facts, existing, lineResults, businessAmounts);
    }

    private boolean validExistingBusinessAmount(WmsInventoryCostSettlement current,
                                                List<WmsInventoryCostSettlement> pair,
                                                BigDecimal requestedAmount) {
        if (decimalEquals(current.getOriginalBusinessAmount(), requestedAmount)) {
            return true;
        }
        return pair.stream().filter(item -> Objects.equals(item.getSelectedFlag(), 1))
                .anyMatch(item -> decimalEquals(item.getInventoryCostAmount(), requestedAmount));
    }

    private List<WmsInventoryCostSettlement> findExistingPair(CostEventCommand command, CostActualFact fact,
                                                               Map<String, List<WmsInventoryCostSettlement>> byKey) {
        return settlementService.settlementOrderKeyCandidates(command.getOperationId(), fact.getCostFactKey())
                .stream().map(byKey::get).filter(Objects::nonNull).findFirst().orElse(null);
    }

    private boolean isZeroCostOutbound(CostEventCommand command, CostActualFact fact, boolean inbound) {
        return !inbound && Boolean.TRUE.equals(command.getPublicOnly())
                && !Objects.equals(fact.getWarehouseType(), WarehouseTypeEnum.STANDARD.getValue());
    }

    private List<WmsInventoryCostPool> loadDualPools(InventoryCostDimension dimension, String currency,
                                                     boolean existingOnly) {
        if (!existingOnly) {
            return costPoolService.findOrInitializeDualPools(dimension, currency);
        }
        WmsInventoryCostPool mwamPool = costPoolService.findByDimension(dimension, COST_METHOD_MWAM);
        WmsInventoryCostPool fifoPool = costPoolService.findByDimension(dimension, COST_METHOD_FIFO);
        if (mwamPool == null || fifoPool == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID);
        }
        return List.of(mwamPool, fifoPool);
    }

    private void validateZeroCostPools(WmsInventoryCostPool fifoPool, WmsInventoryCostPool mwamPool,
                                       BigDecimal quantity) {
        if (fifoPool.getCostedQty().compareTo(quantity) < 0 || mwamPool.getCostedQty().compareTo(quantity) < 0
                || fifoPool.getTotalAmount().signum() != 0 || mwamPool.getTotalAmount().signum() != 0
                || Objects.requireNonNullElse(mwamPool.getAverageUnitCost(), BigDecimal.ZERO).signum() != 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
        }
    }

    private BigDecimal consumeZeroCostFifo(InventoryCostDimension dimension, CostActualFact fact,
                                           Map<Long, WmsInventoryCostLayer> layers,
                                           List<InventoryCostLayerChange> changes,
                                           List<InventoryCostLayerChange> factChanges) {
        List<WmsInventoryCostLayer> candidates = publicFifoCandidates(dimension, layers);
        candidates.forEach(layer -> layers.putIfAbsent(layer.getId(), layer));
        BigDecimal remaining = fact.getQuantity();
        for (WmsInventoryCostLayer candidate : candidates) {
            WmsInventoryCostLayer layer = layers.get(candidate.getId());
            if (remaining.signum() <= 0) {
                break;
            }
            if (layer.getUnitCost() == null || layer.getRemainingAmount() == null
                    || layer.getUnitCost().signum() != 0 || layer.getRemainingAmount().signum() != 0) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
            }
            BigDecimal used = remaining.min(layer.getRemainingQty());
            addLayerChange(changes, factChanges, layer, used.negate(), BigDecimal.ZERO);
            remaining = remaining.subtract(used);
        }
        if (remaining.signum() > 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
        }
        return BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);
    }

    private boolean decimalEquals(BigDecimal left, BigDecimal right) {
        return left == null ? right == null : right != null && left.compareTo(right) == 0;
    }

    private void restoreOriginalBalances(CostRestorationContext context) {
        WmsInventoryCostSettlement fifo = context.getOriginalFifoSettlement();
        CostActualFact fact = context.getFact();
        List<InventoryCostLayerConsumption> originalConsumptions = consumptionEvidenceService.read(fifo);
        Set<Long> originalLayerIds = originalConsumptions.stream().map(InventoryCostLayerConsumption::layerId)
                .collect(Collectors.toSet());
        if (!originalLayerIds.containsAll(context.getRestoredLayerQuantities().keySet())
                || !originalLayerIds.containsAll(context.getRestoredLayerAmounts().keySet())) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        Map<Long, WmsInventoryCostLayer> currentLayers = costLayerService.findCurrentLayers(originalConsumptions.stream()
                        .map(InventoryCostLayerConsumption::layerId).toList()).stream()
                .collect(Collectors.toMap(WmsInventoryCostLayer::getId, item -> item));
        for (InventoryCostLayerConsumption original : originalConsumptions) {
            WmsInventoryCostLayer current = currentLayers.get(original.layerId());
            if (current == null) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
            }
            InventoryCostLayerChange change = context.getLayerChanges().computeIfAbsent(current.getId(), ignored -> {
                InventoryCostLayerChange item = new InventoryCostLayerChange();
                item.setLayerId(current.getId());
                item.setOldQuantity(current.getRemainingQty());
                item.setOldAmount(current.getRemainingAmount());
                item.setOldStatus(current.getStatus());
                item.setOldVersion(Objects.requireNonNullElse(current.getVersion(), 0L));
                item.setNewQuantity(current.getRemainingQty());
                item.setNewAmount(current.getRemainingAmount());
                return item;
            });
            BigDecimal restoreQty = restorationLayerValue(
                    original.quantity(),
                    context.getRestoredLayerQuantities().getOrDefault(original.layerId(), BigDecimal.ZERO),
                    context);
            BigDecimal restoreAmount = restorationLayerValue(
                    original.amount(),
                    context.getRestoredLayerAmounts().getOrDefault(original.layerId(), BigDecimal.ZERO),
                    context);
            BigDecimal beforeQuantity = change.getNewQuantity();
            BigDecimal beforeAmount = change.getNewAmount();
            change.setNewQuantity(change.getNewQuantity().add(restoreQty));
            change.setNewAmount(change.getNewAmount().add(restoreAmount));
            change.setNewStatus(0);
            current.setRemainingQty(change.getNewQuantity());
            current.setRemainingAmount(change.getNewAmount());
            InventoryCostLayerChange factChange = new InventoryCostLayerChange();
            factChange.setLayerId(current.getId());
            factChange.setOldQuantity(beforeQuantity);
            factChange.setOldAmount(beforeAmount);
            factChange.setOldStatus(beforeQuantity.signum() == 0 ? 1 : 0);
            factChange.setOldVersion(Objects.requireNonNullElse(current.getVersion(), 0L));
            factChange.setNewQuantity(change.getNewQuantity());
            factChange.setNewAmount(change.getNewAmount());
            factChange.setNewStatus(0);
            context.getFactLayerChanges().add(factChange);
        }
        verifyCostAmount(context.getFifoAmount(), context.getFactLayerChanges().stream()
                .map(change -> change.getNewAmount().subtract(change.getOldAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        InventoryCostDimension dimension = new InventoryCostDimension(fifo.getPdId(), fifo.getSkuPdId(),
                fifo.getWarehouseType(), fifo.getCostScopeType(), fifo.getRelatedOrderType(),
                fifo.getRelatedOrderId(), fifo.getRelatedOrderLineId());
        List<WmsInventoryCostPool> dualPools = costPoolService.findOrInitializeDualPools(dimension,
                context.getCommand().getCurrency());
        WmsInventoryCostPool mwamPool = dualPools.stream()
                .filter(item -> item.getCostMethod() == COST_METHOD_MWAM).findFirst()
                .orElseThrow(() -> new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID));
        WmsInventoryCostPool fifoPool = dualPools.stream()
                .filter(item -> item.getCostMethod() == COST_METHOD_FIFO).findFirst()
                .orElseThrow(() -> new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID));
        addPoolChange(context.getPoolChanges(), mwamPool, fact.getQuantity(), context.getMwamAmount(),
                context.getCommand().getOperationId());
        addPoolChange(context.getPoolChanges(), fifoPool, fact.getQuantity(), context.getFifoAmount(),
                context.getCommand().getOperationId());
    }

    /**
     * 判断退货还原是否跨仓：仅销售退货入库允许，退货事实的实际入库仓与原出库结转仓不一致时成立。
     *
     * <p>出库作废（REVERSE_OUTBOUND）的货物物理回原出库仓，维度天然一致，不进入跨仓落位。</p>
     *
     * @param settlementType 还原结转类型
     * @param fact           退货或冲销事实
     * @param fifo           原出库 FIFO 结转
     * @return 跨仓还原时返回 true
     */
    private boolean isCrossWarehouseReturn(int settlementType, CostActualFact fact,
                                           WmsInventoryCostSettlement fifo) {
        return settlementType == SETTLEMENT_RETURN_INBOUND
                && !Objects.equals(fact.getWarehouseType(), fifo.getWarehouseType());
    }

    /**
     * 还原结转维度：跨仓退货落位实际入库仓，订单归属沿用原出库结转，保证成本跟随原销售订单。
     *
     * @param fact           退货或冲销事实
     * @param fifo           原出库 FIFO 结转
     * @param crossWarehouse 是否跨仓还原
     * @return 还原结转维度
     */
    private InventoryCostDimension restoreDimension(CostActualFact fact, WmsInventoryCostSettlement fifo,
                                                    boolean crossWarehouse) {
        return new InventoryCostDimension(fifo.getPdId(), fifo.getSkuPdId(),
                crossWarehouse ? fact.getWarehouseType() : fifo.getWarehouseType(),
                fifo.getCostScopeType(), fifo.getRelatedOrderType(),
                fifo.getRelatedOrderId(), fifo.getRelatedOrderLineId());
    }

    /**
     * 跨仓退货按实际入库仓落位：在实际入库仓按原出库各源层单位成本新建 FIFO 层并计入同维度成本池，
     * 原出库仓的层保持已消耗状态不再回加。
     *
     * <p>金额口径不变：仍按原出库结转按比例还原，末次还原用原结转金额扣减历史还原量兜底尾差。
     * 原出库各源层的还原预算按源层累计（同仓还原取层变化报文、跨仓还原取 sourceLayerRestores 报文），
     * 保证同一原出库的多次部分退货合计不超过原出库消耗量。</p>
     *
     * @param context              还原上下文（比例、金额、末次标记已填充）
     * @param previousRestorations 同一原出库此前的还原结转（同仓与跨仓口径混合）
     */
    private void restoreToReturnWarehouseBalances(CostRestorationContext context,
                                                  List<WmsInventoryCostSettlement> previousRestorations) {
        WmsInventoryCostSettlement fifo = context.getOriginalFifoSettlement();
        CostActualFact fact = context.getFact();
        CostEventCommand command = context.getCommand();
        List<InventoryCostLayerConsumption> originalConsumptions = consumptionEvidenceService.read(fifo);
        Map<Long, BigDecimal> restoredQuantityByLayer =
                restoredSourceLayerValues(previousRestorations, originalConsumptions, true);
        Map<Long, BigDecimal> restoredAmountByLayer =
                restoredSourceLayerValues(previousRestorations, originalConsumptions, false);
        List<WmsInventoryCostLayer> layers = new ArrayList<>();
        List<Map<String, Object>> sourceRestores = new ArrayList<>();
        for (InventoryCostLayerConsumption original : originalConsumptions) {
            BigDecimal consumedQuantity = original.quantity();
            BigDecimal consumedAmount = original.amount();
            BigDecimal restoreQuantity = restorationLayerValue(consumedQuantity,
                    restoredQuantityByLayer.getOrDefault(original.layerId(), BigDecimal.ZERO), context);
            BigDecimal restoreAmount = restorationLayerValue(consumedAmount,
                    restoredAmountByLayer.getOrDefault(original.layerId(), BigDecimal.ZERO), context);
            if (restoreQuantity.signum() == 0 && restoreAmount.signum() == 0) {
                continue;
            }
            layers.add(buildReturnReceiptLayer(fifo, fact, command, original.layerId(),
                    restoreQuantity, restoreAmount));
            Map<String, Object> sourceRestore = new LinkedHashMap<>();
            sourceRestore.put("layerId", original.layerId());
            sourceRestore.put("quantity", restoreQuantity);
            sourceRestore.put("amount", restoreAmount);
            sourceRestores.add(sourceRestore);
        }
        if (layers.isEmpty()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        verifyCostAmount(context.getFifoAmount(), layers.stream().map(WmsInventoryCostLayer::getRemainingAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        context.setSourceLayerRestores(sourceRestores);
        // 先落库取得层主键，再回填结转报文的层变化，退货入库作废按层主键扣减新建层
        List<WmsInventoryCostLayer> savedLayers = costLayerService.saveReceiptLayers(layers);
        // 跨仓转移清零的目标是刚落库的专项新层：回填新建层主键供转移步骤生成 CAS 计划；
        // layerId 保持原出库源层语义不变（部分还原预算 restoredSourceLayerValues 按它累计），
        // 若沿用源层 ID 清零，源层保持消耗态（剩余0/已消耗/版本≥1），按新层口径 CAS 永不匹配恒 44934
        Map<String, Long> savedLayerIdBySourceKey = savedLayers.stream().collect(Collectors.toMap(
                WmsInventoryCostLayer::getSourceKey, WmsInventoryCostLayer::getId, (left, right) -> left));
        for (Map<String, Object> sourceRestore : sourceRestores) {
            String sourceLayerKey = settlementService.settlementOrderKey(command.getOperationId(), fact.getCostFactKey())
                    + ":" + sourceRestore.get("layerId");
            Long restoredLayerId = savedLayerIdBySourceKey.get(sourceLayerKey);
            if (restoredLayerId != null) {
                sourceRestore.put("restoredLayerId", restoredLayerId);
            }
        }
        for (WmsInventoryCostLayer layer : savedLayers) {
            InventoryCostLayerChange change = new InventoryCostLayerChange();
            change.setLayerId(layer.getId());
            change.setOldQuantity(BigDecimal.ZERO);
            change.setOldAmount(BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP));
            change.setOldStatus(1);
            change.setOldVersion(0L);
            change.setNewQuantity(layer.getRemainingQty());
            change.setNewAmount(layer.getRemainingAmount());
            change.setNewStatus(0);
            context.getFactLayerChanges().add(change);
        }
        InventoryCostDimension dimension = restoreDimension(fact, fifo, true);
        List<WmsInventoryCostPool> dualPools = costPoolService.findOrInitializeDualPools(dimension,
                command.getCurrency());
        WmsInventoryCostPool mwamPool = dualPools.stream()
                .filter(item -> item.getCostMethod() == COST_METHOD_MWAM).findFirst()
                .orElseThrow(() -> new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID));
        WmsInventoryCostPool fifoPool = dualPools.stream()
                .filter(item -> item.getCostMethod() == COST_METHOD_FIFO).findFirst()
                .orElseThrow(() -> new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID));
        addPoolChange(context.getPoolChanges(), mwamPool, fact.getQuantity(), context.getMwamAmount(),
                command.getOperationId());
        addPoolChange(context.getPoolChanges(), fifoPool, fact.getQuantity(), context.getFifoAmount(),
                command.getOperationId());
    }

    /**
     * 构建跨仓退货在实际入库仓新建的 FIFO 成本层：单位成本按本次还原金额与数量自洽计算，
     * 批次与入库单据信息取退货实收事实，来源键附加原出库源层 ID 保证同层多次还原幂等不重。
     *
     * @param fifo          原出库 FIFO 结转
     * @param fact          退货实收事实
     * @param command       成本事件命令
     * @param sourceLayerId 原出库源层 ID
     * @param quantity      本次还原数量
     * @param amount        本次还原金额
     * @return 待落库的成本层
     */
    private WmsInventoryCostLayer buildReturnReceiptLayer(WmsInventoryCostSettlement fifo, CostActualFact fact,
                                                          CostEventCommand command, Long sourceLayerId,
                                                          BigDecimal quantity, BigDecimal amount) {
        WmsInventoryCostLayer layer = new WmsInventoryCostLayer();
        layer.setPdId(fifo.getPdId());
        layer.setSkuPdId(fifo.getSkuPdId());
        layer.setWarehouseType(fact.getWarehouseType());
        layer.setCostScopeType(fifo.getCostScopeType());
        layer.setRelatedOrderType(fifo.getRelatedOrderType());
        layer.setRelatedOrderId(fifo.getRelatedOrderId());
        layer.setRelatedOrderLineId(fifo.getRelatedOrderLineId());
        layer.setSourceKey(settlementService.settlementOrderKey(command.getOperationId(), fact.getCostFactKey())
                + ":" + sourceLayerId);
        layer.setSourceWmsInventoryMovementId(fact.getMovementId());
        layer.setSourceWmsInventoryMovementDetailId(fact.getMovementDetailId());
        layer.setInboundBillType(fact.getInboundBillType());
        layer.setInboundBillId(fact.getInboundBillId());
        layer.setInboundBillLineId(fact.getExecutionLineId());
        layer.setInboundBillCode(fact.getInboundBillCode());
        layer.setInboundBillCreatorId(fact.getInboundBillCreatorId());
        layer.setSystemBatchNo(fact.getSystemBatchNo());
        layer.setBatchSourceType(fact.getSystemBatchType());
        layer.setExternalBatchNo(fact.getExternalBatchNo());
        layer.setOriginalQty(quantity);
        layer.setRemainingQty(quantity);
        layer.setOriginalAmount(amount);
        layer.setRemainingAmount(amount);
        layer.setUnitCost(quantity.signum() == 0 ? BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP)
                : amount.divide(quantity, SCALE, RoundingMode.HALF_UP));
        layer.setCurrency(command.getCurrency());
        layer.setEffectiveAt(fact.getEffectiveAt());
        layer.setSourceEffectiveAt(fact.getEffectiveAt());
        return layer;
    }

    /**
     * 汇总同一原出库此前同仓及跨仓还原的各源层数量或金额。
     *
     * @param previous        此前还原结转
     * @param originalConsumptions 原出库已证明的消费预算
     * @param quantity        true 取数量、false 取金额
     * @return 源层 ID 到已还原量的映射
     */
    private Map<Long, BigDecimal> restoredSourceLayerValues(List<WmsInventoryCostSettlement> previous,
                                                            List<InventoryCostLayerConsumption> originalConsumptions,
                                                            boolean quantity) {
        // 同仓真实层增量与跨仓sourceLayerRestores共用原消费预算，不能分别累计导致超还原。
        Map<Long, BigDecimal> values = new LinkedHashMap<>(restoredLayerValues(previous, originalConsumptions, quantity));
        for (WmsInventoryCostSettlement settlement : previous) {
            JSONObject payload = JSON.parseObject(settlement.getResultPayload());
            if (payload.getJSONArray("sourceLayerRestores") == null) {
                continue;
            }
            JSONArray restores = payload.getJSONArray("sourceLayerRestores");
            for (int index = 0; index < restores.size(); index++) {
                JSONObject restore = restores.getJSONObject(index);
                Long layerId = restore.getLong("layerId");
                BigDecimal delta = quantity ? restore.getBigDecimal("quantity") : restore.getBigDecimal("amount");
                boolean knownSourceLayer = originalConsumptions.stream()
                        .anyMatch(change -> Objects.equals(change.layerId(), layerId));
                if (layerId == null || delta == null || delta.signum() < 0 || !knownSourceLayer) {
                    throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
                }
                values.merge(layerId, delta, BigDecimal::add);
            }
        }
        return values;
    }

    /**
     * 跨仓还原结转报文：在原报文字段上追加跨仓标记、源层还原进度与新建层变化，
     * 供后续部分还原预算、作废回退与对账追溯解析。
     *
     * @param context 还原上下文（源层还原进度与层变化已填充）
     * @param mwam    原出库移动加权结转
     * @return 结转报文 JSON
     */
    private String crossWarehousePayload(CostRestorationContext context, WmsInventoryCostSettlement mwam) {
        WmsInventoryCostSettlement fifo = context.getOriginalFifoSettlement();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("originalFifoSettlementId", fifo.getId());
        payload.put("originalMwamSettlementId", mwam.getId());
        payload.put("fifoAmount", context.getFifoAmount());
        payload.put("mwamAmount", context.getMwamAmount());
        payload.put("layerChanges", context.getFactLayerChanges());
        payload.put("crossWarehouse", Boolean.TRUE);
        payload.put("sourceLayerRestores", context.getSourceLayerRestores());
        return JSON.toJSONString(payload);
    }

    /**
     * 层增减额须等于结转金额，成本池沿用同一金额入账；不一致则由现有本地事务整体回滚。
     */
    private void verifyCostAmount(BigDecimal expected, BigDecimal actual) {
        if (expected == null || actual == null || expected.compareTo(actual) != 0) {
            log.warn("库存成本金额核对失败，expected = {}, actual = {}", expected, actual);
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
    }

    private BigDecimal restorationLayerValue(BigDecimal originalValue, BigDecimal restoredValue,
                                             CostRestorationContext context) {
        BigDecimal currentValue = context.isFinalRestoration() ? originalValue.subtract(restoredValue)
                : originalValue.multiply(context.getRatio()).setScale(SCALE, RoundingMode.HALF_UP);
        if (originalValue.signum() < 0 || restoredValue.signum() < 0 || currentValue.signum() < 0
                || restoredValue.add(currentValue).compareTo(originalValue) > 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        return currentValue;
    }

    private Map<String, List<WmsInventoryCostSettlement>> findOriginalRestorationSettlements(
            List<CostActualFact> facts) {
        List<Long> outboundDetailIds = facts.stream().map(CostActualFact::getOriginalOutboundInventoryDetailId)
                .filter(id -> id != null && id > 0).distinct().toList();
        // 无原入库变动引用时 WMS 回传 0 而非 null（如退料入库只携带原出库明细引用），
        // 与出库明细引用同样按"大于 0"过滤，避免 0 值进入批量查询被严格校验拒绝
        Map<Long, List<Long>> detailIdsByMovement = facts.stream()
                .filter(fact -> fact.getOriginalMovementId() != null && fact.getOriginalMovementId() > 0
                        && fact.getOriginalMovementDetailId() != null && fact.getOriginalMovementDetailId() > 0)
                .collect(Collectors.groupingBy(CostActualFact::getOriginalMovementId,
                        LinkedHashMap::new,
                        Collectors.mapping(CostActualFact::getOriginalMovementDetailId, Collectors.toList())));
        if (outboundDetailIds.isEmpty() && detailIdsByMovement.isEmpty()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        Map<Long, WmsInventoryCostSettlement> candidates = new LinkedHashMap<>();
        if (!outboundDetailIds.isEmpty()) {
            settlementService.findOriginalSettlements(outboundDetailIds)
                    .forEach(item -> candidates.put(item.getId(), item));
        }
        if (!detailIdsByMovement.isEmpty()) {
            settlementService.findCurrentByMovementDetails(detailIdsByMovement)
                    .forEach(item -> candidates.put(item.getId(), item));
        }
        Map<String, List<WmsInventoryCostSettlement>> originalsByFact = new LinkedHashMap<>();
        for (CostActualFact fact : facts) {
            List<WmsInventoryCostSettlement> originals = candidates.values().stream()
                    .filter(item -> matchesOriginalReference(item, fact))
                    .filter(item -> Objects.equals(item.getSettlementType(), SETTLEMENT_OUTBOUND))
                    .toList();
            if (originals.size() != 2 || originals.stream().map(WmsInventoryCostSettlement::getCostMethod)
                    .distinct().count() != 2 || originals.stream().anyMatch(item ->
                    item.getQuantity() == null || item.getQuantity().compareTo(fact.getQuantity()) < 0)) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            originalsByFact.put(fact.getCostFactKey(), originals);
        }
        return originalsByFact;
    }

    private boolean matchesOriginalReference(WmsInventoryCostSettlement settlement, CostActualFact fact) {
        if (fact.getOriginalOutboundInventoryDetailId() != null
                && fact.getOriginalOutboundInventoryDetailId() > 0) {
            return Objects.equals(settlement.getWmsOutboundInventoryDetailId(),
                    fact.getOriginalOutboundInventoryDetailId());
        }
        return Objects.equals(settlement.getWmsInventoryMovementId(), fact.getOriginalMovementId())
                && Objects.equals(settlement.getWmsInventoryMovementDetailId(), fact.getOriginalMovementDetailId());
    }

    private Map<String, List<WmsInventoryCostSettlement>> findOriginalInboundSettlements(
            List<CostActualFact> facts) {
        Map<Long, List<Long>> detailIdsByMovement = facts.stream()
                .filter(fact -> fact.getOriginalMovementId() != null && fact.getOriginalMovementDetailId() != null)
                .collect(Collectors.groupingBy(CostActualFact::getOriginalMovementId,
                        LinkedHashMap::new,
                        Collectors.mapping(CostActualFact::getOriginalMovementDetailId, Collectors.toList())));
        if (detailIdsByMovement.isEmpty()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        List<WmsInventoryCostSettlement> candidates = settlementService
                .findCurrentByMovementDetails(detailIdsByMovement);
        Map<String, List<WmsInventoryCostSettlement>> byFact = new LinkedHashMap<>();
        for (CostActualFact fact : facts) {
            List<WmsInventoryCostSettlement> matched = candidates.stream()
                    .filter(item -> Objects.equals(item.getWmsInventoryMovementId(), fact.getOriginalMovementId())
                            && Objects.equals(item.getWmsInventoryMovementDetailId(), fact.getOriginalMovementDetailId())
                            && sameSettlementDimension(item, fact)
                            && (Objects.equals(item.getSettlementType(), SETTLEMENT_INBOUND)
                            || Objects.equals(item.getSettlementType(), SETTLEMENT_RETURN_INBOUND)))
                    .toList();
            for (WmsInventoryCostSettlement original : matched) {
                if (Objects.equals(original.getCostScopeType(), fact.getCostScopeType())) {
                    continue;
                }
                BigDecimal transferred = BigDecimal.ZERO;
                for (WmsInventoryCostSettlement transfer : candidates) {
                    if (Objects.equals(transfer.getSettlementType(), SETTLEMENT_OWNERSHIP_TRANSFER)
                            && Objects.equals(transfer.getCostMethod(), original.getCostMethod())
                            && Objects.equals(transfer.getWmsInventoryMovementId(), fact.getOriginalMovementId())
                            && Objects.equals(transfer.getWmsInventoryMovementDetailId(), fact.getOriginalMovementDetailId())
                            && Objects.equals(transfer.getRelatedOrderType(), original.getRelatedOrderType())
                            && Objects.equals(transfer.getRelatedOrderId(), original.getRelatedOrderId())
                            && Objects.equals(transfer.getRelatedOrderLineId(), original.getRelatedOrderLineId())
                            && transfer.getOwnershipChangeKey() != null) {
                        transferred = transferred.add(transfer.getQuantity());
                    }
                }
                if (transferred.compareTo(fact.getQuantity()) < 0) {
                    throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
                }
            }
            if (matched.size() != 2 || matched.stream().map(WmsInventoryCostSettlement::getCostMethod)
                    .distinct().count() != 2 || matched.stream().anyMatch(item ->
                    item.getQuantity() == null || item.getQuantity().compareTo(fact.getQuantity()) < 0)) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            byFact.put(fact.getCostFactKey(), matched);
        }
        return byFact;
    }

    private void validateReverseBusinessAmounts(CostEventCommand command, List<CostActualFact> facts,
                                                Map<String, List<WmsInventoryCostSettlement>> originals) {
        Map<String, BigDecimal> expectedAmounts = new LinkedHashMap<>();
        for (CostActualFact fact : facts) {
            WmsInventoryCostSettlement original = originals.get(fact.getCostFactKey()).stream()
                    .filter(item -> Objects.equals(item.getCostMethod(), COST_METHOD_FIFO))
                    .findFirst().orElseThrow(() ->
                            new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID));
            BigDecimal amount = fact.getQuantity().compareTo(original.getQuantity()) == 0
                    ? original.getOriginalBusinessAmount()
                    : original.getOriginalBusinessAmount().multiply(fact.getQuantity())
                    .divide(original.getQuantity(), SCALE, RoundingMode.HALF_UP);
            expectedAmounts.merge(resolveLineKey(command.getExpectedLines(), fact), amount, BigDecimal::add);
        }
        Map<String, BigDecimal> requestedAmounts = businessAmounts(command);
        if (!expectedAmounts.keySet().equals(requestedAmounts.keySet())
                || expectedAmounts.entrySet().stream().anyMatch(entry ->
                !decimalEquals(entry.getValue(), requestedAmounts.get(entry.getKey())))) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
    }

    private boolean sameSettlementDimension(WmsInventoryCostSettlement settlement, CostActualFact fact) {
        boolean sameOwnership = Objects.equals(settlement.getCostScopeType(), fact.getCostScopeType())
                && Objects.equals(settlement.getRelatedOrderType(), fact.getRelatedOrderType())
                && Objects.equals(settlement.getRelatedOrderId(), fact.getRelatedOrderId())
                && Objects.equals(settlement.getRelatedOrderLineId(), fact.getRelatedOrderLineId());
        // 普通实收专项转公共后仍追溯原入库，调用方另校验转移双账，扣减维度沿用当前归属。
        boolean releasedOwnership = Objects.equals(settlement.getSettlementType(), SETTLEMENT_INBOUND)
                && Objects.equals(settlement.getCostScopeType(), 1) && Objects.equals(fact.getCostScopeType(), 0)
                && Objects.equals(fact.getRelatedOrderType(), 0) && Objects.equals(fact.getRelatedOrderId(), 0L)
                && Objects.equals(fact.getRelatedOrderLineId(), 0L);
        return Objects.equals(settlement.getPdId(), fact.getPdId())
                && Objects.equals(settlement.getSkuPdId(), fact.getSkuPdId())
                && Objects.equals(settlement.getWarehouseType(), fact.getWarehouseType())
                && (sameOwnership || releasedOwnership);
    }

    /**
     * 将 WMS 实际入库明细原始行转换为成本结转事实。
     *
     * <p>供完成回写链路复用单据维度实收明细：按操作号过滤后的原始行可直接注入成本命令的
     * actualFacts，跳过 loadFacts 的远程查询，等价于按操作号单独查询的结转事实。</p>
     *
     * @param receipts WMS 实际入库明细原始行
     * @return 成本结转事实列表；入参为空时返回空列表
     */
    public List<CostActualFact> toCostActualFacts(List<ActualReceiptRespDto> receipts) {
        if (receipts == null || receipts.isEmpty()) {
            return List.of();
        }
        return receipts.stream()
                .filter(receipt -> Boolean.TRUE.equals(receipt.getFound()))
                .map(this::mapReceiptFact)
                .toList();
    }

    private List<CostActualFact> loadFacts(CostEventCommand command) {
        if (command.getActualFacts() != null && !command.getActualFacts().isEmpty()) {
            return command.getActualFacts();
        }
        if (command.getEventType() == CostEventType.INBOUND || command.getEventType() == CostEventType.RETURN_INBOUND
                || command.getEventType() == CostEventType.REVERSE_INBOUND) {
            ActualReceiptBatchQueryReqDto request = new ActualReceiptBatchQueryReqDto();
            request.setOrgId(command.getOrgId());
            ActualReceiptQueryItemDto item = new ActualReceiptQueryItemDto();
            item.setRequestKey(command.getOperationId());
            item.setOperationId(command.getOperationId());
            request.setItems(List.of(item));
            return toCostActualFacts(wmsInvRemoteQueryService.actualReceiptBatchQuery(request));
        }
        ActualShipmentBatchQueryReqDto request = new ActualShipmentBatchQueryReqDto();
        request.setOrgId(command.getOrgId());
        List<ActualShipmentQueryItemDto> items = new ArrayList<>(factOperationIds(command).size());
        for (String operationId : factOperationIds(command)) {
            ActualShipmentQueryItemDto item = new ActualShipmentQueryItemDto();
            item.setRequestKey(operationId);
            item.setOperationId(operationId);
            items.add(item);
        }
        request.setItems(items);
        return wmsInvRemoteQueryService.actualShipmentBatchQuery(request).stream()
                .filter(itemResult -> Boolean.TRUE.equals(itemResult.getFound()))
                .map(this::mapShipmentFact).toList();
    }

    /**
     * 参与事实聚合的操作号集合；合并单多操作号聚合，其余场景回落单操作号。
     */
    private List<String> factOperationIds(CostEventCommand command) {
        return command.getFactOperationIds() == null || command.getFactOperationIds().isEmpty()
                ? List.of(command.getOperationId()) : command.getFactOperationIds();
    }

    private CostActualFact mapReceiptFact(ActualReceiptRespDto source) {
        CostActualFact fact = new CostActualFact();
        fact.setCostFactKey(source.getCostFactKey());
        fact.setOperationId(source.getOperationId());
        fact.setActionType(source.getActionType());
        fact.setReceiptCategory(source.getReceiptCategory());
        fact.setLineSeq(source.getLineNo());
        fact.setSourceLineId(source.getBusinessLineId());
        fact.setExecutionLineId(source.getExecutionLineId());
        fact.setPdId(source.getPdId());
        fact.setSkuPdId(source.getSkuPdId());
        fact.setWarehouseType(source.getWarehouseType());
        fact.setWarehouseId(source.getWarehouseId());
        fact.setPositionId(source.getPositionId());
        fact.setQuantity(source.getQuantity().abs());
        fact.setMovementId(source.getWmsInventoryMovementId());
        fact.setMovementDetailId(source.getWmsInventoryMovementDetailId());
        fact.setInboundReceiptDetailId(source.getWmsInboundReceiptDetailId());
        fact.setOriginalOutboundInventoryDetailId(source.getOriginalOutboundInventoryDetailId());
        fact.setOriginalMovementId(source.getOriginalWmsInboundMovementId());
        fact.setOriginalMovementDetailId(source.getOriginalWmsInboundMovementDetailId());
        fact.setCostScopeType(source.getCostScopeType());
        fact.setRelatedOrderType(source.getRelatedOrderType());
        fact.setRelatedOrderId(source.getRelatedOrderId());
        fact.setRelatedOrderLineId(source.getRelatedOrderLineId());
        fact.setSystemBatchNo(source.getSystemBatchNo());
        fact.setSystemBatchType(source.getSystemBatchType());
        fact.setExternalBatchNo(source.getExternalBatchNo());
        fact.setEffectiveAt(source.getEffectiveAt());
        fact.setRecordedAt(source.getRecordedAt());
        if (source.getInboundBill() != null) {
            fact.setInboundBillType(source.getInboundBill().getInboundBillType());
            fact.setInboundBillId(source.getInboundBill().getInboundBillId());
            fact.setInboundBillCode(source.getInboundBill().getInboundBillCode());
            fact.setInboundBillCreatorId(source.getInboundBill().getInboundBillCreatorId());
        }
        return fact;
    }

    private CostActualFact mapShipmentFact(ActualShipmentRespDto source) {
        CostActualFact fact = new CostActualFact();
        fact.setCostFactKey(source.getCostFactKey());
        fact.setOperationId(source.getOperationId());
        fact.setActionType(source.getActionType());
        fact.setLineSeq(source.getLineSeq());
        fact.setSourceLineId(source.getBusinessLineId());
        fact.setExecutionLineId(source.getExecutionLineId());
        fact.setPdId(source.getPdId());
        fact.setSkuPdId(source.getSkuPdId());
        fact.setWarehouseType(source.getWarehouseType());
        fact.setWarehouseId(source.getWarehouseId());
        fact.setPositionId(source.getPositionId());
        fact.setQuantity(source.getQuantity().abs());
        fact.setMovementId(source.getWmsInventoryMovementId());
        fact.setMovementDetailId(source.getWmsInventoryMovementDetailId());
        fact.setOutboundInventoryDetailId(source.getWmsOutboundInventoryDetailId());
        fact.setSourceInboundMovementId(source.getSourceWmsInboundMovementId());
        fact.setSourceInboundMovementDetailId(source.getSourceWmsInboundMovementDetailId());
        fact.setOriginalMovementId(source.getOriginalWmsOutboundMovementId());
        fact.setOriginalMovementDetailId(source.getOriginalWmsOutboundMovementDetailId());
        fact.setCostScopeType(source.getCostScopeType());
        fact.setRelatedOrderType(source.getRelatedOrderType());
        fact.setRelatedOrderId(source.getRelatedOrderId());
        fact.setRelatedOrderLineId(source.getRelatedOrderLineId());
        fact.setSystemBatchNo(source.getSystemBatchNo());
        fact.setExternalBatchNo(source.getExternalBatchNo());
        fact.setEffectiveAt(source.getEffectiveAt());
        fact.setRecordedAt(source.getRecordedAt());
        return fact;
    }

    private BigDecimal consumeFifo(InventoryCostDimension dimension, CostActualFact fact,
                                   Map<Long, WmsInventoryCostLayer> layers,
                                   List<InventoryCostLayerChange> changes,
                                   List<InventoryCostLayerChange> factChanges) {
        List<WmsInventoryCostLayer> candidates;
        if (Objects.equals(fact.getActionType(), 4)) {
            candidates = reverseInboundFifoCandidates(dimension, fact, layers);
        } else {
            candidates = Objects.equals(dimension.costScopeType(), 1)
                    ? specialFifoCandidates(dimension, fact) : publicFifoCandidates(dimension, layers);
        }
        candidates.forEach(layer -> layers.putIfAbsent(layer.getId(), layer));
        candidates = candidates.stream().map(layer -> layers.get(layer.getId())).toList();
        BigDecimal remaining = fact.getQuantity();
        BigDecimal total = BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);
        for (WmsInventoryCostLayer layer : candidates) {
            if (remaining.signum() <= 0) {
                break;
            }
            BigDecimal used = remaining.min(layer.getRemainingQty());
            // 整层清空直接取层全部剩余金额：unit_cost 为进位存储，反乘会高出层剩余金额（尾差层可达 0.000001），
            // 使剩余金额变负被层校验拒绝；部分消费仍按单位成本反乘
            BigDecimal amount = used.compareTo(layer.getRemainingQty()) == 0
                    ? layer.getRemainingAmount()
                    : used.multiply(layer.getUnitCost()).setScale(SCALE, RoundingMode.HALF_UP);
            addLayerChange(changes, factChanges, layer, used.negate(), amount.negate());
            remaining = remaining.subtract(used);
            total = total.add(amount);
        }
        if (remaining.signum() > 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
        }
        return total;
    }

    private List<WmsInventoryCostLayer> reverseInboundFifoCandidates(InventoryCostDimension dimension,
                                                                      CostActualFact fact,
                                                                      Map<Long, WmsInventoryCostLayer> layers) {
        if (fact.getOriginalMovementId() == null || fact.getOriginalMovementDetailId() == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
        }
        List<WmsInventoryCostLayer> preferred = costLayerService.findBySourceMovementDetail(
                fact.getOriginalMovementId(), fact.getOriginalMovementDetailId()).stream()
                .filter(layer -> sameDimension(layer, dimension) && layer.getRemainingQty().signum() > 0)
                .toList();
        List<WmsInventoryCostLayer> candidates = new ArrayList<>(preferred);
        publicFifoCandidates(dimension, layers).stream()
                .filter(layer -> candidates.stream().noneMatch(item -> Objects.equals(item.getId(), layer.getId())))
                .forEach(candidates::add);
        return candidates;
    }

    private List<WmsInventoryCostLayer> publicFifoCandidates(InventoryCostDimension dimension,
                                                              Map<Long, WmsInventoryCostLayer> layers) {
        List<WmsInventoryCostLayer> candidates = layers.values().stream()
                .filter(layer -> sameDimension(layer, dimension) && layer.getRemainingQty().signum() > 0)
                .sorted(Comparator.comparing(WmsInventoryCostLayer::getEffectiveAt)
                        .thenComparing(WmsInventoryCostLayer::getId)).toList();
        return candidates.isEmpty() ? costLayerService.listConsumableLayers(dimension) : candidates;
    }

    private List<WmsInventoryCostLayer> specialFifoCandidates(InventoryCostDimension dimension,
                                                               CostActualFact fact) {
        if (fact.getSourceInboundMovementId() == null || fact.getSourceInboundMovementDetailId() == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
        }
        List<WmsInventoryCostLayer> candidates = costLayerService.findBySourceMovementDetail(
                fact.getSourceInboundMovementId(), fact.getSourceInboundMovementDetailId()).stream()
                .filter(layer -> sameDimension(layer, dimension) && layer.getRemainingQty().signum() > 0)
                .filter(layer -> layer.getSourceKey() == null || !layer.getSourceKey().startsWith("RPR-SCOPE:"))
                .toList();
        if (candidates.size() > 1) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
        }
        List<WmsInventoryCostLayer> historical = costLayerService.findHistoricalScopeTransferLayers(dimension,
                fact.getSourceInboundMovementId(), fact.getSourceInboundMovementDetailId());
        Map<Long, WmsInventoryCostLayer> unique = new LinkedHashMap<>();
        Stream.concat(candidates.stream(), historical.stream()).forEach(layer -> unique.putIfAbsent(layer.getId(), layer));
        if (unique.isEmpty()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
        }
        return unique.values().stream().sorted(Comparator.comparing(WmsInventoryCostLayer::getEffectiveAt)
                .thenComparing(WmsInventoryCostLayer::getId)).toList();
    }

    private BigDecimal calculateMwamOutbound(WmsInventoryCostPool pool, BigDecimal quantity) {
        if (pool.getCostedQty().signum() <= 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
        }
        if (quantity.compareTo(pool.getCostedQty()) == 0) {
            return pool.getTotalAmount();
        }
        return pool.getTotalAmount().multiply(quantity)
                .divide(pool.getCostedQty(), SCALE, RoundingMode.HALF_UP);
    }

    private WmsInventoryCostLayer buildReceiptLayer(CostActualFact fact, InventoryCostDimension dimension,
                                                     BigDecimal amount, CostEventCommand command) {
        WmsInventoryCostLayer layer = new WmsInventoryCostLayer();
        layer.setPdId(fact.getPdId());
        layer.setSkuPdId(fact.getSkuPdId());
        layer.setWarehouseType(fact.getWarehouseType());
        layer.setCostScopeType(dimension.costScopeType());
        layer.setRelatedOrderType(dimension.relatedOrderType());
        layer.setRelatedOrderId(dimension.relatedOrderId());
        layer.setRelatedOrderLineId(dimension.relatedOrderLineId());
        layer.setSourceKey(settlementService.settlementOrderKey(command.getOperationId(), fact.getCostFactKey()));
        layer.setSourceWmsInventoryMovementId(fact.getMovementId());
        layer.setSourceWmsInventoryMovementDetailId(fact.getMovementDetailId());
        layer.setInboundBillType(fact.getInboundBillType());
        layer.setInboundBillId(fact.getInboundBillId());
        layer.setInboundBillLineId(fact.getExecutionLineId());
        layer.setInboundBillCode(fact.getInboundBillCode());
        layer.setInboundBillCreatorId(fact.getInboundBillCreatorId());
        layer.setSystemBatchNo(fact.getSystemBatchNo());
        layer.setBatchSourceType(fact.getSystemBatchType());
        layer.setExternalBatchNo(fact.getExternalBatchNo());
        layer.setOriginalQty(fact.getQuantity());
        layer.setRemainingQty(fact.getQuantity());
        layer.setOriginalAmount(amount);
        layer.setRemainingAmount(amount);
        layer.setUnitCost(amount.divide(fact.getQuantity(), SCALE, RoundingMode.HALF_UP));
        layer.setCurrency(command.getCurrency());
        layer.setEffectiveAt(fact.getEffectiveAt());
        layer.setSourceEffectiveAt(fact.getEffectiveAt());
        return layer;
    }

    private WmsInventoryCostSettlement buildSettlement(CostSettlementBuildContext context, int method) {
        CostEventCommand command = context.getCommand();
        CostActualFact fact = context.getFact();
        InventoryCostDimension dimension = context.getDimension();
        WmsInventoryCostSettlement settlement = new WmsInventoryCostSettlement();
        settlement.setSettlementType(context.getSettlementType());
        settlement.setPdId(fact.getPdId());
        settlement.setSkuPdId(fact.getSkuPdId());
        settlement.setWarehouseType(dimension.warehouseType());
        settlement.setCostScopeType(dimension.costScopeType());
        settlement.setRelatedOrderType(dimension.relatedOrderType());
        settlement.setRelatedOrderId(dimension.relatedOrderId());
        settlement.setRelatedOrderLineId(dimension.relatedOrderLineId());
        settlement.setWmsInventoryMovementId(fact.getMovementId());
        settlement.setWmsInventoryMovementDetailId(fact.getMovementDetailId());
        settlement.setWmsOutboundInventoryDetailId(Objects.requireNonNullElse(
                fact.getOutboundInventoryDetailId(), 0L));
        settlement.setSettlementOrderKey(settlementService.settlementOrderKey(
                command.getOperationId(), fact.getCostFactKey()));
        settlement.setCostFactKey(costFactKey(command, fact));
        settlement.setInventoryFactDigest(digest(fact));
        settlement.setInventoryEffectiveAt(fact.getEffectiveAt());
        settlement.setInventoryRecordedAt(fact.getRecordedAt());
        settlement.setCostPostingAt(context.getCostPostingAt());
        settlement.setAccountingPeriod(YearMonth.from(fact.getEffectiveAt()).format(PERIOD_FORMATTER));
        settlement.setCostMethod(method);
        settlement.setSelectedFlag(method == context.getSelectedCostMethod() ? 1 : 0);
        settlement.setQuantity(fact.getQuantity());
        settlement.setOriginalBusinessAmount(Objects.requireNonNullElse(context.getBusinessAmount(), BigDecimal.ZERO));
        settlement.setInventoryCostAmount(method == COST_METHOD_FIFO
                ? context.getFifoAmount() : context.getMwamAmount());
        settlement.setResultPayload(context.getResultPayload());
        return settlement;
    }

    private WmsInventoryCostSettlement buildInverseSettlement(CostSettlementBuildContext context,
                                                               WmsInventoryCostSettlement original) {
        WmsInventoryCostSettlement result = buildSettlement(context, original.getCostMethod());
        result.setOriginalSettlementId(original.getId());
        return result;
    }

    private String costFactKey(CostEventCommand command, CostActualFact fact) {
        return command.getEventType().name() + ":" + fact.getCostFactKey();
    }

    private String buildPayload(CostEventCommand command, CostActualFact fact,
                                List<InventoryCostLayerChange> changes) {
        JSONObject payload = new JSONObject();
        payload.put("movementId", fact.getMovementId());
        payload.put("movementDetailId", fact.getMovementDetailId());
        payload.put("layerChanges", changes);
        payload.put("businessSourceType", command.getBusinessSourceType());
        payload.put("businessSubType", command.getBusinessSubType());
        return payload.toJSONString();
    }

    private void addPoolChange(Map<Long, InventoryCostPoolChange> changes, WmsInventoryCostPool pool,
                               BigDecimal quantityDelta, BigDecimal amountDelta, String orderKey) {
        InventoryCostPoolChange change = changes.computeIfAbsent(pool.getId(), ignored -> {
            InventoryCostPoolChange item = new InventoryCostPoolChange();
            item.setPoolId(pool.getId());
            item.setOldQuantity(pool.getCostedQty());
            item.setOldAmount(pool.getTotalAmount());
            item.setOldVersion(Objects.requireNonNullElse(pool.getVersion(), 0L));
            item.setNewQuantity(pool.getCostedQty());
            item.setNewAmount(pool.getTotalAmount());
            return item;
        });
        change.setNewQuantity(change.getNewQuantity().add(quantityDelta));
        change.setNewAmount(change.getNewAmount().add(amountDelta));
        if (change.getNewQuantity().signum() < 0 || change.getNewAmount().signum() < 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
        }
        change.setNewAverageCost(change.getNewQuantity().signum() == 0 ? BigDecimal.ZERO
                : change.getNewAmount().divide(change.getNewQuantity(), SCALE, RoundingMode.HALF_UP));
        change.setSettlementOrderKey(orderKey);
        pool.setCostedQty(change.getNewQuantity());
        pool.setTotalAmount(change.getNewAmount());
        pool.setAverageUnitCost(change.getNewAverageCost());
    }

    private void addLayerChange(List<InventoryCostLayerChange> changes,
                                List<InventoryCostLayerChange> factChanges,
                                WmsInventoryCostLayer layer, BigDecimal quantityDelta,
                                BigDecimal amountDelta) {
        BigDecimal factOldQuantity = layer.getRemainingQty();
        BigDecimal factOldAmount = layer.getRemainingAmount();
        Integer factOldStatus = layer.getStatus();
        InventoryCostLayerChange change = changes.stream().filter(item -> Objects.equals(item.getLayerId(), layer.getId()))
                .findFirst().orElseGet(() -> {
                    InventoryCostLayerChange item = new InventoryCostLayerChange();
                    item.setLayerId(layer.getId());
                    item.setOldQuantity(layer.getRemainingQty());
                    item.setOldAmount(layer.getRemainingAmount());
                    item.setOldStatus(layer.getStatus());
                    item.setOldVersion(Objects.requireNonNullElse(layer.getVersion(), 0L));
                    item.setNewQuantity(layer.getRemainingQty());
                    item.setNewAmount(layer.getRemainingAmount());
                    changes.add(item);
                    return item;
                });
        change.setNewQuantity(change.getNewQuantity().add(quantityDelta));
        change.setNewAmount(change.getNewAmount().add(amountDelta));
        change.setNewStatus(change.getNewQuantity().signum() == 0 ? 1 : 0);
        layer.setRemainingQty(change.getNewQuantity());
        layer.setRemainingAmount(change.getNewAmount());
        layer.setStatus(change.getNewStatus());
        InventoryCostLayerChange factChange = new InventoryCostLayerChange();
        factChange.setLayerId(layer.getId());
        factChange.setOldQuantity(factOldQuantity);
        factChange.setOldAmount(factOldAmount);
        factChange.setOldStatus(factOldStatus);
        factChange.setOldVersion(Objects.requireNonNullElse(layer.getVersion(), 0L));
        factChange.setNewQuantity(layer.getRemainingQty());
        factChange.setNewAmount(layer.getRemainingAmount());
        factChange.setNewStatus(layer.getStatus());
        factChanges.add(factChange);
    }

    private List<WmsInventoryCostSettlement> buildDualSettlements(CostSettlementBuildContext context) {
        List<WmsInventoryCostSettlement> result = new ArrayList<>();
        WmsInventoryCostSettlement fifo = buildSettlement(context, COST_METHOD_FIFO);
        WmsInventoryCostSettlement pair = buildSettlement(context, COST_METHOD_MWAM);
        result.add(fifo);
        result.add(pair);
        return result;
    }

    private boolean sameDimension(WmsInventoryCostLayer layer, InventoryCostDimension dimension) {
        return Objects.equals(layer.getSkuPdId(), dimension.skuPdId())
                && Objects.equals(layer.getWarehouseType(), dimension.warehouseType())
                && Objects.equals(layer.getCostScopeType(), dimension.costScopeType())
                && Objects.equals(layer.getRelatedOrderType(), dimension.relatedOrderType())
                && Objects.equals(layer.getRelatedOrderId(), dimension.relatedOrderId())
                && Objects.equals(layer.getRelatedOrderLineId(), dimension.relatedOrderLineId());
    }


    private CostSettlementResult buildResult(CostEventCommand command, List<CostActualFact> facts,
                                             List<WmsInventoryCostSettlement> saved,
                                             Map<String, CostLineResult> lines, Map<String, BigDecimal> amounts) {
        CostSettlementResult result = new CostSettlementResult();
        result.setActualFacts(facts);
        result.setSettlementOrderKey(command.getOperationId());
        result.setFifoSettlements(saved.stream().filter(item -> item.getCostMethod() == COST_METHOD_FIFO).toList());
        result.setMwamSettlements(saved.stream().filter(item -> item.getCostMethod() == COST_METHOD_MWAM).toList());
        result.setLineCostResults(new ArrayList<>(lines.values()));
        result.setTotalBusinessAmount(amounts.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add));
        result.setTotalInventoryCost(saved.stream().filter(item -> item.getSelectedFlag() == 1)
                .map(WmsInventoryCostSettlement::getInventoryCostAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
        result.setTotalVarianceAmount(result.getTotalInventoryCost().subtract(result.getTotalBusinessAmount()));
        return result;
    }

    private void addLineResult(Map<String, CostLineResult> results, String lineKey, CostActualFact fact,
                               BigDecimal fifoAmount, BigDecimal mwamAmount, int selectedCostMethod) {
        CostLineResult result = results.computeIfAbsent(lineKey, ignored -> new CostLineResult());
        result.setLineKey(lineKey);
        result.setPdId(fact.getPdId());
        result.setSkuPdId(fact.getSkuPdId());
        result.setQuantity(Objects.requireNonNullElse(result.getQuantity(), BigDecimal.ZERO).add(fact.getQuantity()));
        result.setFifoAmount(Objects.requireNonNullElse(result.getFifoAmount(), BigDecimal.ZERO).add(fifoAmount));
        result.setMwamAmount(Objects.requireNonNullElse(result.getMwamAmount(), BigDecimal.ZERO).add(mwamAmount));
        result.setSelectedAmount(selectedCostMethod == COST_METHOD_FIFO
                ? result.getFifoAmount() : result.getMwamAmount());
    }

    private Map<String, BigDecimal> allocateBusinessAmounts(CostEventCommand command,
                                                             List<CostActualFact> facts,
                                                             Map<String, BigDecimal> amounts) {
        Map<String, List<CostActualFact>> factsByLine = facts.stream().collect(Collectors.groupingBy(
                fact -> resolveLineKey(command.getExpectedLines(), fact), LinkedHashMap::new, Collectors.toList()));
        Map<String, BigDecimal> expectedQuantities = expectedQuantities(command);
        if (!factsByLine.keySet().equals(expectedQuantities.keySet())) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        Map<String, BigDecimal> result = new HashMap<>();
        for (Map.Entry<String, List<CostActualFact>> entry : factsByLine.entrySet()) {
            BigDecimal totalAmount = Objects.requireNonNullElse(amounts.get(entry.getKey()), BigDecimal.ZERO);
            BigDecimal totalQuantity = entry.getValue().stream().map(CostActualFact::getQuantity)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            if (totalQuantity.compareTo(expectedQuantities.get(entry.getKey())) != 0) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            BigDecimal allocated = BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP);
            for (int index = 0; index < entry.getValue().size(); index++) {
                CostActualFact fact = entry.getValue().get(index);
                BigDecimal amount = index == entry.getValue().size() - 1
                        ? totalAmount.subtract(allocated)
                        : totalAmount.multiply(fact.getQuantity())
                        .divide(totalQuantity, SCALE, RoundingMode.HALF_UP);
                result.put(fact.getCostFactKey(), amount);
                allocated = allocated.add(amount);
            }
        }
        return result;
    }

    private Map<String, BigDecimal> businessAmounts(CostEventCommand command) {
        return command.getBusinessAmountLines() == null ? Map.of() : command.getBusinessAmountLines().stream()
                .collect(Collectors.toMap(CostBusinessAmountLine::getLineKey, CostBusinessAmountLine::getBusinessAmount));
    }

    private Map<String, BigDecimal> expectedQuantities(CostEventCommand command) {
        return command.getExpectedLines().stream().collect(Collectors.toMap(CostExpectedLine::getLineKey,
                CostExpectedLine::getExpectedQuantity));
    }

    private String resolveLineKey(List<CostExpectedLine> expectedLines, CostActualFact fact) {
        return expectedLines.stream().filter(line -> Objects.equals(line.getPdId(), fact.getPdId())
                        && Objects.equals(line.getSkuPdId(), fact.getSkuPdId())
                        && matchesSourceLine(line.getSourceLineId(), fact.getSourceLineId())
                        && Objects.equals(line.getExecutionLineId(), fact.getExecutionLineId())
                        && Objects.equals(line.getWarehouseType(), fact.getWarehouseType())
                        && matchesCostScope(line.getCostScopeType(), fact.getCostScopeType()))
                .map(CostExpectedLine::getLineKey).findFirst()
                .orElseThrow(() -> new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID));
    }

    /**
     * 预期行未声明成本范围（null）时不区分专项与公共；声明后必须与事实一致，
     * 用于同一执行行按备货方式拆分多条预期行的场景。
     */
    private boolean matchesCostScope(Integer expectedCostScopeType, Integer actualCostScopeType) {
        return expectedCostScopeType == null
                || Objects.equals(expectedCostScopeType, Objects.requireNonNullElse(actualCostScopeType, 0));
    }

    private boolean matchesSourceLine(Long expectedSourceLineId, Long actualSourceLineId) {
        Long expected = normalizeLineId(expectedSourceLineId);
        return expected == 0L || Objects.equals(expected, normalizeLineId(actualSourceLineId));
    }

    private Long normalizeLineId(Long lineId) {
        return Objects.requireNonNullElse(lineId, 0L);
    }

    private InventoryCostDimension buildDimension(CostActualFact fact) {
        return new InventoryCostDimension(fact.getPdId(), fact.getSkuPdId(), fact.getWarehouseType(),
                Objects.requireNonNullElse(fact.getCostScopeType(), 0),
                Objects.requireNonNullElse(fact.getRelatedOrderType(), 0),
                Objects.requireNonNullElse(fact.getRelatedOrderId(), 0L),
                Objects.requireNonNullElse(fact.getRelatedOrderLineId(), 0L));
    }

    private void validateCommand(CostEventCommand command, CostEventType expected) {
        if (command == null || command.getEventType() != expected || command.getOperationId() == null
                || command.getOperationId().isBlank() || command.getExpectedLines() == null
                || command.getExpectedLines().isEmpty()
                || command.getOrgId() == null || command.getTenantId() == null
                || command.getBusinessAmountLines() == null || command.getCurrency() == null
                || command.getCurrency().isBlank()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        // 本位币切换冻结期间阻断成本编排（GGXM-2285 TX-164）
        baseCurrencyFreezeService.checkNotFrozen(command.getOrgId());
        boolean invalidLine = command.getExpectedLines().stream().anyMatch(line -> line == null
                || line.getLineKey() == null || line.getLineKey().isBlank() || line.getPdId() == null
                || line.getSkuPdId() == null || line.getWarehouseType() == null
                || line.getWarehouseType() < 1 || line.getWarehouseType() > 4 || line.getExpectedQuantity() == null
                || line.getExpectedQuantity().signum() <= 0);
        boolean invalidAmount = command.getBusinessAmountLines() != null
                && command.getBusinessAmountLines().stream().anyMatch(line -> line == null
                || line.getLineKey() == null || line.getBusinessAmount() == null
                || line.getBusinessAmount().signum() < 0);
        Set<String> expectedKeys = command.getExpectedLines().stream().map(CostExpectedLine::getLineKey)
                .collect(Collectors.toSet());
        Set<String> amountKeys = command.getBusinessAmountLines().stream()
                .map(CostBusinessAmountLine::getLineKey).collect(Collectors.toSet());
        boolean duplicateKey = expectedKeys.size() != command.getExpectedLines().size()
                || amountKeys.size() != command.getBusinessAmountLines().size();
        if (invalidLine || invalidAmount || duplicateKey || !expectedKeys.equals(amountKeys)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
    }

    private void validateFacts(CostEventCommand command, List<CostActualFact> facts) {
        if (facts == null || facts.isEmpty() || facts.stream().anyMatch(fact -> fact == null
                || !factOperationIds(command).contains(fact.getOperationId())
                || fact.getQuantity() == null || fact.getQuantity().signum() <= 0
                || fact.getPdId() == null || fact.getSkuPdId() == null || fact.getWarehouseType() == null
                || fact.getWarehouseType() < 1 || fact.getWarehouseType() > 4
                || fact.getCostFactKey() == null || fact.getCostFactKey().isBlank()
                || fact.getMovementId() == null || fact.getMovementDetailId() == null
                || fact.getEffectiveAt() == null || fact.getRecordedAt() == null
                || (command.getEffectiveAt() != null
                && !Objects.equals(command.getEffectiveAt(), fact.getEffectiveAt()))
                || !validAction(command.getEventType(), fact.getActionType())
                || !validFactDimension(fact))) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        if (facts.stream().map(CostActualFact::getCostFactKey).distinct().count() != facts.size()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        if (facts.stream().map(CostActualFact::getEffectiveAt).distinct().count() != 1) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        if (Boolean.TRUE.equals(command.getPublicOnly()) && facts.stream().anyMatch(fact ->
                !Objects.equals(fact.getCostScopeType(), 0)
                        || !Objects.equals(Objects.requireNonNullElse(fact.getRelatedOrderType(), 0), 0)
                        || !Objects.equals(Objects.requireNonNullElse(fact.getRelatedOrderId(), 0L), 0L)
                        || !Objects.equals(Objects.requireNonNullElse(fact.getRelatedOrderLineId(), 0L), 0L))) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID);
        }
        validatePhysicalSources(command, facts);
    }

    private void validatePhysicalSources(CostEventCommand command, List<CostActualFact> facts) {
        if (command.getExpectedPhysicalQuantities() == null || command.getExpectedPhysicalQuantities().isEmpty()) {
            return;
        }
        Map<String, Map<String, BigDecimal>> actual = new LinkedHashMap<>();
        for (CostActualFact fact : facts) {
            String lineKey = resolveLineKey(command.getExpectedLines(), fact);
            String sourceKey = physicalSourceKey(fact);
            actual.computeIfAbsent(lineKey, ignored -> new LinkedHashMap<>())
                    .merge(sourceKey, fact.getQuantity(), BigDecimal::add);
        }
        if (!samePhysicalQuantities(command.getExpectedPhysicalQuantities(), actual)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
    }

    private String physicalSourceKey(CostActualFact fact) {
        return Objects.requireNonNullElse(fact.getWarehouseId(), 0L) + "|"
                + Objects.requireNonNullElse(fact.getPositionId(), 0L) + "|"
                + Objects.requireNonNullElse(fact.getSystemBatchNo(), "") + "|"
                + Objects.requireNonNullElse(fact.getExternalBatchNo(), "");
    }

    private boolean samePhysicalQuantities(Map<String, Map<String, BigDecimal>> expected,
                                           Map<String, Map<String, BigDecimal>> actual) {
        if (!expected.keySet().equals(actual.keySet())) {
            return false;
        }
        for (Map.Entry<String, Map<String, BigDecimal>> entry : expected.entrySet()) {
            if (!matchesPhysicalQuantities(entry.getValue(), actual.get(entry.getKey()))) {
                return false;
            }
        }
        return true;
    }

    /**
     * 期望带批次的来源键精确匹配；期望批次为空的来源键不约束批次维度，
     * 同仓位的实际事实先消费精确键后按仓位聚合比较数量。
     * 批次关闭盘点的仓位级期望经 WMS 分配展开后事实自然携带真实批次，仍需通过校验。
     */
    private boolean matchesPhysicalQuantities(Map<String, BigDecimal> expectedSources,
                                              Map<String, BigDecimal> actualSources) {
        Map<String, BigDecimal> remaining = new LinkedHashMap<>(actualSources);
        Map<String, BigDecimal> expectedByPosition = new LinkedHashMap<>();
        for (Map.Entry<String, BigDecimal> expected : expectedSources.entrySet()) {
            if (physicalSourceHasBatch(expected.getKey())) {
                BigDecimal actualQuantity = remaining.remove(expected.getKey());
                if (actualQuantity == null || !decimalEquals(expected.getValue(), actualQuantity)) {
                    return false;
                }
            } else {
                expectedByPosition.merge(physicalPositionKey(expected.getKey()), expected.getValue(),
                        BigDecimal::add);
            }
        }
        Map<String, BigDecimal> actualByPosition = new LinkedHashMap<>();
        remaining.forEach((key, quantity) -> actualByPosition.merge(physicalPositionKey(key), quantity,
                BigDecimal::add));
        return expectedByPosition.keySet().equals(actualByPosition.keySet())
                && expectedByPosition.entrySet().stream().allMatch(entry ->
                decimalEquals(entry.getValue(), actualByPosition.get(entry.getKey())));
    }

    /**
     * 物理来源键 warehouseId|positionId|systemBatchNo|externalBatchNo 的批次位是否有值。
     */
    private boolean physicalSourceHasBatch(String sourceKey) {
        String[] parts = sourceKey.split("\\|", -1);
        return parts.length == 4 && !(parts[2].isEmpty() && parts[3].isEmpty());
    }

    private String physicalPositionKey(String sourceKey) {
        String[] parts = sourceKey.split("\\|", -1);
        return parts[0] + "|" + parts[1] + "||";
    }

    private boolean validAction(CostEventType eventType, Integer actionType) {
        if (eventType == CostEventType.INBOUND || eventType == CostEventType.RETURN_INBOUND) {
            return Objects.equals(actionType, 3);
        }
        if (eventType == CostEventType.REVERSE_INBOUND) {
            return Objects.equals(actionType, 4);
        }
        if (eventType == CostEventType.OUTBOUND) {
            return Objects.equals(actionType, 9);
        }
        return eventType == CostEventType.REVERSE_OUTBOUND && Objects.equals(actionType, 10);
    }

    private boolean validFactDimension(CostActualFact fact) {
        if (Objects.equals(fact.getCostScopeType(), 0)) {
            return Objects.equals(Objects.requireNonNullElse(fact.getRelatedOrderType(), 0), 0)
                    && Objects.equals(Objects.requireNonNullElse(fact.getRelatedOrderId(), 0L), 0L)
                    && Objects.equals(Objects.requireNonNullElse(fact.getRelatedOrderLineId(), 0L), 0L);
        }
        return Objects.equals(fact.getCostScopeType(), 1) && fact.getRelatedOrderType() != null
                && fact.getRelatedOrderType() > 0 && fact.getRelatedOrderId() != null
                && fact.getRelatedOrderId() > 0 && fact.getRelatedOrderLineId() != null
                && fact.getRelatedOrderLineId() > 0;
    }

    private int selectedMethod(CostEventCommand command) {
        return Boolean.TRUE.equals(sysParamSettingService.getBooleanValue(SysParamKeyEnum.COST_CAL_TYPE,
                command.getOrgId())) ? COST_METHOD_FIFO : COST_METHOD_MWAM;
    }

    private String digest(CostActualFact fact) {
        String value = JSON.toJSONString(fact);
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (byte item : bytes) {
                result.append(String.format("%02x", item));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256不可用", exception);
        }
    }
}
