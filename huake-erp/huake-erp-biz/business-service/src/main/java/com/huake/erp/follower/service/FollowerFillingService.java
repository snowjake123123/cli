package com.huake.erp.follower.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import com.huake.erp.follower.entity.FollowerConfig;
import com.huake.erp.follower.enums.FollowerScopeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 下游订单跟单员填充服务
 * <p>
 * 核心流程（4.1.6）：
 * 1. 检查跟单配置开关是否开启
 * 2. 检查单据类型是否在跟单范围内
 * 3. 执行降级分配策略（5.1）：
 *    a. 客户返单（复购分配）→ 上次跟单员
 *    b. 分配规则（轮流/空闲/定向）
 *    c. 指定预设（管理人员）
 *    d. 留空
 * 4. 将分配结果填入下游订单的followerId字段
 *
 * @author system
 * @since 2026-04-10
 */
@Slf4j
@Service
public class FollowerFillingService {

    @Resource
    private FollowerConfigService followerConfigService;

    @Resource
    private FollowerAllocationService followerAllocationService;

    /**
     * 为下游订单分配跟单员
     * <p>
     * 此方法供各下游订单服务在保存/提交/系统生成时调用
     *
     * @param scopeEnum       单据范围枚举
     * @param configOrderType 配置订单类型：1-内销，2-出口（根据下游订单对应的销售订单类型决定）
     * @param customerId      客户ID（用于复购分配）
     * @param makerId         制单人ID（用于定向分配-人员匹配）
     * @param deptId          部门ID（用于定向分配-部门匹配）
     * @param orgId           组织ID
     * @param tenantId        租户ID
     * @return 分配的跟单员ID，如果无法分配则返回null
     */
    public Long allocateFollowerForOrder(FollowerScopeEnum scopeEnum,
                                          Integer configOrderType,
                                          Long customerId,
                                          Long makerId,
                                          Long deptId,
                                          Long orgId,
                                          Long tenantId) {
        if (scopeEnum == null || orgId == null || tenantId == null) {
            log.debug("分配跟单员参数不完整: scope={}, orgId={}, tenantId={}", scopeEnum, orgId, tenantId);
            return null;
        }

        // 1. 检查配置开关
        FollowerConfig config;
        if (configOrderType != null) {
            config = followerConfigService.getBaseMapper().selectByOrgIdAndOrderType(orgId, tenantId, configOrderType);
        } else {
            config = followerConfigService.getBaseMapper().selectByOrgId(orgId, tenantId);
        }
        if (config == null || !Objects.equals(config.getConfigSwitch(), 1)) {
            log.debug("跟单配置未开启，跳过分配 orgId={}", orgId);
            return null;
        }

        // 2. 检查单据是否在跟单范围内
        if (!isInScope(config, scopeEnum)) {
            log.debug("单据类型{}不在跟单范围内 orgId={}", scopeEnum.getCode(), orgId);
            return null;
        }

        // 3. 执行降级分配策略
        Long allocatedFollowerId = followerAllocationService.allocateFollower(
                configOrderType, customerId, makerId, deptId, orgId, tenantId);

        if (allocatedFollowerId != null) {
            log.info("下游订单跟单员分配结果: scope={}, orderType={}, customerId={}, followerId={}",
                    scopeEnum.getCode(), configOrderType, customerId, allocatedFollowerId);
        } else {
            log.info("下游订单跟单员分配结果: 无可用跟单员 scope={}, orderType={}, customerId={}",
                    scopeEnum.getCode(), configOrderType, customerId);
        }

        return allocatedFollowerId;
    }

    /**
     * 批量为下游订单分配跟单员（同一组织下的多个订单）
     * <p>
     * 当系统批量生成多个下游订单时使用，每个订单独立分配
     *
     * @param scopeEnum       单据范围枚举
     * @param configOrderType 配置订单类型：1-内销，2-出口
     * @param orders          需要分配的订单信息列表
     * @param orgId           组织ID
     * @param tenantId        租户ID
     * @return 订单ID -> 跟单员ID 的映射
     */
    public Map<Long, Long> batchAllocateFollowers(FollowerScopeEnum scopeEnum,
                                                    Integer configOrderType,
                                                    List<FollowerOrderInfo> orders,
                                                    Long orgId,
                                                    Long tenantId) {
        Map<Long, Long> result = new HashMap<>();
        if (CollUtil.isEmpty(orders)) {
            return result;
        }

        // 先检查配置开关和范围
        FollowerConfig config;
        if (configOrderType != null) {
            config = followerConfigService.getBaseMapper().selectByOrgIdAndOrderType(orgId, tenantId, configOrderType);
        } else {
            config = followerConfigService.getBaseMapper().selectByOrgId(orgId, tenantId);
        }
        if (config == null || !Objects.equals(config.getConfigSwitch(), 1)) {
            log.debug("跟单配置未开启，跳过批量分配 orgId={}", orgId);
            return result;
        }

        if (!isInScope(config, scopeEnum)) {
            log.debug("单据类型{}不在跟单范围内，跳过批量分配 orgId={}", scopeEnum.getCode(), orgId);
            return result;
        }

        // 逐个分配
        for (FollowerOrderInfo order : orders) {
            Long followerId = followerAllocationService.allocateFollower(
                    configOrderType, order.getCustomerId(), order.getMakerId(), order.getDeptId(), orgId, tenantId);
            result.put(order.getOrderId(), followerId);
        }

        return result;
    }

    /**
     * 检查单据是否在跟单范围内
     *
     * @param config    跟单配置
     * @param scopeEnum 单据范围枚举
     * @return 是否在范围内
     */
    private boolean isInScope(FollowerConfig config, FollowerScopeEnum scopeEnum) {
        String scopesStr;
        if ("supplyChain".equals(scopeEnum.getCategory())) {
            scopesStr = config.getSupplyChainScopes();
        } else if ("logistics".equals(scopeEnum.getCategory())) {
            scopesStr = config.getLogisticsScopes();
        } else if ("salesOrder".equals(scopeEnum.getCategory())) {
            // 销售订单使用供应链范围的配置字段存储
            scopesStr = config.getSupplyChainScopes();
        } else {
            return false;
        }

        if (CharSequenceUtil.isBlank(scopesStr)) {
            return false;
        }

        try {
            List<Integer> scopes = Arrays.stream(scopesStr.split(StrPool.COMMA))
                    .map(Integer::parseInt).toList();
            return scopes.contains(scopeEnum.getBillTypeEnum().getValue());
        } catch (Exception e) {
            log.warn("解析跟单范围配置失败: {}", scopesStr, e);
            return false;
        }
    }

    /**
     * 判断跟单配置是否开启且指定单据在范围内
     * 快速检查方法，供各服务在需要判断是否显示"提交后自动分配"提示时使用
     *
     * @param scopeEnum       单据范围枚举
     * @param configOrderType 配置订单类型：1-内销，2-出口
     * @param orgId           组织ID
     * @param tenantId        租户ID
     * @return true-配置开启且在范围内，false-配置关闭或不在范围内
     */
    public boolean isFollowerAutoAssignEnabled(FollowerScopeEnum scopeEnum, Integer configOrderType, Long orgId, Long tenantId) {
        if (scopeEnum == null || orgId == null || tenantId == null) {
            return false;
        }

        FollowerConfig config;
        if (configOrderType != null) {
            config = followerConfigService.getBaseMapper().selectByOrgIdAndOrderType(orgId, tenantId, configOrderType);
        } else {
            config = followerConfigService.getBaseMapper().selectByOrgId(orgId, tenantId);
        }
        if (config == null || !Objects.equals(config.getConfigSwitch(), 1)) {
            return false;
        }

        return isInScope(config, scopeEnum);
    }

    /**
     * 根据采购类型确定配置订单类型
     * <p>
     * 采购类型与配置订单类型的映射关系：
     * - PurchaseTypeEnum.EXPORT(0, 出口采购) → 2(出口)
     * - PurchaseTypeEnum.DOMESTIC(1, 内销采购) → 1(内销)
     * - PurchaseTypeEnum.INVENTORY(2, 库存采购) → 默认使用内销配置
     * - PurchaseTypeEnum.RESTS(3, 其他采购) → 默认使用内销配置
     * - PurchaseTypeEnum.MERGE(4, 合并采购) → 默认使用内销配置
     *
     * @param purchaseType 采购类型（参考 PurchaseTypeEnum）
     * @return 配置订单类型：1-内销，2-出口
     */
    public static Integer determineConfigOrderTypeByPurchaseType(Integer purchaseType) {
        if (purchaseType != null && purchaseType == 0) {
            return 2; // 出口
        }
        return 1; // 内销（默认）
    }

    /**
     * 判断采购订单是否应该填充跟单员
     * <p>
     * 需求4.2.3：只有内销采购/出口采购且有关联销售订单号的采购订单才填充跟单员
     * 库存采购、合并采购不填充跟单员
     *
     * @param purchaseType  采购类型（0=出口采购, 1=内销采购, 2=库存采购, 3=其他采购, 4=合并采购）
     * @param saleOrderId   关联销售订单ID，为null表示无关联销售订单
     * @return true-应该填充跟单员，false-不应填充
     */
    public static boolean shouldFillFollowerForPurchase(Integer purchaseType, Long saleOrderId) {
        if (purchaseType == null) {
            return false;
        }
        // 库存采购(2)和合并采购(4)不填充跟单员
        if (purchaseType == 2 || purchaseType == 4) {
            return false;
        }
        // 只有内销采购(1)和出口采购(0)且有关联销售订单号才填充
        return (purchaseType == 0 || purchaseType == 1) && saleOrderId != null;
    }

    /**
     * 判断下游单据是否跨越了多个销售订单
     * <p>
     * 需求4.2：当下游单据跨越多个销售订单时，不填充跟单员
     *
     * @param saleOrderIds 关联的销售订单ID集合
     * @return true-跨越多个销售订单（不应填充），false-单一或不跨越（可以填充）
     */
    public static boolean spansMultipleSalesOrders(java.util.Set<Long> saleOrderIds) {
        return saleOrderIds != null && saleOrderIds.size() > 1;
    }

    /**
     * 根据销售类型确定配置订单类型
     *
     * @param saleType 销售类型（BizSourceBillTypeEnum: 12=内销, 13=出口）
     * @return 配置订单类型：1-内销，2-出口
     */
    public static Integer determineConfigOrderTypeBySaleType(Integer saleType) {
        if (saleType != null && saleType == 13) {
            return 2; // 出口订单
        }
        return 1; // 内销订单（默认）
    }

    /**
     * 订单分配信息
     * 用于批量分配时传递每个订单的关键信息
     */
    public static class FollowerOrderInfo {
        private Long orderId;
        private Long customerId;
        private Long makerId;
        private Long deptId;

        public FollowerOrderInfo() {
        }

        public FollowerOrderInfo(Long orderId, Long customerId, Long makerId, Long deptId) {
            this.orderId = orderId;
            this.customerId = customerId;
            this.makerId = makerId;
            this.deptId = deptId;
        }

        public Long getOrderId() {
            return orderId;
        }

        public void setOrderId(Long orderId) {
            this.orderId = orderId;
        }

        public Long getCustomerId() {
            return customerId;
        }

        public void setCustomerId(Long customerId) {
            this.customerId = customerId;
        }

        public Long getMakerId() {
            return makerId;
        }

        public void setMakerId(Long makerId) {
            this.makerId = makerId;
        }

        public Long getDeptId() {
            return deptId;
        }

        public void setDeptId(Long deptId) {
            this.deptId = deptId;
        }
    }
}
