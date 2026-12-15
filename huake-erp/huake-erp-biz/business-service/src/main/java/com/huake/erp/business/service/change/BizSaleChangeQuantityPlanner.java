package com.huake.erp.business.service.change;

import com.huake.erp.business.internal.model.SaleChangeQuantityDemand;
import com.huake.erp.business.internal.model.SaleChangeQuantityGroup;
import com.huake.erp.business.internal.model.SaleChangeQuantityPlan;
import com.huake.erp.business.internal.model.SaleChangeQuantitySource;
import com.huake.erp.business.internal.model.SaleChangeQuantityTarget;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 计算销售减量方案，不写数据库；先保留已出库和已完成直发数量，再扣未提交需求，最后按供货计划提交时间从晚到早扣减。
 *
 * @author 杨海生
 * @since 2026-11-05
 */
@Slf4j
@Service
public class BizSaleChangeQuantityPlanner {

    private static final BigDecimal ZERO = BigDecimal.ZERO;

    /**
     * 计算所有产品的标品和赠品减量；任一产品的可减数量不足时拒绝整份方案。
     *
     * @param demands 各原销售产品行的当前数量和完整版本中的变更后数量
     * @param groups 全部已提交供货计划的SKU及备货方式分组，不含未提交草稿
     * @return 各产品行最终数量，以及每张销售订单只计算一次的未提交需求数量
     * @throws ServiceException 产品或供货来源不匹配、未满足已出库或直发最低保留量、可减数量不足或数量合计不一致时拒绝整个方案
     */
    public SaleChangeQuantityPlan plan(List<SaleChangeQuantityDemand> demands, List<SaleChangeQuantityGroup> groups) {
        // 1. 校验销售产品行与供货来源是否对应，再按供货计划实际提交时间和ID排序。
        Map<Long, SaleChangeQuantityDemand> byId = validateDemands(demands);
        validateGroups(groups, byId.keySet());
        List<SaleChangeQuantityGroup> ordered = groups.stream().sorted(groupOrder()).toList();
        Map<Long, List<SaleChangeQuantityGroup>> byProduct = ordered.stream()
                .collect(Collectors.groupingBy(SaleChangeQuantityGroup::saleProductId, LinkedHashMap::new, Collectors.toList()));

        // 2. 算完全部产品变更后的最终数量才返回；此过程不写数据库，也不调用远程写接口。
        List<SaleChangeQuantityTarget> groupTargets = new ArrayList<>();
        List<SaleChangeQuantityTarget> sourceTargets = new ArrayList<>();
        List<SaleChangeQuantityTarget> unsubmitted = new ArrayList<>();
        for (SaleChangeQuantityDemand demand : demands) {
            planProduct(demand, byProduct.getOrDefault(demand.productId(), List.of()),
                    groupTargets, sourceTargets, unsubmitted);
        }
        log.info("销售标品和赠品减量方案计算完成，productCount={}，groupCount={}，changedSourceCount={}",
                demands.size(), groupTargets.size(), sourceTargets.size());
        return new SaleChangeQuantityPlan(List.copyOf(groupTargets), List.copyOf(sourceTargets), List.copyOf(unsubmitted));
    }

    private void planProduct(SaleChangeQuantityDemand demand, List<SaleChangeQuantityGroup> groups,
                             List<SaleChangeQuantityTarget> groupTargets, List<SaleChangeQuantityTarget> sourceTargets,
                             List<SaleChangeQuantityTarget> unsubmitted) {
        BigDecimal submittedNormal = sum(groups, SaleChangeQuantityGroup::normalQuantity);
        BigDecimal submittedGiveaway = sum(groups, SaleChangeQuantityGroup::giveawayQuantity);
        if (submittedNormal.compareTo(demand.normalQuantity()) > 0
                || submittedGiveaway.compareTo(demand.giveawayQuantity()) > 0) {
            throw inconsistent(demand.productId(), "已提交实际量超过正式销售数量");
        }
        validateRemoval(demand, groups);
        BigDecimal minimumNormal = ZERO;
        BigDecimal minimumGiveaway = ZERO;
        BigDecimal availableNormal = ZERO;
        BigDecimal availableGiveaway = ZERO;
        BigDecimal availableTotal = ZERO;
        for (SaleChangeQuantityGroup group : groups) {
            SaleChangeQuantityTarget lower = lowerBounds(group);
            minimumNormal = minimumNormal.add(lower.firstQuantity());
            minimumGiveaway = minimumGiveaway.add(lower.secondQuantity());
            BigDecimal capacity = sourceCapacity(group.sources());
            BigDecimal normalCapacity = group.normalQuantity().subtract(lower.firstQuantity());
            BigDecimal giveawayCapacity = group.giveawayQuantity().subtract(lower.secondQuantity());
            availableNormal = availableNormal.add(normalCapacity.min(capacity));
            availableGiveaway = availableGiveaway.add(giveawayCapacity.min(capacity));
            availableTotal = availableTotal.add(normalCapacity.add(giveawayCapacity).min(capacity));
        }
        if (demand.targetNormalQuantity().compareTo(minimumNormal) < 0
                || demand.targetGiveawayQuantity().compareTo(minimumGiveaway) < 0) {
            throw new ServiceException(BusinessCenterErrorCode.SALE_CHANGE_CATEGORY_BELOW_MINIMUM,
                    demand.productLabel(), minimumNormal, minimumGiveaway);
        }
        BigDecimal reduceNormal = submittedNormal.subtract(demand.targetNormalQuantity()).max(ZERO);
        BigDecimal reduceGiveaway = submittedGiveaway.subtract(demand.targetGiveawayQuantity()).max(ZERO);
        BigDecimal originalNormal = reduceNormal;
        BigDecimal originalGiveaway = reduceGiveaway;
        if (reduceNormal.compareTo(availableNormal) > 0 || reduceGiveaway.compareTo(availableGiveaway) > 0
                || reduceNormal.add(reduceGiveaway).compareTo(availableTotal) > 0) {
            throw new ServiceException(BusinessCenterErrorCode.SALE_CHANGE_QUANTITY_CANDIDATE_INSUFFICIENT,
                    demand.productLabel(), reduceNormal, reduceGiveaway);
        }
        for (SaleChangeQuantityGroup group : groups) {
            // 按减量前的已出库和已完成直发数量确定最低保留量，不能随着目标量下降重新分配直发数量。
            SaleChangeQuantityTarget lower = lowerBounds(group);
            BigDecimal capacity = sourceCapacity(group.sources());
            BigDecimal normalCapacity = group.normalQuantity().subtract(lower.firstQuantity());
            BigDecimal giveawayCapacity = group.giveawayQuantity().subtract(lower.secondQuantity());
            availableNormal = availableNormal.subtract(normalCapacity.min(capacity));
            availableGiveaway = availableGiveaway.subtract(giveawayCapacity.min(capacity));
            availableTotal = availableTotal.subtract(normalCapacity.add(giveawayCapacity).min(capacity));
            BigDecimal deduction = reduceNormal.min(normalCapacity).add(reduceGiveaway.min(giveawayCapacity)).min(capacity);
            // 库存操作临时锁定部分数量时，可减数量可能少于标品与赠品总数；须先为只能从本计划减少的赠品留足可减数量。
            BigDecimal requiredGiveawayHere = reduceGiveaway.subtract(availableGiveaway).max(ZERO);
            BigDecimal normal = reduceNormal.min(normalCapacity).min(deduction.subtract(requiredGiveawayHere));
            BigDecimal giveaway = deduction.subtract(normal);
            if (normal.signum() < 0 || giveaway.compareTo(giveawayCapacity) > 0
                    || reduceNormal.subtract(normal).compareTo(availableNormal) > 0
                    || reduceNormal.add(reduceGiveaway).subtract(deduction).compareTo(availableTotal) > 0) {
                throw inconsistent(group.productSkuId(), "类别与实际候选预算不守恒");
            }
            reduceNormal = reduceNormal.subtract(normal);
            reduceGiveaway = reduceGiveaway.subtract(giveaway);
            groupTargets.add(new SaleChangeQuantityTarget(group.productSkuId(),
                    group.normalQuantity().subtract(normal), group.giveawayQuantity().subtract(giveaway)));
            allocateSources(group.sources(), normal.add(giveaway), sourceTargets);
        }
        if (reduceNormal.signum() != 0 || reduceGiveaway.signum() != 0) {
            throw new ServiceException(BusinessCenterErrorCode.SALE_CHANGE_QUANTITY_CANDIDATE_INSUFFICIENT,
                    demand.productLabel(), reduceNormal, reduceGiveaway);
        }
        unsubmitted.add(new SaleChangeQuantityTarget(demand.productId(),
                demand.targetNormalQuantity().subtract(submittedNormal.subtract(originalNormal)),
                demand.targetGiveawayQuantity().subtract(submittedGiveaway.subtract(originalGiveaway))));
    }

    /**
     * 按已出库的标品、赠品确定最低保留量；尚未出库的已完成直发数量优先占用本计划原标品数量。
     */
    private SaleChangeQuantityTarget lowerBounds(SaleChangeQuantityGroup group) {
        BigDecimal pendingDirect = group.directQuantity().subtract(group.directOutboundQuantity());
        BigDecimal normalCapacity = group.normalQuantity().subtract(group.normalOutboundQuantity());
        BigDecimal giveawayCapacity = group.giveawayQuantity().subtract(group.giveawayOutboundQuantity());
        if (pendingDirect.signum() < 0 || normalCapacity.signum() < 0 || giveawayCapacity.signum() < 0
                || pendingDirect.compareTo(normalCapacity.add(giveawayCapacity)) > 0) {
            throw inconsistent(group.productSkuId(), "直发与出库类别未核平");
        }
        BigDecimal normalDirect = pendingDirect.min(normalCapacity);
        return new SaleChangeQuantityTarget(group.productSkuId(), group.normalOutboundQuantity().add(normalDirect),
                group.giveawayOutboundQuantity().add(pendingDirect.subtract(normalDirect)));
    }

    private void validateRemoval(SaleChangeQuantityDemand demand, List<SaleChangeQuantityGroup> groups) {
        BigDecimal direct = sum(groups, SaleChangeQuantityGroup::directQuantity);
        BigDecimal outbound = sum(groups, group -> group.normalOutboundQuantity().add(group.giveawayOutboundQuantity()));
        if ((demand.removed() || demand.targetNormalQuantity().add(demand.targetGiveawayQuantity()).signum() == 0)
                && (outbound.signum() > 0 || groups.stream().anyMatch(SaleChangeQuantityGroup::completedFactoryReference))) {
            throw new ServiceException(BusinessCenterErrorCode.SALE_CHANGE_PRODUCT_PROTECTED,
                    demand.productLabel(), direct, outbound);
        }
        BigDecimal lower = direct.add(outbound).subtract(sum(groups, SaleChangeQuantityGroup::directOutboundQuantity));
        if (demand.targetNormalQuantity().add(demand.targetGiveawayQuantity()).compareTo(lower) < 0) {
            throw new ServiceException(BusinessCenterErrorCode.SALE_CHANGE_QUANTITY_BELOW_MINIMUM,
                    demand.productLabel(), direct, outbound, lower);
        }
    }

    private BigDecimal sourceCapacity(List<SaleChangeQuantitySource> sources) {
        return sources.stream().map(source -> source.saleQuantity().subtract(source.retainedQuantity())
                .add(source.retainedQuantity().subtract(source.protectedQuantity()).min(source.releasableQuantity())))
                .reduce(ZERO, BigDecimal::add);
    }

    /**
     * 同一供货计划SKU先减少所有来源中尚未入库的数量，再释放普通已入库未出库数量；标品和赠品共用各来源的可减数量。
     */
    private void allocateSources(List<SaleChangeQuantitySource> sources, BigDecimal reduction,
                                 List<SaleChangeQuantityTarget> targets) {
        List<SaleChangeQuantitySource> ordered = sources.stream()
                .sorted(Comparator.comparing(SaleChangeQuantitySource::productId)).toList();
        Map<Long, BigDecimal> unreceived = new HashMap<>();
        for (SaleChangeQuantitySource source : ordered) {
            BigDecimal amount = reduction.min(source.saleQuantity().subtract(source.retainedQuantity()));
            unreceived.put(source.productId(), amount);
            reduction = reduction.subtract(amount);
        }
        Map<Long, BigDecimal> releases = new HashMap<>();
        // 同一供货计划SKU先释放未分配库存，再取消未拣货的分配，最后撤销已拣货；同类处理按原供货产品行ID排序。
        for (int stage = 0; stage < 3; stage++) {
            for (SaleChangeQuantitySource source : ordered) {
                BigDecimal capacity = switch (stage) {
                    case 0 -> source.directlyReleasableQuantity();
                    case 1 -> source.unpickedReleasableQuantity();
                    default -> source.releasableQuantity().subtract(source.directlyReleasableQuantity())
                            .subtract(source.unpickedReleasableQuantity());
                };
                BigDecimal release = reduction.min(capacity);
                reduction = reduction.subtract(release);
                releases.merge(source.productId(), release, BigDecimal::add);
            }
        }
        for (SaleChangeQuantitySource source : ordered) {
            BigDecimal release = releases.getOrDefault(source.productId(), ZERO);
            BigDecimal total = unreceived.get(source.productId()).add(release);
            if (total.signum() > 0) {
                targets.add(new SaleChangeQuantityTarget(source.productId(), source.saleQuantity().subtract(total),
                        source.retainedQuantity().subtract(release)));
            }
        }
        if (reduction.signum() != 0) {
            throw inconsistent("来源", "同组候选未覆盖计划减量");
        }
    }

    private Map<Long, SaleChangeQuantityDemand> validateDemands(List<SaleChangeQuantityDemand> demands) {
        Map<Long, SaleChangeQuantityDemand> byId = new HashMap<>();
        for (SaleChangeQuantityDemand demand : demands) {
            if (demand == null || !JHLongUtil.isNotNullOrZero(demand.productId())
                    || byId.putIfAbsent(demand.productId(), demand) != null) {
                throw inconsistent("销售原行", "缺少或重复身份");
            }
            requireNonNegative(demand.productId(), demand.normalQuantity(), demand.giveawayQuantity(),
                    demand.targetNormalQuantity(), demand.targetGiveawayQuantity());
            if (demand.removed() && demand.targetNormalQuantity().add(demand.targetGiveawayQuantity()).signum() != 0) {
                throw inconsistent(demand.productId(), "删除目标仍含数量");
            }
        }
        return byId;
    }

    private void validateGroups(List<SaleChangeQuantityGroup> groups, Set<Long> productIds) {
        Set<Long> groupIds = new HashSet<>();
        Set<Long> sourceIds = new HashSet<>();
        Set<String> identities = new HashSet<>();
        for (SaleChangeQuantityGroup group : groups) {
            if (group == null || !JHLongUtil.isNotNullOrZero(group.productSkuId()) || !groupIds.add(group.productSkuId())
                    || !JHLongUtil.isNotNullOrZero(group.planId()) || !JHLongUtil.isNotNullOrZero(group.skuPdId())
                    || !productIds.contains(group.saleProductId()) || group.submitDate() == null
                    || group.stockUpType() == null || !Set.of(0, 1, 2, 5).contains(group.stockUpType())
                    || group.sources() == null || !identities.add(group.planId() + ":" + group.saleProductId()
                    + ":" + group.skuPdId() + ":" + group.stockUpType())) {
                throw inconsistent("计划业务组", "身份、提交时间或来源缺失或重复");
            }
            requireNonNegative(group.productSkuId(), group.normalQuantity(), group.giveawayQuantity(),
                    group.normalOutboundQuantity(), group.giveawayOutboundQuantity());
            requireNonNegative(group.productSkuId(), group.directQuantity(), group.directOutboundQuantity());
            validateSources(group, sourceIds);
            lowerBounds(group);
        }
    }

    private void validateSources(SaleChangeQuantityGroup group, Set<Long> sourceIds) {
        BigDecimal supplied = ZERO;
        BigDecimal protectedQuantity = ZERO;
        for (SaleChangeQuantitySource source : group.sources()) {
            if (source == null || !JHLongUtil.isNotNullOrZero(source.productId()) || !sourceIds.add(source.productId())) {
                throw inconsistent(group.productSkuId(), "来源产品行缺失或重复");
            }
            requireNonNegative(source.productId(), source.saleQuantity(), source.retainedQuantity(),
                    source.protectedQuantity(), source.releasableQuantity(),
                    source.directlyReleasableQuantity(), source.unpickedReleasableQuantity());
            if (source.saleQuantity().compareTo(source.retainedQuantity()) < 0
                    || source.retainedQuantity().compareTo(source.protectedQuantity()) < 0
                    || source.releasableQuantity().compareTo(source.retainedQuantity().subtract(source.protectedQuantity())) > 0
                    || source.directlyReleasableQuantity().add(source.unpickedReleasableQuantity())
                    .compareTo(source.releasableQuantity()) > 0) {
                throw inconsistent(source.productId(), "销售份额、保留实收或来源保底未核平");
            }
            supplied = supplied.add(source.saleQuantity());
            protectedQuantity = protectedQuantity.add(source.protectedQuantity());
        }
        BigDecimal lower = group.directQuantity().add(group.normalOutboundQuantity()).add(group.giveawayOutboundQuantity())
                .subtract(group.directOutboundQuantity());
        if (supplied.compareTo(group.normalQuantity().add(group.giveawayQuantity())) != 0
                || protectedQuantity.compareTo(lower) != 0) {
            throw inconsistent(group.productSkuId(), "来源份额或保底与计划组不守恒");
        }
    }

    private Comparator<SaleChangeQuantityGroup> groupOrder() {
        return Comparator.comparing(SaleChangeQuantityGroup::submitDate).reversed()
                .thenComparing(SaleChangeQuantityGroup::planId, Comparator.reverseOrder())
                .thenComparingInt(group -> switch (group.stockUpType()) {
                    case 5 -> 0;
                    case 2 -> 1;
                    case 1 -> 2;
                    default -> 3;
                }).thenComparing(SaleChangeQuantityGroup::productSkuId);
    }

    private BigDecimal sum(List<SaleChangeQuantityGroup> groups, Function<SaleChangeQuantityGroup, BigDecimal> field) {
        return groups.stream().map(field).reduce(ZERO, BigDecimal::add);
    }

    private void requireNonNegative(Object id, BigDecimal... quantities) {
        for (BigDecimal quantity : quantities) {
            if (quantity == null || quantity.signum() < 0) {
                throw inconsistent(id, "缺少数量或出现负数");
            }
        }
    }

    private ServiceException inconsistent(Object id, String reason) {
        ServiceException exception = new ServiceException(CommonErrorCode.OPERATION_ERROR);
        exception.initCause(new IllegalStateException("销售变更数量计算异常，id=" + id + "，reason=" + reason));
        return exception;
    }
}
