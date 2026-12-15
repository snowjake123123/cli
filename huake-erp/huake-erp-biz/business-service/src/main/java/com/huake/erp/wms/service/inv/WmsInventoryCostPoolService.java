package com.huake.erp.wms.service.inv;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.dao.WmsInventoryCostPoolMapper;
import com.huake.erp.wms.entity.WmsInventoryCostPool;
import com.huake.erp.wms.service.inv.model.InventoryCostDimension;
import com.huake.erp.wms.service.inv.model.InventoryCostPoolChange;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 库存成本池基础服务。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Slf4j
@Service
public class WmsInventoryCostPoolService extends ServiceImpl<WmsInventoryCostPoolMapper, WmsInventoryCostPool> {

    private static final int COST_METHOD_MWAM = 0;
    private static final int COST_METHOD_FIFO = 1;
    private static final int PUBLIC_COST_SCOPE = 0;
    private static final int SPECIAL_COST_SCOPE = 1;
    private static final int COST_SCALE = 6;

    /**
     * 初始化同一成本维度的 FIFO、MWAM 双成本池。
     *
     * @param dimension 成本核算维度
     * @param currency 币种
     * @return FIFO、MWAM 成本池
     */
    @Transactional(rollbackFor = Exception.class)
    public List<WmsInventoryCostPool> initializeDualPools(InventoryCostDimension dimension, String currency) {
        // 1. 校验并标准化公共、专项成本维度
        InventoryCostDimension normalized = normalizeDimension(dimension);
        validateCurrency(currency);

        // 2. 分别初始化两套汇总池，唯一键竞争时复用已存在记录
        WmsInventoryCostPool mwamPool = initializePool(normalized, COST_METHOD_MWAM, currency);
        WmsInventoryCostPool fifoPool = initializePool(normalized, COST_METHOD_FIFO, currency);
        return List.of(mwamPool, fifoPool);
    }

    /**
     * 查询指定维度和成本方法的成本池。
     *
     * @param dimension 成本核算维度
     * @param costMethod 成本方法: 0 MWAM 1 FIFO
     * @return 成本池，不存在时返回 {@code null}
     */
    public WmsInventoryCostPool findByDimension(InventoryCostDimension dimension, Integer costMethod) {
        InventoryCostDimension normalized = normalizeDimension(dimension);
        validateCostMethod(costMethod);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return getOne(buildDimensionQuery(normalized, costMethod, simpleUser), false);
    }

    /**
     * 按数量和金额变化量更新成本池。
     *
     * @param poolId 成本池 ID
     * @param quantityDelta 成本数量变化量
     * @param amountDelta 成本金额变化量
     * @param settlementOrderKey 本次成本结转顺序键
     * @return 更新后的成本池
     */
    public WmsInventoryCostPool changeBalance(Long poolId, BigDecimal quantityDelta, BigDecimal amountDelta,
                                               String settlementOrderKey) {
        validateBalanceChange(poolId, quantityDelta, amountDelta, settlementOrderKey);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        WmsInventoryCostPool pool = getOne(new LambdaQueryWrapper<WmsInventoryCostPool>()
                .eq(WmsInventoryCostPool::getId, poolId)
                .eq(WmsInventoryCostPool::getOrgId, simpleUser.getOrgId())
                .eq(WmsInventoryCostPool::getTenantId, simpleUser.getTenantId())
                .eq(WmsInventoryCostPool::getDeleteFlag, 0), false);
        if (pool == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID);
        }

        BigDecimal oldQuantity = normalizeAmount(pool.getCostedQty());
        BigDecimal oldAmount = normalizeAmount(pool.getTotalAmount());
        BigDecimal newQuantity = normalizeAmount(oldQuantity.add(quantityDelta));
        BigDecimal newAmount = normalizeAmount(oldAmount.add(amountDelta));
        if (newQuantity.signum() < 0 || newAmount.signum() < 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
        }
        if (newQuantity.signum() == 0) {
            newAmount = BigDecimal.ZERO.setScale(COST_SCALE, RoundingMode.HALF_UP);
        }

        pool.setCostedQty(newQuantity);
        pool.setTotalAmount(newAmount);
        pool.setAverageUnitCost(calculateAverageCost(pool.getCostMethod(), newQuantity, newAmount));
        pool.setLastSettlementOrderKey(settlementOrderKey);
        pool.setUpdateBy(simpleUser.getUserId());
        pool.setUpdateTime(LocalDateTime.now());
        int updated = baseMapper.updateBalanceByVersion(pool, oldQuantity, oldAmount, pool.getVersion());
        if (updated != 1) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_CONCURRENT_CHANGED);
        }
        pool.setVersion(Objects.requireNonNullElse(pool.getVersion(), 0L) + 1L);
        return pool;
    }

    /**
     * 批量 CAS 更新成本池，保证 FIFO 汇总池和 MWAM 池在同一成本事务中同步变更。
     *
     * @param changes 成本池变更项
     * @return 更新后的成本池
     */
    public List<WmsInventoryCostPool> changeBalances(List<InventoryCostPoolChange> changes) {
        if (changes == null || changes.isEmpty()) {
            return List.of();
        }
        if (changes.stream().anyMatch(change -> change == null || change.getPoolId() == null
                || change.getOldQuantity() == null || change.getOldAmount() == null
                || change.getNewQuantity() == null || change.getNewAmount() == null
                || change.getNewQuantity().signum() < 0 || change.getNewAmount().signum() < 0)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        int updated = baseMapper.updateBalanceBatchByVersion(changes, simpleUser.getUserId(),
                simpleUser.getOrgId(), simpleUser.getTenantId());
        if (updated != changes.size()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_CONCURRENT_CHANGED);
        }
        Map<Long, WmsInventoryCostPool> pools = list(new LambdaQueryWrapper<WmsInventoryCostPool>()
                        .in(WmsInventoryCostPool::getId, changes.stream()
                                .map(InventoryCostPoolChange::getPoolId).toList())
                        .eq(WmsInventoryCostPool::getOrgId, simpleUser.getOrgId())
                        .eq(WmsInventoryCostPool::getTenantId, simpleUser.getTenantId())
                        .eq(WmsInventoryCostPool::getDeleteFlag, 0))
                .stream().collect(Collectors.toMap(WmsInventoryCostPool::getId, Function.identity()));
        return changes.stream().map(change -> pools.get(change.getPoolId())).toList();
    }

    /**
     * 按成本维度获取或初始化 FIFO、MWAM 双成本池。
     *
     * @param dimension 成本维度
     * @param currency 币种
     * @return 双成本池
     */
    public List<WmsInventoryCostPool> findOrInitializeDualPools(InventoryCostDimension dimension, String currency) {
        return initializeDualPools(dimension, currency);
    }

    /**
     * 校验成本池余额不为负，并检查 MWAM 池平均成本可计算。
     *
     * @param pools 同一成本维度的双成本池
     */
    public void validatePoolBalance(List<WmsInventoryCostPool> pools) {
        if (pools == null || pools.size() != 2 || pools.stream().anyMatch(pool -> pool == null
                || pool.getCostedQty() == null || pool.getTotalAmount() == null
                || pool.getCostedQty().signum() < 0 || pool.getTotalAmount().signum() < 0)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_BALANCE_INSUFFICIENT);
        }
    }

    private WmsInventoryCostPool initializePool(InventoryCostDimension dimension, Integer costMethod,
                                                 String currency) {
        WmsInventoryCostPool existing = findByDimension(dimension, costMethod);
        if (existing != null) {
            return existing;
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        LocalDateTime now = LocalDateTime.now();
        WmsInventoryCostPool pool = buildInitialPool(dimension, costMethod, currency, simpleUser, now);
        try {
            save(pool);
            return pool;
        } catch (DuplicateKeyException exception) {
            log.warn("成本池并发初始化冲突，skuPdId={}，warehouseType={}，costMethod={}",
                    dimension.skuPdId(), dimension.warehouseType(), costMethod);
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_CONCURRENT_CHANGED, exception);
        }
    }

    private WmsInventoryCostPool buildInitialPool(InventoryCostDimension dimension, Integer costMethod,
                                                   String currency, SimpleUserInfo simpleUser, LocalDateTime now) {
        WmsInventoryCostPool pool = new WmsInventoryCostPool();
        pool.setPdId(dimension.pdId());
        pool.setSkuPdId(dimension.skuPdId());
        pool.setWarehouseType(dimension.warehouseType());
        pool.setCostScopeType(dimension.costScopeType());
        pool.setRelatedOrderType(dimension.relatedOrderType());
        pool.setRelatedOrderId(dimension.relatedOrderId());
        pool.setRelatedOrderLineId(dimension.relatedOrderLineId());
        pool.setCostMethod(costMethod);
        pool.setCostedQty(BigDecimal.ZERO.setScale(COST_SCALE, RoundingMode.HALF_UP));
        pool.setTotalAmount(BigDecimal.ZERO.setScale(COST_SCALE, RoundingMode.HALF_UP));
        pool.setAverageUnitCost(BigDecimal.ZERO.setScale(COST_SCALE, RoundingMode.HALF_UP));
        pool.setCurrency(currency);
        pool.setVersion(0L);
        pool.setDeleteFlag(0);
        pool.setCreateTime(now);
        pool.setCreateBy(simpleUser.getUserId());
        pool.setUpdateBy(simpleUser.getUserId());
        pool.setUpdateTime(now);
        pool.setOrgId(simpleUser.getOrgId());
        pool.setTenantId(simpleUser.getTenantId());
        return pool;
    }

    private LambdaQueryWrapper<WmsInventoryCostPool> buildDimensionQuery(InventoryCostDimension dimension,
                                                                          Integer costMethod,
                                                                          SimpleUserInfo simpleUser) {
        return new LambdaQueryWrapper<WmsInventoryCostPool>()
                .eq(WmsInventoryCostPool::getOrgId, simpleUser.getOrgId())
                .eq(WmsInventoryCostPool::getTenantId, simpleUser.getTenantId())
                .eq(WmsInventoryCostPool::getSkuPdId, dimension.skuPdId())
                .eq(WmsInventoryCostPool::getWarehouseType, dimension.warehouseType())
                .eq(WmsInventoryCostPool::getCostScopeType, dimension.costScopeType())
                .eq(WmsInventoryCostPool::getRelatedOrderType, dimension.relatedOrderType())
                .eq(WmsInventoryCostPool::getRelatedOrderId, dimension.relatedOrderId())
                .eq(WmsInventoryCostPool::getRelatedOrderLineId, dimension.relatedOrderLineId())
                .eq(WmsInventoryCostPool::getCostMethod, costMethod)
                .eq(WmsInventoryCostPool::getDeleteFlag, 0);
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

    private void validateCostMethod(Integer costMethod) {
        if (!Objects.equals(costMethod, COST_METHOD_MWAM) && !Objects.equals(costMethod, COST_METHOD_FIFO)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID);
        }
    }

    private void validateCurrency(String currency) {
        if (currency == null || currency.isBlank() || currency.length() > 8) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID);
        }
    }

    private void validateBalanceChange(Long poolId, BigDecimal quantityDelta, BigDecimal amountDelta,
                                       String settlementOrderKey) {
        if (!JHLongUtil.isNotNullOrZero(poolId) || quantityDelta == null || amountDelta == null
                || settlementOrderKey == null || settlementOrderKey.isBlank()) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_DIMENSION_INVALID);
        }
    }

    private BigDecimal calculateAverageCost(Integer costMethod, BigDecimal quantity, BigDecimal amount) {
        if (!Objects.equals(costMethod, COST_METHOD_MWAM) || quantity.signum() == 0) {
            return BigDecimal.ZERO.setScale(COST_SCALE, RoundingMode.HALF_UP);
        }
        return amount.divide(quantity, COST_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal normalizeAmount(BigDecimal value) {
        return Objects.requireNonNullElse(value, BigDecimal.ZERO).setScale(COST_SCALE, RoundingMode.HALF_UP);
    }
}
