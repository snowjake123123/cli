package com.huake.erp.wms.service.inv;

import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.WmsErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.wms.dao.WmsInventoryCostSettlementMapper;
import com.huake.erp.wms.entity.WmsInventoryCostSettlement;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 库存成本结转基础服务。
 *
 * @author kimi0614
 * @since 2026-08-14
 */
@Slf4j
@Service
public class WmsInventoryCostSettlementService
        extends ServiceImpl<WmsInventoryCostSettlementMapper, WmsInventoryCostSettlement> {

    private static final int COST_METHOD_MWAM = 0;
    private static final int COST_METHOD_FIFO = 1;
    private static final int STATUS_PREPARED = 0;
    private static final int STATUS_PROCESSING = 1;
    private static final int STATUS_COMPLETED = 2;
    private static final int STATUS_REJECTED = 3;
    private static final int STATUS_MANUAL = 4;
    private static final int CURRENT_VERSION = 1;
    private static final int NORMAL_POSTING = 0;
    private static final int ORDER_KEY_MAX_LENGTH = 108;
    private static final String OWNERSHIP_CHANGE_FACT_PREFIX = "OWNERSHIP_CHANGE:";

    /**
     * 按成本事实生成可落库的顺序键，并为 FIFO 层来源键中的层 ID 预留长度。
     *
     * @param operationId 成本事件操作号
     * @param factKey WMS 实际事实键
     * @return 成本结转顺序键
     */
    public String settlementOrderKey(String operationId, String factKey) {
        String orderKey = factKey != null && factKey.startsWith(OWNERSHIP_CHANGE_FACT_PREFIX)
                ? factKey : operationId + ":" + factKey;
        return orderKey.length() <= ORDER_KEY_MAX_LENGTH ? orderKey : "FACT:" + DigestUtil.sha256Hex(orderKey);
    }

    /**
     * 返回当前键及历史键，用于重试和查询兼容既有结转记录。
     *
     * @param operationId 成本事件操作号
     * @param factKey WMS 实际事实键
     * @return 按当前优先级排列的顺序键候选
     */
    public List<String> settlementOrderKeyCandidates(String operationId, String factKey) {
        List<String> candidates = new ArrayList<>(3);
        candidates.add(settlementOrderKey(operationId, factKey));
        if (factKey != null && factKey.startsWith(OWNERSHIP_CHANGE_FACT_PREFIX)) {
            candidates.add(factKey);
        }
        candidates.add(operationId + ":" + factKey);
        return candidates.stream().filter(Objects::nonNull).distinct().toList();
    }

    /**
     * 保存同一库存事实的 FIFO、MWAM 双账结转。
     *
     * @param settlements 同一库存事实的两套成本结转
     * @return 已保存或幂等命中的双账结转
     */
    @Transactional(rollbackFor = Exception.class)
    public List<WmsInventoryCostSettlement> saveDualSettlements(List<WmsInventoryCostSettlement> settlements) {
        validateDualSettlements(settlements);
        WmsInventoryCostSettlement first = settlements.get(0);
        Long resultVersion = Objects.requireNonNullElse(first.getCostResultVersion(), 0L);
        List<WmsInventoryCostSettlement> existing = findByOrderKey(first.getSettlementOrderKey(), resultVersion);
        if (!existing.isEmpty()) {
            validateExistingPair(existing, settlements);
            // 幂等命中历史保存、尚未完成的结转时顺势补齐完成状态，只影响本次操作命中的这对记录。
            completeDualSettlements(existing);
            return existing;
        }

        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        LocalDateTime now = LocalDateTime.now();
        settlements.forEach(settlement -> initializeSettlement(settlement, simpleUser, now, resultVersion));
        try {
            saveBatch(settlements);
            // 双账计算已在保存前完成，同一事务内成对推进为已完成，之后才允许发起动作 21 成本结果同步。
            completeDualSettlements(settlements);
            return settlements;
        } catch (DuplicateKeyException exception) {
            log.warn("成本双账结转并发保存冲突，settlementOrderKey={}，costResultVersion={}",
                    first.getSettlementOrderKey(), resultVersion);
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_CONCURRENT_CHANGED, exception);
        }
    }

    /**
     * 批量保存多个库存事实的 FIFO、MWAM 双账结转。
     *
     * @param settlements 多个事实按 FIFO、MWAM 成对排列的结转记录
     * @return 已保存或幂等命中的结转记录
     */
    @Transactional(rollbackFor = Exception.class)
    public List<WmsInventoryCostSettlement> saveDualSettlementGroups(
            List<WmsInventoryCostSettlement> settlements) {
        if (settlements == null || settlements.isEmpty() || settlements.size() % 2 != 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        for (int index = 0; index < settlements.size(); index += 2) {
            validateDualSettlements(settlements.subList(index, index + 2));
        }
        Set<String> keys = settlements.stream().map(WmsInventoryCostSettlement::getSettlementOrderKey)
                .collect(Collectors.toSet());
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        List<WmsInventoryCostSettlement> existing = list(new LambdaQueryWrapper<WmsInventoryCostSettlement>()
                .eq(WmsInventoryCostSettlement::getOrgId, user.getOrgId())
                .eq(WmsInventoryCostSettlement::getTenantId, user.getTenantId())
                .in(WmsInventoryCostSettlement::getSettlementOrderKey, keys)
                .eq(WmsInventoryCostSettlement::getCostResultVersion, 0L)
                .eq(WmsInventoryCostSettlement::getCurrentFlag, CURRENT_VERSION)
                .eq(WmsInventoryCostSettlement::getDeleteFlag, 0));
        if (!existing.isEmpty()) {
            if (existing.size() != settlements.size()) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            validateExistingGroups(existing, settlements);
            // 幂等命中历史保存、尚未完成的结转时顺势补齐完成状态，只影响本次操作命中的成对记录。
            completeDualSettlements(existing);
            return existing;
        }
        LocalDateTime now = LocalDateTime.now();
        settlements.forEach(item -> initializeSettlement(item, user, now, 0L));
        try {
            saveBatch(settlements);
            // 双账计算已在保存前完成，同一事务内成对推进为已完成，之后才允许发起动作 21 成本结果同步。
            completeDualSettlements(settlements);
            return settlements;
        } catch (DuplicateKeyException exception) {
            log.warn("成本双账批量保存并发冲突，settlementKeys={}", keys);
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_CONCURRENT_CHANGED, exception);
        }
    }

    /**
     * 查询当前组织指定顺序键和结果版本的双账结转。
     *
     * @param settlementOrderKey 成本结转顺序键
     * @param costResultVersion 成本结果版本
     * @return 当前有效的 FIFO、MWAM 结转
     */
    public List<WmsInventoryCostSettlement> findByOrderKey(String settlementOrderKey, Long costResultVersion) {
        if (settlementOrderKey == null || settlementOrderKey.isBlank() || costResultVersion == null
                || costResultVersion < 0) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        return list(new LambdaQueryWrapper<WmsInventoryCostSettlement>()
                .eq(WmsInventoryCostSettlement::getOrgId, simpleUser.getOrgId())
                .eq(WmsInventoryCostSettlement::getTenantId, simpleUser.getTenantId())
                .eq(WmsInventoryCostSettlement::getSettlementOrderKey, settlementOrderKey)
                .eq(WmsInventoryCostSettlement::getCostResultVersion, costResultVersion)
                .eq(WmsInventoryCostSettlement::getCurrentFlag, CURRENT_VERSION)
                .eq(WmsInventoryCostSettlement::getDeleteFlag, 0)
                .orderByAsc(WmsInventoryCostSettlement::getCostMethod));
    }

    /**
     * 查询当前有效的双账结转。
     *
     * @param settlementOrderKey 结转稳定键
     * @return FIFO、MWAM 结转
     */
    public List<WmsInventoryCostSettlement> findCurrentDualBySettlementOrderKey(String settlementOrderKey) {
        return findByOrderKey(settlementOrderKey, 0L);
    }

    /**
     * 批量查询多个 WMS 库存事实的当前双账结转。
     *
     * @param settlementOrderKeys 结转稳定键
     * @return 当前有效结转
     */
    public List<WmsInventoryCostSettlement> findCurrentByOrderKeys(List<String> settlementOrderKeys) {
        if (settlementOrderKeys == null || settlementOrderKeys.isEmpty()) {
            return List.of();
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return list(new LambdaQueryWrapper<WmsInventoryCostSettlement>()
                .eq(WmsInventoryCostSettlement::getOrgId, user.getOrgId())
                .eq(WmsInventoryCostSettlement::getTenantId, user.getTenantId())
                .in(WmsInventoryCostSettlement::getSettlementOrderKey, settlementOrderKeys)
                .eq(WmsInventoryCostSettlement::getCostResultVersion, 0L)
                .eq(WmsInventoryCostSettlement::getCurrentFlag, CURRENT_VERSION)
                .eq(WmsInventoryCostSettlement::getDeleteFlag, 0)
                .orderByAsc(WmsInventoryCostSettlement::getSettlementOrderKey)
                .orderByAsc(WmsInventoryCostSettlement::getCostMethod));
    }

    /**
     * 查询某个 WMS 库存事实的当前双账结转。
     *
     * @param movementId WMS 库存变动 ID
     * @param movementDetailId WMS 库存变动明细 ID
     * @return 当前双账结转
     */
    public List<WmsInventoryCostSettlement> findCurrentByMovementDetail(Long movementId, Long movementDetailId) {
        if (!JHLongUtil.isNotNullOrZero(movementId) || !JHLongUtil.isNotNullOrZero(movementDetailId)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return list(new LambdaQueryWrapper<WmsInventoryCostSettlement>()
                .eq(WmsInventoryCostSettlement::getOrgId, user.getOrgId())
                .eq(WmsInventoryCostSettlement::getTenantId, user.getTenantId())
                .eq(WmsInventoryCostSettlement::getWmsInventoryMovementId, movementId)
                .eq(WmsInventoryCostSettlement::getWmsInventoryMovementDetailId, movementDetailId)
                .eq(WmsInventoryCostSettlement::getCurrentFlag, CURRENT_VERSION)
                .eq(WmsInventoryCostSettlement::getDeleteFlag, 0)
                .orderByAsc(WmsInventoryCostSettlement::getCostMethod));
    }

    /**
     * 批量查询多个原 WMS 库存变动明细的当前双账结转。
     *
     * @param detailIdsByMovement 原库存变动 ID 与明细 ID 集合
     * @return 当前有效结转
     */
    public List<WmsInventoryCostSettlement> findCurrentByMovementDetails(
            Map<Long, List<Long>> detailIdsByMovement) {
        if (detailIdsByMovement == null || detailIdsByMovement.isEmpty()
                || detailIdsByMovement.entrySet().stream().anyMatch(entry ->
                !JHLongUtil.isNotNullOrZero(entry.getKey()) || entry.getValue() == null
                        || entry.getValue().isEmpty()
                        || entry.getValue().stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id)))) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        LambdaQueryWrapper<WmsInventoryCostSettlement> query =
                new LambdaQueryWrapper<WmsInventoryCostSettlement>()
                        .eq(WmsInventoryCostSettlement::getOrgId, user.getOrgId())
                        .eq(WmsInventoryCostSettlement::getTenantId, user.getTenantId())
                        .eq(WmsInventoryCostSettlement::getCurrentFlag, CURRENT_VERSION)
                        .eq(WmsInventoryCostSettlement::getDeleteFlag, 0)
                        .and(nested -> {
                            boolean first = true;
                            for (Map.Entry<Long, List<Long>> entry : detailIdsByMovement.entrySet()) {
                                if (!first) {
                                    nested.or();
                                }
                                nested.eq(WmsInventoryCostSettlement::getWmsInventoryMovementId, entry.getKey())
                                        .in(WmsInventoryCostSettlement::getWmsInventoryMovementDetailId,
                                                entry.getValue());
                                first = false;
                            }
                        })
                        .orderByAsc(WmsInventoryCostSettlement::getWmsInventoryMovementId)
                        .orderByAsc(WmsInventoryCostSettlement::getWmsInventoryMovementDetailId)
                        .orderByAsc(WmsInventoryCostSettlement::getCostMethod);
        return list(query);
    }

    /**
     * 按实际出库明细查询原出库双账结转。
     *
     * @param outboundDetailId WMS 实际出库库存明细 ID
     * @return 原出库双账结转
     */
    public List<WmsInventoryCostSettlement> findOriginalSettlements(Long outboundDetailId) {
        if (!JHLongUtil.isNotNullOrZero(outboundDetailId)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        return findOriginalSettlements(List.of(outboundDetailId));
    }

    /**
     * 按实际出库明细批量查询原出库双账结转。
     *
     * @param outboundDetailIds WMS 实际出库库存明细 ID
     * @return 原出库双账结转
     */
    public List<WmsInventoryCostSettlement> findOriginalSettlements(List<Long> outboundDetailIds) {
        if (outboundDetailIds == null || outboundDetailIds.isEmpty()
                || outboundDetailIds.stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id))) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return list(new LambdaQueryWrapper<WmsInventoryCostSettlement>()
                .eq(WmsInventoryCostSettlement::getOrgId, user.getOrgId())
                .eq(WmsInventoryCostSettlement::getTenantId, user.getTenantId())
                .in(WmsInventoryCostSettlement::getWmsOutboundInventoryDetailId,
                        outboundDetailIds.stream().distinct().toList())
                .eq(WmsInventoryCostSettlement::getCurrentFlag, CURRENT_VERSION)
                .eq(WmsInventoryCostSettlement::getDeleteFlag, 0)
                .orderByAsc(WmsInventoryCostSettlement::getWmsOutboundInventoryDetailId)
                .orderByAsc(WmsInventoryCostSettlement::getCostMethod));
    }

    /**
     * 批量查询引用指定原结转的当前逆向结转。
     *
     * @param originalSettlementIds 原成本结转 ID
     * @return 当前有效的逆向结转
     */
    public List<WmsInventoryCostSettlement> findCurrentByOriginalSettlementIds(List<Long> originalSettlementIds) {
        if (originalSettlementIds == null || originalSettlementIds.isEmpty()
                || originalSettlementIds.stream().anyMatch(id -> !JHLongUtil.isNotNullOrZero(id))) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        return list(new LambdaQueryWrapper<WmsInventoryCostSettlement>()
                .eq(WmsInventoryCostSettlement::getOrgId, user.getOrgId())
                .eq(WmsInventoryCostSettlement::getTenantId, user.getTenantId())
                .in(WmsInventoryCostSettlement::getOriginalSettlementId,
                        originalSettlementIds.stream().distinct().toList())
                .eq(WmsInventoryCostSettlement::getCurrentFlag, CURRENT_VERSION)
                .eq(WmsInventoryCostSettlement::getDeleteFlag, 0)
                .orderByAsc(WmsInventoryCostSettlement::getOriginalSettlementId)
                .orderByAsc(WmsInventoryCostSettlement::getInventoryEffectiveAt)
                .orderByAsc(WmsInventoryCostSettlement::getId));
    }

    /**
     * 使用原状态和原版本推进成本结转状态。
     *
     * @param settlementId 成本结转 ID
     * @param newStatus 新状态: 1 PROCESSING 2 COMPLETED 3 REJECTED 4 MANUAL
     * @param errorCode 失败或人工介入错误码，成功时为空
     * @return 更新后的成本结转
     */
    public WmsInventoryCostSettlement updateStatus(Long settlementId, Integer newStatus, String errorCode) {
        if (!JHLongUtil.isNotNullOrZero(settlementId) || newStatus == null) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        WmsInventoryCostSettlement settlement = getOne(new LambdaQueryWrapper<WmsInventoryCostSettlement>()
                .eq(WmsInventoryCostSettlement::getId, settlementId)
                .eq(WmsInventoryCostSettlement::getOrgId, simpleUser.getOrgId())
                .eq(WmsInventoryCostSettlement::getTenantId, simpleUser.getTenantId())
                .eq(WmsInventoryCostSettlement::getDeleteFlag, 0), false);
        if (settlement == null || !isAllowedTransition(settlement.getStatus(), newStatus)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }

        Integer oldStatus = settlement.getStatus();
        Long oldVersion = Objects.requireNonNullElse(settlement.getVersion(), 0L);
        LocalDateTime now = LocalDateTime.now();
        settlement.setStatus(newStatus);
        settlement.setLastErrorCode(Objects.equals(newStatus, STATUS_COMPLETED) ? null : errorCode);
        settlement.setCompletedAt(Objects.equals(newStatus, STATUS_COMPLETED) ? now : null);
        settlement.setUpdateBy(simpleUser.getUserId());
        settlement.setUpdateTime(now);
        int updated = baseMapper.updateStatusByVersion(settlement, oldStatus, oldVersion);
        if (updated != 1) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_CONCURRENT_CHANGED);
        }
        settlement.setVersion(oldVersion + 1L);
        return settlement;
    }

    /**
     * 在同一事务中推进 FIFO、MWAM 两条成本结转状态。
     *
     * @param settlementIds 双账成本结转 ID
     * @param newStatus 新状态
     * @param errorCode 失败或人工介入错误码，成功时为空
     * @return 更新后的双账结转
     */
    @Transactional(rollbackFor = Exception.class)
    public List<WmsInventoryCostSettlement> updateDualStatus(List<Long> settlementIds, Integer newStatus,
                                                              String errorCode) {
        if (settlementIds == null || settlementIds.size() != 2 || settlementIds.stream().distinct().count() != 2) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        List<WmsInventoryCostSettlement> current = list(new LambdaQueryWrapper<WmsInventoryCostSettlement>()
                .in(WmsInventoryCostSettlement::getId, settlementIds)
                .eq(WmsInventoryCostSettlement::getOrgId, simpleUser.getOrgId())
                .eq(WmsInventoryCostSettlement::getTenantId, simpleUser.getTenantId())
                .eq(WmsInventoryCostSettlement::getDeleteFlag, 0));
        validateStatusPair(current);
        WmsInventoryCostSettlement first = updateStatus(settlementIds.get(0), newStatus, errorCode);
        WmsInventoryCostSettlement second = updateStatus(settlementIds.get(1), newStatus, errorCode);
        return List.of(first, second);
    }

    /**
     * 将已保存或幂等命中的 FIFO、MWAM 双账结转成对推进为已完成。
     * 双账计算在保存前已经成功，本方法在保存事务内补齐完成状态；
     * 之后调用方才允许发起动作 21 成本结果同步，同步失败只重试回写、不回退本状态。
     *
     * @param settlements 已保存或幂等命中的结转记录，每条顺序键对应 FIFO、MWAM 两条
     */
    private void completeDualSettlements(List<WmsInventoryCostSettlement> settlements) {
        Map<String, List<WmsInventoryCostSettlement>> groups = settlements.stream()
                .collect(Collectors.groupingBy(WmsInventoryCostSettlement::getSettlementOrderKey));
        for (List<WmsInventoryCostSettlement> group : groups.values()) {
            // 每个顺序键必须恰好 FIFO、MWAM 两条，复用双账配对校验，不依赖传入顺序。
            validateStatusPair(group);
            WmsInventoryCostSettlement first = group.get(0);
            WmsInventoryCostSettlement second = group.get(1);
            // 幂等重入：双账均已完成时跳过，重复结算不会二次推进。
            if (Objects.equals(first.getStatus(), STATUS_COMPLETED)
                    && Objects.equals(second.getStatus(), STATUS_COMPLETED)) {
                continue;
            }
            // 已拒绝或人工介入的结转不允许被覆盖为完成。
            if (isBlockedStatus(first.getStatus()) || isBlockedStatus(second.getStatus())) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
            updateDualStatus(List.of(first.getId(), second.getId()), STATUS_COMPLETED, null);
        }
    }

    /**
     * 判断结转状态是否为不可自动推进的终态。
     *
     * @param status 结转状态
     * @return 已拒绝或人工介入时返回 true
     */
    private boolean isBlockedStatus(Integer status) {
        return Objects.equals(status, STATUS_REJECTED) || Objects.equals(status, STATUS_MANUAL);
    }

    private void validateDualSettlements(List<WmsInventoryCostSettlement> settlements) {
        if (settlements == null || settlements.size() != 2 || settlements.stream().anyMatch(Objects::isNull)) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        WmsInventoryCostSettlement first = settlements.get(0);
        Set<Integer> methods = new HashSet<>();
        int selectedCount = 0;
        for (WmsInventoryCostSettlement settlement : settlements) {
            validateRequiredFields(settlement);
            methods.add(settlement.getCostMethod());
            selectedCount += Objects.equals(settlement.getSelectedFlag(), 1) ? 1 : 0;
            if (!sameInventoryFact(first, settlement)) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
        }
        if (!methods.equals(Set.of(COST_METHOD_MWAM, COST_METHOD_FIFO)) || selectedCount != 1) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
    }

    private void validateRequiredFields(WmsInventoryCostSettlement settlement) {
        boolean invalid = settlement.getSettlementType() == null || settlement.getSettlementType() < 0
                || settlement.getSettlementType() > 6 || !JHLongUtil.isNotNullOrZero(settlement.getPdId())
                || !JHLongUtil.isNotNullOrZero(settlement.getSkuPdId()) || settlement.getWarehouseType() == null
                || settlement.getWarehouseType() < 1 || settlement.getWarehouseType() > 4
                || settlement.getCostScopeType() == null || settlement.getSettlementOrderKey() == null
                || settlement.getSettlementOrderKey().isBlank()
                || settlement.getCostFactKey() == null || settlement.getCostFactKey().isBlank()
                || !JHLongUtil.isNotNullOrZero(settlement.getWmsInventoryMovementId())
                || !JHLongUtil.isNotNullOrZero(settlement.getWmsInventoryMovementDetailId())
                || settlement.getInventoryFactDigest() == null || settlement.getInventoryFactDigest().length() != 64
                || settlement.getInventoryEffectiveAt() == null
                || settlement.getInventoryRecordedAt() == null || settlement.getCostPostingAt() == null
                || settlement.getAccountingPeriod() == null || !settlement.getAccountingPeriod().matches("\\d{4}-\\d{2}")
                || settlement.getQuantity() == null || settlement.getQuantity().signum() <= 0
                || settlement.getOriginalBusinessAmount() == null || settlement.getOriginalBusinessAmount().signum() < 0
                || settlement.getInventoryCostAmount() == null || settlement.getInventoryCostAmount().signum() < 0
                || settlement.getResultPayload() == null || settlement.getResultPayload().isBlank()
                || (!Objects.equals(settlement.getSelectedFlag(), 0)
                && !Objects.equals(settlement.getSelectedFlag(), 1))
                || !validCostDimension(settlement);
        if (invalid) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
    }

    private boolean sameInventoryFact(WmsInventoryCostSettlement left, WmsInventoryCostSettlement right) {
        return Objects.equals(left.getSettlementType(), right.getSettlementType())
                && Objects.equals(left.getPdId(), right.getPdId())
                && Objects.equals(left.getSkuPdId(), right.getSkuPdId())
                && Objects.equals(left.getWarehouseType(), right.getWarehouseType())
                && Objects.equals(left.getCostScopeType(), right.getCostScopeType())
                && Objects.equals(left.getRelatedOrderType(), right.getRelatedOrderType())
                && Objects.equals(left.getRelatedOrderId(), right.getRelatedOrderId())
                && Objects.equals(left.getRelatedOrderLineId(), right.getRelatedOrderLineId())
                && Objects.equals(left.getWmsInventoryMovementId(), right.getWmsInventoryMovementId())
                && Objects.equals(left.getWmsInventoryMovementDetailId(), right.getWmsInventoryMovementDetailId())
                && Objects.equals(left.getWmsOutboundInventoryDetailId(), right.getWmsOutboundInventoryDetailId())
                && Objects.equals(left.getOwnershipChangeKey(), right.getOwnershipChangeKey())
                && Objects.equals(left.getSettlementOrderKey(), right.getSettlementOrderKey())
                && Objects.equals(left.getCostFactKey(), right.getCostFactKey())
                && Objects.equals(left.getInventoryFactDigest(), right.getInventoryFactDigest())
                && Objects.equals(left.getInventoryEffectiveAt(), right.getInventoryEffectiveAt())
                && Objects.equals(left.getInventoryRecordedAt(), right.getInventoryRecordedAt())
                && Objects.equals(left.getCostPostingAt(), right.getCostPostingAt())
                && Objects.equals(left.getAccountingPeriod(), right.getAccountingPeriod())
                && decimalEquals(left.getQuantity(), right.getQuantity())
                && Objects.equals(Objects.requireNonNullElse(left.getCostResultVersion(), 0L),
                Objects.requireNonNullElse(right.getCostResultVersion(), 0L));
    }

    private void initializeSettlement(WmsInventoryCostSettlement settlement, SimpleUserInfo simpleUser,
                                      LocalDateTime now, Long resultVersion) {
        if (settlement.getSettlementNo() == null || settlement.getSettlementNo().isBlank()) {
            settlement.setSettlementNo("CS" + IdWorker.getId());
        }
        if (Objects.equals(settlement.getCostScopeType(), 0)) {
            settlement.setRelatedOrderType(0);
            settlement.setRelatedOrderId(0L);
            settlement.setRelatedOrderLineId(0L);
        }
        settlement.setPostingType(Objects.requireNonNullElse(settlement.getPostingType(), NORMAL_POSTING));
        settlement.setCurrentFlag(Objects.requireNonNullElse(settlement.getCurrentFlag(), CURRENT_VERSION));
        settlement.setReplayBatchId(Objects.requireNonNullElse(settlement.getReplayBatchId(), 0L));
        settlement.setOriginalSettlementId(Objects.requireNonNullElse(settlement.getOriginalSettlementId(), 0L));
        settlement.setCostVarianceAmount(settlement.getInventoryCostAmount()
                .subtract(settlement.getOriginalBusinessAmount()));
        settlement.setCostResultVersion(resultVersion);
        settlement.setStatus(STATUS_PREPARED);
        settlement.setRetryCount(Objects.requireNonNullElse(settlement.getRetryCount(), 0));
        settlement.setVersion(0L);
        settlement.setDeleteFlag(0);
        settlement.setCreateTime(now);
        settlement.setCreateBy(simpleUser.getUserId());
        settlement.setUpdateBy(simpleUser.getUserId());
        settlement.setUpdateTime(now);
        settlement.setOrgId(simpleUser.getOrgId());
        settlement.setTenantId(simpleUser.getTenantId());
    }

    private void validateExistingPair(List<WmsInventoryCostSettlement> existing,
                                      List<WmsInventoryCostSettlement> requested) {
        if (existing.size() != 2 || !existing.stream().map(WmsInventoryCostSettlement::getCostMethod)
                .collect(Collectors.toSet()).equals(Set.of(COST_METHOD_MWAM, COST_METHOD_FIFO))) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        for (WmsInventoryCostSettlement existingItem : existing) {
            WmsInventoryCostSettlement requestedItem = requested.stream()
                    .filter(item -> Objects.equals(item.getCostMethod(), existingItem.getCostMethod()))
                    .findFirst()
                    .orElseThrow(() -> new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID));
            if (!sameInventoryFact(existingItem, requestedItem)
                    || !decimalEquals(existingItem.getOriginalBusinessAmount(), requestedItem.getOriginalBusinessAmount())
                    || !decimalEquals(existingItem.getInventoryCostAmount(), requestedItem.getInventoryCostAmount())
                    || !Objects.equals(existingItem.getSelectedFlag(), requestedItem.getSelectedFlag())
                    || !Objects.equals(existingItem.getOriginalSettlementId(),
                    requestedItem.getOriginalSettlementId())
                    || !Objects.equals(existingItem.getResultPayload(), requestedItem.getResultPayload())) {
                throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
            }
        }
    }

    private void validateExistingGroups(List<WmsInventoryCostSettlement> existing,
                                        List<WmsInventoryCostSettlement> requested) {
        Map<String, List<WmsInventoryCostSettlement>> existingMap = existing.stream()
                .collect(Collectors.groupingBy(WmsInventoryCostSettlement::getSettlementOrderKey));
        Map<String, List<WmsInventoryCostSettlement>> requestedMap = requested.stream()
                .collect(Collectors.groupingBy(WmsInventoryCostSettlement::getSettlementOrderKey));
        if (!existingMap.keySet().equals(requestedMap.keySet())) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        for (String key : requestedMap.keySet()) {
            validateExistingPair(existingMap.get(key), requestedMap.get(key));
        }
    }

    private void validateStatusPair(List<WmsInventoryCostSettlement> settlements) {
        if (settlements.size() != 2) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
        WmsInventoryCostSettlement first = settlements.get(0);
        WmsInventoryCostSettlement second = settlements.get(1);
        Set<Integer> costMethods = settlements.stream().map(WmsInventoryCostSettlement::getCostMethod)
                .collect(Collectors.toSet());
        if (!Objects.equals(first.getSettlementOrderKey(), second.getSettlementOrderKey())
                || !Objects.equals(first.getCostResultVersion(), second.getCostResultVersion())
                || !costMethods.equals(Set.of(COST_METHOD_MWAM, COST_METHOD_FIFO))) {
            throw new ServiceException(WmsErrorCode.INVENTORY_COST_SETTLEMENT_INVALID);
        }
    }

    private boolean validCostDimension(WmsInventoryCostSettlement settlement) {
        if (Objects.equals(settlement.getCostScopeType(), 0)) {
            return Objects.equals(Objects.requireNonNullElse(settlement.getRelatedOrderType(), 0), 0)
                    && Objects.equals(Objects.requireNonNullElse(settlement.getRelatedOrderId(), 0L), 0L)
                    && Objects.equals(Objects.requireNonNullElse(settlement.getRelatedOrderLineId(), 0L), 0L);
        }
        return Objects.equals(settlement.getCostScopeType(), 1) && settlement.getRelatedOrderType() != null
                && settlement.getRelatedOrderType() > 0 && JHLongUtil.isNotNullOrZero(settlement.getRelatedOrderId())
                && JHLongUtil.isNotNullOrZero(settlement.getRelatedOrderLineId());
    }

    private boolean decimalEquals(BigDecimal left, BigDecimal right) {
        return left != null && right != null && left.compareTo(right) == 0;
    }

    private boolean isAllowedTransition(Integer oldStatus, Integer newStatus) {
        if (Objects.equals(oldStatus, STATUS_PREPARED)) {
            // 保存与完成推进在同一本地事务内原子发生，允许 PREPARED 直推 COMPLETED；
            // PROCESSING 保留给未来的异步重放链路，不删除任何既有迁移边。
            return Objects.equals(newStatus, STATUS_PROCESSING) || Objects.equals(newStatus, STATUS_COMPLETED)
                    || Objects.equals(newStatus, STATUS_REJECTED) || Objects.equals(newStatus, STATUS_MANUAL);
        }
        if (Objects.equals(oldStatus, STATUS_PROCESSING)) {
            return Objects.equals(newStatus, STATUS_COMPLETED) || Objects.equals(newStatus, STATUS_REJECTED)
                    || Objects.equals(newStatus, STATUS_MANUAL);
        }
        return false;
    }
}
