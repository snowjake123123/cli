package com.huake.erp.wms.service.inv;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.util.OrgBaseCurrencyContext;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.dao.WmsInventoryCostLayerMapper;
import com.huake.erp.wms.entity.WmsInvIbdRecord;
import com.huake.erp.wms.entity.WmsInventoryCostLayer;
import com.huake.erp.wms.service.inv.model.InventoryCostDimension;
import com.huake.erp.wms.service.inv.model.InventoryCostLayerChange;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 库存成本层服务
 *
 * @author 杨海生
 * @since 2026-08-10
 */
@Slf4j
@Service
public class WmsInventoryCostLayerService extends ServiceImpl<WmsInventoryCostLayerMapper, WmsInventoryCostLayer> {

    private static final int COST_METHOD_FIFO = 1;
    private static final int STANDARD_WAREHOUSE_TYPE = 1;
    private static final int PUBLIC_COST_SCOPE = 0;
    private static final int SPECIAL_COST_SCOPE = 1;
    private static final int LAYER_STATUS_ACTIVE = 0;
    private static final int LAYER_STATUS_CONSUMED = 1;
    private static final int LAYER_STATUS_REVERSED = 2;
    private static final int COST_SCALE = 6;

    /**
     * 同源最新版本过滤条件：同一 sourceKey 只允许最新 costVersion 参与消费和调价定位。
     * 版本追加调价（期初设置、老数据同步）会保留旧版本层的审计记录，
     * 不过滤会导致同源新旧版本剩余量重复计价；source_key 为空的存量层不受影响。
     */
    private static final String SAME_SOURCE_LATEST_VERSION_SQL =
            "(source_key IS NULL OR cost_version = (SELECT MAX(t2.cost_version) FROM wms_inventory_cost_layer t2"
                    + " WHERE t2.source_key = wms_inventory_cost_layer.source_key"
                    + " AND t2.tenant_id = {0} AND t2.org_id = {1} AND t2.delete_flag = 0))";

    /**
     * 按盘盈批次批量查找最近有效实收成本。
     * 查询顺序为当前库存类型同批次、当前库存类型最近实收、标品库存最近实收。
     *
     * @param command 盘盈批次取价条件
     * @return 每个盘盈批次对应的最近成本价
     */
    public Map<ProfitCostPriceKey, ProfitCostPriceResult> findLatestProfitPrices(ProfitCostPriceQueryCommand command) {
        if (command == null || command.keys() == null || command.keys().isEmpty()) {
            return new HashMap<>();
        }
        Set<Long> skuIds = command.keys().stream().map(ProfitCostPriceKey::skuPdId).collect(Collectors.toSet());
        Set<Integer> warehouseTypes = Objects.equals(command.warehouseType(), STANDARD_WAREHOUSE_TYPE)
                ? Set.of(STANDARD_WAREHOUSE_TYPE)
                : Set.of(command.warehouseType(), STANDARD_WAREHOUSE_TYPE);
        List<WmsInventoryCostLayer> layers = listLatestPriceCandidates(
                command.tenantId(), command.orgId(), skuIds, warehouseTypes);
        return selectLatestProfitPrices(command, layers);
    }

    /**
     * 批量查找标品 SKU 最近有效实收单价。
     *
     * @param skuPdIds SKU 产品 ID 集合
     * @return SKU 产品 ID 对应的最近实收单价，未命中的 SKU 不返回
     */
    public Map<Long, BigDecimal> findLatestStandardReceiptUnitPrices(Set<Long> skuPdIds) {
        if (skuPdIds == null || skuPdIds.isEmpty()) {
            return new HashMap<>();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<WmsInventoryCostLayer> layers = listLatestPriceCandidates(
                simpleUser.getTenantId(), simpleUser.getOrgId(), skuPdIds, Set.of(STANDARD_WAREHOUSE_TYPE));
        Map<Long, BigDecimal> prices = new LinkedHashMap<>();
        for (WmsInventoryCostLayer layer : layers) {
            if (hasValidUnitCost(layer)) {
                prices.putIfAbsent(layer.getSkuPdId(), layer.getUnitCost());
            }
        }
        return prices;
    }

    private List<WmsInventoryCostLayer> listLatestPriceCandidates(
            Long tenantId, Long orgId, Set<Long> skuPdIds, Set<Integer> warehouseTypes) {
        return list(new LambdaQueryWrapper<WmsInventoryCostLayer>()
                .eq(WmsInventoryCostLayer::getTenantId, tenantId)
                .eq(WmsInventoryCostLayer::getOrgId, orgId)
                .in(WmsInventoryCostLayer::getSkuPdId, skuPdIds)
                .in(WmsInventoryCostLayer::getWarehouseType, warehouseTypes)
                .eq(WmsInventoryCostLayer::getCostMethod, COST_METHOD_FIFO)
                .in(WmsInventoryCostLayer::getStatus, LAYER_STATUS_ACTIVE, LAYER_STATUS_CONSUMED)
                .eq(WmsInventoryCostLayer::getDeleteFlag, 0)
                .orderByDesc(WmsInventoryCostLayer::getEffectiveAt)
                .orderByDesc(WmsInventoryCostLayer::getId));
    }

    /**
     * 查询指定成本维度下可消费的 FIFO 成本层。
     *
     * @param dimension 成本核算维度
     * @param limit 最大返回层数
     * @return 按生效时间和层 ID 正序排列的活跃成本层
     */
    public List<WmsInventoryCostLayer> listConsumableLayers(InventoryCostDimension dimension, Integer limit) {
        InventoryCostDimension normalized = normalizeDimension(dimension);
        if (limit == null || limit <= 0 || limit > 1000) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return list(new LambdaQueryWrapper<WmsInventoryCostLayer>()
                .eq(WmsInventoryCostLayer::getOrgId, simpleUser.getOrgId())
                .eq(WmsInventoryCostLayer::getTenantId, simpleUser.getTenantId())
                .eq(WmsInventoryCostLayer::getSkuPdId, normalized.skuPdId())
                .eq(WmsInventoryCostLayer::getWarehouseType, normalized.warehouseType())
                .eq(WmsInventoryCostLayer::getCostScopeType, normalized.costScopeType())
                .eq(WmsInventoryCostLayer::getRelatedOrderType, normalized.relatedOrderType())
                .eq(WmsInventoryCostLayer::getRelatedOrderId, normalized.relatedOrderId())
                .eq(WmsInventoryCostLayer::getRelatedOrderLineId, normalized.relatedOrderLineId())
                .eq(WmsInventoryCostLayer::getCostMethod, COST_METHOD_FIFO)
                .eq(WmsInventoryCostLayer::getStatus, LAYER_STATUS_ACTIVE)
                .gt(WmsInventoryCostLayer::getRemainingQty, BigDecimal.ZERO)
                .eq(WmsInventoryCostLayer::getDeleteFlag, 0)
                .apply(SAME_SOURCE_LATEST_VERSION_SQL, simpleUser.getTenantId(), simpleUser.getOrgId())
                .orderByAsc(WmsInventoryCostLayer::getEffectiveAt)
                .orderByAsc(WmsInventoryCostLayer::getId)
                .last("LIMIT " + limit));
    }

    /**
     * 查询指定成本维度下全部可消费 FIFO 成本层。
     *
     * @param dimension 成本核算维度
     * @return 按生效时间和层 ID 正序排列的活跃成本层
     */
    public List<WmsInventoryCostLayer> listConsumableLayers(InventoryCostDimension dimension) {
        InventoryCostDimension normalized = normalizeDimension(dimension);
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return list(new LambdaQueryWrapper<WmsInventoryCostLayer>()
                .eq(WmsInventoryCostLayer::getOrgId, user.getOrgId())
                .eq(WmsInventoryCostLayer::getTenantId, user.getTenantId())
                .eq(WmsInventoryCostLayer::getSkuPdId, normalized.skuPdId())
                .eq(WmsInventoryCostLayer::getWarehouseType, normalized.warehouseType())
                .eq(WmsInventoryCostLayer::getCostScopeType, normalized.costScopeType())
                .eq(WmsInventoryCostLayer::getRelatedOrderType, normalized.relatedOrderType())
                .eq(WmsInventoryCostLayer::getRelatedOrderId, normalized.relatedOrderId())
                .eq(WmsInventoryCostLayer::getRelatedOrderLineId, normalized.relatedOrderLineId())
                .eq(WmsInventoryCostLayer::getCostMethod, COST_METHOD_FIFO)
                .eq(WmsInventoryCostLayer::getStatus, LAYER_STATUS_ACTIVE)
                .gt(WmsInventoryCostLayer::getRemainingQty, BigDecimal.ZERO)
                .eq(WmsInventoryCostLayer::getDeleteFlag, 0)
                .apply(SAME_SOURCE_LATEST_VERSION_SQL, user.getTenantId(), user.getOrgId())
                .orderByAsc(WmsInventoryCostLayer::getEffectiveAt)
                .orderByAsc(WmsInventoryCostLayer::getId));
    }

    /**
     * 查询 SKU 在指定库存类型集合下的公共剩余 FIFO 成本层，供期初调价定位可调价层。
     * 含同源最新版本过滤，历史版本层不参与调价与加权均价。
     *
     * @param skuPdId SKU 产品 ID
     * @param warehouseTypes 库存类型集合
     * @return 按生效时间和层 ID 正序排列的公共剩余成本层
     */
    public List<WmsInventoryCostLayer> listPublicRemainingLayers(Long skuPdId, Set<Integer> warehouseTypes) {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return list(new LambdaQueryWrapper<WmsInventoryCostLayer>()
                .eq(WmsInventoryCostLayer::getOrgId, simpleUser.getOrgId())
                .eq(WmsInventoryCostLayer::getTenantId, simpleUser.getTenantId())
                .eq(WmsInventoryCostLayer::getSkuPdId, skuPdId)
                .in(WmsInventoryCostLayer::getWarehouseType, warehouseTypes)
                .eq(WmsInventoryCostLayer::getCostScopeType, PUBLIC_COST_SCOPE)
                .eq(WmsInventoryCostLayer::getRelatedOrderType, 0)
                .eq(WmsInventoryCostLayer::getRelatedOrderId, 0L)
                .eq(WmsInventoryCostLayer::getRelatedOrderLineId, 0L)
                .eq(WmsInventoryCostLayer::getCostMethod, COST_METHOD_FIFO)
                .eq(WmsInventoryCostLayer::getStatus, LAYER_STATUS_ACTIVE)
                .gt(WmsInventoryCostLayer::getRemainingQty, BigDecimal.ZERO)
                .eq(WmsInventoryCostLayer::getDeleteFlag, 0)
                .apply(SAME_SOURCE_LATEST_VERSION_SQL, simpleUser.getTenantId(), simpleUser.getOrgId())
                .orderByAsc(WmsInventoryCostLayer::getEffectiveAt)
                .orderByAsc(WmsInventoryCostLayer::getId));
    }

    /**
     * 按 WMS 入库事实查询成本层，供专项 FIFO 和逆向业务定位。
     *
     * @param movementId WMS 库存变动 ID
     * @param movementDetailId WMS 库存变动明细 ID
     * @return 对应成本层
     */
    public List<WmsInventoryCostLayer> findBySourceMovementDetail(Long movementId, Long movementDetailId) {
        if (!JHLongUtil.isNotNullOrZero(movementId) || !JHLongUtil.isNotNullOrZero(movementDetailId)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return list(new LambdaQueryWrapper<WmsInventoryCostLayer>()
                .eq(WmsInventoryCostLayer::getOrgId, simpleUser.getOrgId())
                .eq(WmsInventoryCostLayer::getTenantId, simpleUser.getTenantId())
                .eq(WmsInventoryCostLayer::getSourceWmsInventoryMovementId, movementId)
                .eq(WmsInventoryCostLayer::getSourceWmsInventoryMovementDetailId, movementDetailId)
                .eq(WmsInventoryCostLayer::getCostMethod, COST_METHOD_FIFO)
                .eq(WmsInventoryCostLayer::getDeleteFlag, 0));
    }

    /**
     * 读取成功补修审计绑定的历史公共FIFO拆转层，保留成本来源与物理实收的区别。
     *
     * @param dimension 当前专项成本维度
     * @param movementId 物理实收流水
     * @param movementDetailId 物理实收流水明细
     * @return 当前订单与实收需求均可证明的成本层；普通来源不进入此分支
     */
    public List<WmsInventoryCostLayer> findHistoricalScopeTransferLayers(InventoryCostDimension dimension,
                                                                       Long movementId, Long movementDetailId) {
        if (!JHLongUtil.isNotNullOrZero(movementId) || !JHLongUtil.isNotNullOrZero(movementDetailId)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
        }
        InventoryCostDimension normalized = normalizeDimension(dimension);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<Long> ids = baseMapper.historicalScopeLayerIds(normalized, movementId, movementDetailId,
                simpleUser.getTenantId(), simpleUser.getOrgId());
        List<WmsInventoryCostLayer> layers = findCurrentLayers(ids);
        log.debug("读取历史公共成本拆转来源 sku={} receipt={} layers={}",
                normalized.skuPdId(), movementDetailId, layers.size());
        return layers;
    }

    /**
     * 按主键批量查询当前组织成本层。
     *
     * @param layerIds 成本层 ID
     * @return 当前组织有效成本层
     */
    public List<WmsInventoryCostLayer> findCurrentLayers(List<Long> layerIds) {
        if (layerIds == null || layerIds.isEmpty()) {
            return List.of();
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return list(new LambdaQueryWrapper<WmsInventoryCostLayer>()
                .in(WmsInventoryCostLayer::getId, layerIds)
                .eq(WmsInventoryCostLayer::getOrgId, user.getOrgId())
                .eq(WmsInventoryCostLayer::getTenantId, user.getTenantId())
                .eq(WmsInventoryCostLayer::getDeleteFlag, 0));
    }

    /**
     * 批量保存普通实收对应的 FIFO 成本层。
     *
     * @param layers 待保存成本层
     * @return 已保存成本层
     */
    public List<WmsInventoryCostLayer> saveReceiptLayers(List<WmsInventoryCostLayer> layers) {
        if (layers == null || layers.isEmpty()) {
            return List.of();
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<String> sourceKeys = layers.stream().map(WmsInventoryCostLayer::getSourceKey).distinct().toList();
        List<WmsInventoryCostLayer> existing = list(new LambdaQueryWrapper<WmsInventoryCostLayer>()
                .eq(WmsInventoryCostLayer::getOrgId, simpleUser.getOrgId())
                .eq(WmsInventoryCostLayer::getTenantId, simpleUser.getTenantId())
                .in(WmsInventoryCostLayer::getSourceKey, sourceKeys)
                .eq(WmsInventoryCostLayer::getCostMethod, COST_METHOD_FIFO)
                .eq(WmsInventoryCostLayer::getDeleteFlag, 0));
        if (!existing.isEmpty()) {
            if (existing.size() != layers.size() || !existing.stream().map(WmsInventoryCostLayer::getSourceKey)
                    .collect(Collectors.toSet()).equals(new java.util.HashSet<>(sourceKeys))) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
            }
            return existing;
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        LocalDateTime now = LocalDateTime.now();
        layers.forEach(layer -> initializeReceiptLayer(layer, user, now));
        saveBatch(layers);
        return layers;
    }

    /**
     * 批量 CAS 消费或恢复 FIFO 成本层。
     *
     * @param changes 成本层变更计划
     * @return 更新后的成本层
     */
    public List<WmsInventoryCostLayer> consumeLayersByPlan(List<InventoryCostLayerChange> changes) {
        return applyLayerChanges(changes);
    }

    /**
     * 按原结转明细批量恢复 FIFO 成本层。
     *
     * @param changes 成本层恢复计划
     * @return 更新后的成本层
     */
    public List<WmsInventoryCostLayer> restoreLayersByPlan(List<InventoryCostLayerChange> changes) {
        return applyLayerChanges(changes);
    }

    /**
     * 按变化量消费或恢复 FIFO 成本层余额。
     *
     * @param layerId 成本层 ID
     * @param quantityDelta 剩余数量变化量，消费为负数、恢复为正数
     * @param amountDelta 剩余金额变化量，消费为负数、恢复为正数
     * @return 更新后的成本层
     */
    public WmsInventoryCostLayer changeRemainingBalance(Long layerId, BigDecimal quantityDelta,
                                                         BigDecimal amountDelta) {
        validateLayerChange(layerId, quantityDelta, amountDelta);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        WmsInventoryCostLayer layer = findCurrentLayer(layerId, simpleUser);
        if (layer == null || Objects.equals(layer.getStatus(), LAYER_STATUS_REVERSED)
                || !Objects.equals(layer.getCostMethod(), COST_METHOD_FIFO)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
        }

        BigDecimal oldQuantity = normalizeAmount(layer.getRemainingQty());
        BigDecimal oldAmount = normalizeAmount(layer.getRemainingAmount());
        BigDecimal newQuantity = normalizeAmount(oldQuantity.add(quantityDelta));
        BigDecimal newAmount = normalizeAmount(oldAmount.add(amountDelta));
        validateLayerBalance(layer, newQuantity, newAmount);
        if (newQuantity.signum() == 0) {
            newAmount = BigDecimal.ZERO.setScale(COST_SCALE, RoundingMode.HALF_UP);
        }

        Integer oldStatus = layer.getStatus();
        Long oldVersion = Objects.requireNonNullElse(layer.getVersion(), 0L);
        layer.setRemainingQty(newQuantity);
        layer.setRemainingAmount(newAmount);
        layer.setStatus(newQuantity.signum() == 0 ? LAYER_STATUS_CONSUMED : LAYER_STATUS_ACTIVE);
        layer.setUpdateBy(simpleUser.getUserId());
        layer.setUpdateTime(LocalDateTime.now());
        int updated = baseMapper.updateBalanceByVersion(layer, oldQuantity, oldAmount, oldStatus, oldVersion);
        if (updated != 1) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_CONCURRENT_CHANGED);
        }
        layer.setVersion(oldVersion + 1L);
        return layer;
    }

    /**
     * 冲销尚未被消费的完整 FIFO 成本层。
     *
     * @param layerId 成本层 ID
     * @return 已冲销成本层
     */
    public WmsInventoryCostLayer reverseUnusedLayer(Long layerId) {
        if (!JHLongUtil.isNotNullOrZero(layerId)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        WmsInventoryCostLayer layer = findCurrentLayer(layerId, simpleUser);
        if (layer == null || !Objects.equals(layer.getStatus(), LAYER_STATUS_ACTIVE)
                || !decimalEquals(layer.getRemainingQty(), layer.getOriginalQty())
                || !decimalEquals(layer.getRemainingAmount(), layer.getOriginalAmount())) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
        }

        BigDecimal oldQuantity = normalizeAmount(layer.getRemainingQty());
        BigDecimal oldAmount = normalizeAmount(layer.getRemainingAmount());
        Long oldVersion = Objects.requireNonNullElse(layer.getVersion(), 0L);
        layer.setRemainingQty(BigDecimal.ZERO.setScale(COST_SCALE, RoundingMode.HALF_UP));
        layer.setRemainingAmount(BigDecimal.ZERO.setScale(COST_SCALE, RoundingMode.HALF_UP));
        layer.setStatus(LAYER_STATUS_REVERSED);
        layer.setUpdateBy(simpleUser.getUserId());
        layer.setUpdateTime(LocalDateTime.now());
        int updated = baseMapper.updateBalanceByVersion(layer, oldQuantity, oldAmount,
                LAYER_STATUS_ACTIVE, oldVersion);
        if (updated != 1) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_CONCURRENT_CHANGED);
        }
        layer.setVersion(oldVersion + 1L);
        return layer;
    }

    Map<ProfitCostPriceKey, ProfitCostPriceResult> selectLatestProfitPrices(ProfitCostPriceQueryCommand command,
                                                                            List<WmsInventoryCostLayer> layers) {
        Map<ProfitCostPriceKey, WmsInventoryCostLayer> latestBatchPrices = new HashMap<>();
        Map<Integer, Map<Long, WmsInventoryCostLayer>> latestTypePrices = new HashMap<>();
        for (WmsInventoryCostLayer layer : layers) {
            if (!hasValidUnitCost(layer)) {
                continue;
            }
            ProfitCostPriceKey key = new ProfitCostPriceKey(layer.getSkuPdId(), layer.getWarehouseType(),
                    normalize(layer.getSystemBatchNo()), layer.getBatchSourceType(), normalize(layer.getExternalBatchNo()));
            latestBatchPrices.putIfAbsent(key, layer);
            latestTypePrices.computeIfAbsent(layer.getWarehouseType(), ignored -> new LinkedHashMap<>())
                    .putIfAbsent(layer.getSkuPdId(), layer);
        }

        Map<ProfitCostPriceKey, ProfitCostPriceResult> result = new HashMap<>();
        for (ProfitCostPriceKey requestedKey : command.keys()) {
            ProfitCostPriceKey normalizedKey = normalize(requestedKey);
            WmsInventoryCostLayer matched = latestBatchPrices.get(normalizedKey);
            if (matched == null) {
                matched = latestTypePrice(latestTypePrices, command.warehouseType(), requestedKey.skuPdId());
            }
            if (matched == null && !Objects.equals(command.warehouseType(), STANDARD_WAREHOUSE_TYPE)) {
                matched = latestTypePrice(latestTypePrices, STANDARD_WAREHOUSE_TYPE, requestedKey.skuPdId());
            }
            if (matched != null) {
                result.put(requestedKey, new ProfitCostPriceResult(matched.getUnitCost(), matched.getId(),
                        matched.getEffectiveAt(), matched.getWarehouseType()));
            }
        }
        return result;
    }

    private WmsInventoryCostLayer latestTypePrice(Map<Integer, Map<Long, WmsInventoryCostLayer>> latestTypePrices,
                                                  Integer warehouseType, Long skuPdId) {
        return latestTypePrices.getOrDefault(warehouseType, Map.of()).get(skuPdId);
    }

    private ProfitCostPriceKey normalize(ProfitCostPriceKey key) {
        return new ProfitCostPriceKey(key.skuPdId(), key.warehouseType(), normalize(key.systemBatchNo()),
                key.systemBatchType(), normalize(key.externalBatchNo()));
    }

    private boolean hasValidUnitCost(WmsInventoryCostLayer layer) {
        return layer.getUnitCost() != null && layer.getUnitCost().compareTo(BigDecimal.ZERO) >= 0;
    }

    private String normalize(String value) {
        return value == null ? "" : value;
    }

    /**
     * 将老入库成本记录同步到新成本层，保留老期初调价口径并保证重复执行幂等。
     *
     * @param records 老入库成本记录
     * @return 是否保存成功
     */
    public boolean saveLegacyCostLayers(List<WmsInvIbdRecord> records) {
        List<WmsInvIbdRecord> activeRecords = records.stream()
                .filter(record -> !Boolean.FALSE.equals(record.getIsEnabled()))
                .filter(record -> record.getIbdId() != null && record.getOperateCount() != null
                        && record.getOperateCount().compareTo(BigDecimal.ZERO) > 0)
                .toList();
        if (activeRecords.isEmpty()) {
            return true;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<String> sourceKeys = activeRecords.stream().map(this::legacySourceKey).toList();
        Map<String, WmsInventoryCostLayer> latestBySource = list(new LambdaQueryWrapper<WmsInventoryCostLayer>()
                .eq(WmsInventoryCostLayer::getOrgId, simpleUser.getOrgId())
                .eq(WmsInventoryCostLayer::getSourceType, 0)
                .in(WmsInventoryCostLayer::getSourceKey, sourceKeys)
                .eq(WmsInventoryCostLayer::getDeleteFlag, 0)).stream()
                .collect(Collectors.toMap(WmsInventoryCostLayer::getSourceKey, layer -> layer,
                        (left, right) -> Objects.requireNonNullElse(left.getCostVersion(), 0L)
                                >= Objects.requireNonNullElse(right.getCostVersion(), 0L) ? left : right));
        LocalDateTime now = LocalDateTime.now();
        List<WmsInventoryCostLayer> layers = activeRecords.stream().filter(record -> {
            WmsInventoryCostLayer latest = latestBySource.get(legacySourceKey(record));
            return latest == null || !sameLegacyCostLayer(latest, record);
        }).map(record -> {
            String sourceKey = legacySourceKey(record);
            WmsInventoryCostLayer latest = latestBySource.get(sourceKey);
            WmsInventoryCostLayer layer = new WmsInventoryCostLayer();
            long layerId = IdWorker.getId();
            // 层编号依赖成本层主键，批量保存前预生成雪花 ID。
            layer.setId(layerId);
            layer.setLayerNo("L" + layerId);
            layer.setCreateTime(now);
            layer.setCreateBy(simpleUser.getUserId());
            layer.setCostVersion(latest == null ? 1L
                    : Objects.requireNonNullElse(latest.getCostVersion(), 0L) + 1L);
            layer.setVersion(0L);
            BigDecimal unitCost = Objects.requireNonNullElse(record.getUnitPrice(), BigDecimal.ZERO);
            BigDecimal amount = record.getCost() == null
                    ? unitCost.multiply(record.getOperateCount()) : record.getCost();
            layer.setPdId(record.getPdId());
            layer.setSkuPdId(record.getSkuPdId());
            layer.setCostScopeType(0);
            layer.setRelatedOrderType(0);
            layer.setRelatedOrderId(0L);
            layer.setRelatedOrderLineId(0L);
            layer.setCostMethod(1);
            layer.setSourceType(0);
            layer.setSourceKey(sourceKey);
            layer.setLegacyIbdId(record.getIbdId());
            layer.setSourceWmsInventoryMovementId(0L);
            layer.setSourceWmsInventoryMovementDetailId(0L);
            layer.setInboundBillType(BizSourceBillTypeEnum.NONE.getValue());
            layer.setInboundBillId(Objects.requireNonNullElse(record.getRelationId(), 0L));
            layer.setInboundBillLineId(record.getIbdId());
            layer.setInboundBillCreatorId(0L);
            LocalDateTime effectiveAt = record.getOperateTime() == null
                    ? now : record.getOperateTime().toLocalDateTime();
            layer.setSourceEffectiveAt(effectiveAt);
            layer.setEffectiveAt(effectiveAt);
            layer.setOriginalQty(record.getOperateCount());
            layer.setRemainingQty(record.getOperateCount());
            layer.setOriginalAmount(amount);
            layer.setRemainingAmount(amount);
            layer.setUnitCost(unitCost);
            layer.setCurrency(OrgBaseCurrencyContext.currentBaseCurrency());
            layer.setStatus(0);
            layer.setDeleteFlag(0);
            layer.setUpdateBy(simpleUser.getUserId());
            layer.setUpdateTime(now);
            layer.setOrgId(simpleUser.getOrgId());
            layer.setTenantId(simpleUser.getTenantId());
            return layer;
        }).toList();
        // 同一来源调价追加版本，不能覆盖已被历史 FIFO 或报表引用的成本层。
        return layers.isEmpty() || saveBatch(layers);
    }

    private boolean sameLegacyCostLayer(WmsInventoryCostLayer latest, WmsInvIbdRecord record) {
        BigDecimal unitCost = Objects.requireNonNullElse(record.getUnitPrice(), BigDecimal.ZERO);
        BigDecimal amount = record.getCost() == null
                ? unitCost.multiply(record.getOperateCount()) : record.getCost();
        return decimalEquals(latest.getUnitCost(), unitCost)
                && decimalEquals(latest.getOriginalQty(), record.getOperateCount())
                && decimalEquals(latest.getOriginalAmount(), amount)
                && Objects.equals(latest.getPdId(), record.getPdId())
                && Objects.equals(latest.getSkuPdId(), record.getSkuPdId())
                && Objects.equals(latest.getInboundBillId(), Objects.requireNonNullElse(record.getRelationId(), 0L));
    }

    private boolean decimalEquals(BigDecimal left, BigDecimal right) {
        return left != null && right != null && left.compareTo(right) == 0;
    }

    private WmsInventoryCostLayer findCurrentLayer(Long layerId, SimpleUserInfo simpleUser) {
        return getOne(new LambdaQueryWrapper<WmsInventoryCostLayer>()
                .eq(WmsInventoryCostLayer::getId, layerId)
                .eq(WmsInventoryCostLayer::getOrgId, simpleUser.getOrgId())
                .eq(WmsInventoryCostLayer::getTenantId, simpleUser.getTenantId())
                .eq(WmsInventoryCostLayer::getDeleteFlag, 0), false);
    }

    private InventoryCostDimension normalizeDimension(InventoryCostDimension dimension) {
        if (dimension == null || !JHLongUtil.isNotNullOrZero(dimension.pdId())
                || !JHLongUtil.isNotNullOrZero(dimension.skuPdId()) || dimension.warehouseType() == null
                || dimension.warehouseType() < 1 || dimension.warehouseType() > 4) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID);
        }
        if (Objects.equals(dimension.costScopeType(), PUBLIC_COST_SCOPE)) {
            return new InventoryCostDimension(dimension.pdId(), dimension.skuPdId(), dimension.warehouseType(),
                    PUBLIC_COST_SCOPE, 0, 0L, 0L);
        }
        if (!Objects.equals(dimension.costScopeType(), SPECIAL_COST_SCOPE) || dimension.relatedOrderType() == null
                || dimension.relatedOrderType() <= 0 || !JHLongUtil.isNotNullOrZero(dimension.relatedOrderId())
                || !JHLongUtil.isNotNullOrZero(dimension.relatedOrderLineId())) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID);
        }
        return dimension;
    }

    private void validateLayerChange(Long layerId, BigDecimal quantityDelta, BigDecimal amountDelta) {
        if (!JHLongUtil.isNotNullOrZero(layerId) || quantityDelta == null || amountDelta == null
                || (quantityDelta.signum() != 0 && amountDelta.signum() != 0
                && quantityDelta.signum() != amountDelta.signum())) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
        }
    }

    private void validateLayerBalance(WmsInventoryCostLayer layer, BigDecimal quantity, BigDecimal amount) {
        BigDecimal originalQuantity = normalizeAmount(layer.getOriginalQty());
        BigDecimal originalAmount = normalizeAmount(layer.getOriginalAmount());
        if (quantity.signum() < 0 || amount.signum() < 0 || quantity.compareTo(originalQuantity) > 0
                || amount.compareTo(originalAmount) > 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
        }
    }

    private BigDecimal normalizeAmount(BigDecimal value) {
        return Objects.requireNonNullElse(value, BigDecimal.ZERO).setScale(COST_SCALE, RoundingMode.HALF_UP);
    }

    private List<WmsInventoryCostLayer> applyLayerChanges(List<InventoryCostLayerChange> changes) {
        if (changes == null || changes.isEmpty()) {
            return List.of();
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Map<Long, WmsInventoryCostLayer> currentLayers = list(new LambdaQueryWrapper<WmsInventoryCostLayer>()
                        .in(WmsInventoryCostLayer::getId, changes.stream()
                                .map(InventoryCostLayerChange::getLayerId).toList())
                        .eq(WmsInventoryCostLayer::getOrgId, user.getOrgId())
                        .eq(WmsInventoryCostLayer::getTenantId, user.getTenantId())
                        .eq(WmsInventoryCostLayer::getDeleteFlag, 0)).stream()
                .collect(Collectors.toMap(WmsInventoryCostLayer::getId, layer -> layer));
        boolean invalid = changes.stream().anyMatch(change -> {
            WmsInventoryCostLayer current = currentLayers.get(change.getLayerId());
            return current == null || change.getNewQuantity() == null || change.getNewAmount() == null
                    || change.getNewQuantity().signum() < 0 || change.getNewAmount().signum() < 0
                    || change.getNewQuantity().compareTo(current.getOriginalQty()) > 0
                    || change.getNewAmount().compareTo(current.getOriginalAmount()) > 0;
        });
        if (invalid) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_LAYER_INVALID);
        }
        int updated = baseMapper.updateBalanceBatchByVersion(changes, user.getUserId(),
                user.getOrgId(), user.getTenantId());
        if (updated != changes.size()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_CONCURRENT_CHANGED);
        }
        return listByIds(changes.stream().map(InventoryCostLayerChange::getLayerId).toList());
    }

    private void initializeReceiptLayer(WmsInventoryCostLayer layer, SimpleUserInfo user, LocalDateTime now) {
        if (!JHLongUtil.isNotNullOrZero(layer.getId())) {
            layer.setId(IdWorker.getId());
        }
        layer.setLayerNo("L" + layer.getId());
        layer.setCostMethod(COST_METHOD_FIFO);
        layer.setSourceType(Objects.requireNonNullElse(layer.getSourceType(), 1));
        layer.setCostVersion(Objects.requireNonNullElse(layer.getCostVersion(), 1L));
        layer.setVersion(0L);
        layer.setStatus(LAYER_STATUS_ACTIVE);
        layer.setDeleteFlag(0);
        layer.setCreateTime(now);
        layer.setCreateBy(user.getUserId());
        layer.setUpdateBy(user.getUserId());
        layer.setUpdateTime(now);
        layer.setOrgId(user.getOrgId());
        layer.setTenantId(user.getTenantId());
        if (layer.getSourceEffectiveAt() == null) {
            layer.setSourceEffectiveAt(layer.getEffectiveAt());
        }
    }

    private String legacySourceKey(WmsInvIbdRecord record) {
        return "LEGACY_IBD:" + record.getIbdId();
    }
}
