package com.huake.erp.business.service.supply;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizSupplyPlanMapper;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.system.util.AmountUtil;
import lombok.Data;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 供货计划单拆单——源单维度聚合查询收口
 * 合并出运计划单、撤回重算、销售变更下发共用：
 * 源单 -> 全部有效供货计划单 -> 已提交sku数量（pdId + skuPdId + 备货方式 维度累加）
 *
 * @author heyangyang
 * @since 2026-09-15
 */
@Service
public class BizSupplyPlanAggregateQueryService extends ServiceImpl<BizSupplyPlanMapper, BizSupplyPlanBase> {

    /**
     * 已提交（参与数量汇总）的供货计划单状态：执行中、已完成
     * 未完成的计划单仅为待填充草稿，其行数量不参与出运计划单/销售订单汇总
     */
    private static final List<Integer> SUBMITTED_STATUS = Arrays.asList(
            BizOrderStatusEnum.EXECUTE.getValue(), BizOrderStatusEnum.COMPLETED.getValue());

    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;

    /**
     * 源单下全部非作废供货计划单（提交时间正序，同秒按创建序id兜底）
     *
     * @param sourceOrderId 源单id（销售订单/售后单）
     * @return 计划单集合
     */
    public List<BizSupplyPlanBase> listActivePlans(Long sourceOrderId) {
        if (Objects.isNull(sourceOrderId)) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .eq(BizSupplyPlanBase::getOrgId, SecurityUtil.getCurrentOrgId())
                .eq(BizSupplyPlanBase::getSourceOrderId, sourceOrderId)
                .ne(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.CANCELLED.getValue())
                .orderByAsc(BizSupplyPlanBase::getSubmitDate)
                .orderByAsc(BizSupplyPlanBase::getId));
    }

    /**
     * 供货计划单是否属于"已提交"口径（与 listSubmittedPlans/aggregateSubmitted 的取数状态一致）
     *
     * @param status 供货计划单单据状态
     * @return 是否已提交
     */
    public static boolean isSubmittedStatus(Integer status) {
        return SUBMITTED_STATUS.contains(status);
    }

    /**
     * 源单下已提交（执行中/已完成）的供货计划单
     *
     * @param sourceOrderId 源单id
     * @return 计划单集合
     */
    public List<BizSupplyPlanBase> listSubmittedPlans(Long sourceOrderId) {
        if (Objects.isNull(sourceOrderId)) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<BizSupplyPlanBase>()
                .eq(BizSupplyPlanBase::getOrgId, SecurityUtil.getCurrentOrgId())
                .eq(BizSupplyPlanBase::getSourceOrderId, sourceOrderId)
                .in(BizSupplyPlanBase::getStatus, SUBMITTED_STATUS)
                // 新提交的待占用单为执行中且无提交完成时间，不能提前承载出运或累计占用目标。
                .and(scope -> scope.ne(BizSupplyPlanBase::getStatus, BizOrderStatusEnum.EXECUTE.getValue())
                        .or().isNotNull(BizSupplyPlanBase::getSubmitDate))
                .orderByAsc(BizSupplyPlanBase::getSubmitDate)
                .orderByAsc(BizSupplyPlanBase::getId));
    }

    /**
     * 源单维度聚合已提交计划单的产品与sku数量
     *
     * @param sourceOrderId 源单id
     * @return 聚合结果
     */
    public SupplyPlanAggregate aggregateSubmitted(Long sourceOrderId) {
        SupplyPlanAggregate aggregate = new SupplyPlanAggregate();
        List<BizSupplyPlanBase> submittedPlans = listSubmittedPlans(sourceOrderId);
        aggregate.setPlans(submittedPlans);
        if (CollUtil.isEmpty(submittedPlans)) {
            return aggregate;
        }
        List<Long> planIds = submittedPlans.stream().map(BizSupplyPlanBase::getId).toList();
        List<BizSupplyPlanProduct> products = supplyPlanProductService.listBySupplyPlanIdList(planIds);
        for (BizSupplyPlanProduct product : products) {
            // 同一pdId在多张计划单中重复出现，产品行属性以最早提交的计划单为准
            aggregate.getProductByPdId().putIfAbsent(product.getPdId(), product);
            aggregate.getProductQuantityByPdId().merge(product.getPdId(),
                    new BigDecimal[]{Objects.isNull(product.getNormalQuantity()) ? BigDecimal.ZERO : product.getNormalQuantity(),
                            Objects.isNull(product.getGiveawayQuantity()) ? BigDecimal.ZERO : product.getGiveawayQuantity()},
                    (current, add) -> {
                        current[0] = AmountUtil.add(current[0], add[0]);
                        current[1] = AmountUtil.add(current[1], add[1]);
                        return current;
                    });
            if (CollUtil.isEmpty(product.getSkuList())) {
                continue;
            }
            for (BizSupplyPlanProductSku sku : product.getSkuList()) {
                // 草稿行（无备货方式）与未填数量行不参与汇总
                if (Objects.isNull(sku.getStockUp())) {
                    continue;
                }
                String key = skuStockUpKey(product.getPdId(), sku.getSkuPdId(), sku.getStockUp());
                SkuQuantityAgg agg = aggregate.getSkuQuantityMap().computeIfAbsent(key, k -> {
                    SkuQuantityAgg created = new SkuQuantityAgg();
                    created.setPdId(product.getPdId());
                    created.setSkuPdId(sku.getSkuPdId());
                    created.setStockUp(sku.getStockUp());
                    created.setNormalQuantity(BigDecimal.ZERO);
                    created.setGiveawayQuantity(BigDecimal.ZERO);
                    created.setSourceSku(sku);
                    return created;
                });
                agg.setNormalQuantity(AmountUtil.add(agg.getNormalQuantity(), sku.getSkuNormalQuantity()));
                agg.setGiveawayQuantity(AmountUtil.add(agg.getGiveawayQuantity(), sku.getSkuGiveawayQuantity()));
                agg.setReceiptQuantity(AmountUtil.add(agg.getReceiptQuantity(), sku.getReceiptQuantity()));
            }
        }
        return aggregate;
    }

    /**
     * 汇总匹配键：pdId + skuPdId + 备货方式
     *
     * @param pdId    产品id
     * @param skuPdId sku产品id
     * @param stockUp 备货方式
     * @return key
     */
    public static String skuStockUpKey(Long pdId, Long skuPdId, Integer stockUp) {
        return pdId + ":" + skuPdId + ":" + stockUp;
    }

    /**
     * 剩余已提交计划单的sku数量汇总（pdId+skuPdId+stockUp 维度，支持排除单据）
     * 用于撤回后重建出运计划单
     *
     * @param sourceOrderId  源单id
     * @param excludePlanIds 排除的供货计划单id（被撤回/被删除的单）
     * @return key -> 汇总
     */
    public Map<String, SkuQuantityAgg> sumSubmittedSkuExclude(Long sourceOrderId, Collection<Long> excludePlanIds) {
        Map<String, SkuQuantityAgg> result = new LinkedHashMap<>();
        List<BizSupplyPlanBase> plans = listSubmittedPlans(sourceOrderId);
        plans = plans.stream().filter(p -> !excludePlanIds.contains(p.getId())).toList();
        if (CollUtil.isEmpty(plans)) {
            return result;
        }
        List<Long> planIds = plans.stream().map(BizSupplyPlanBase::getId).toList();
        List<BizSupplyPlanProduct> products = supplyPlanProductService.listBySupplyPlanIdList(planIds);
        for (BizSupplyPlanProduct product : products) {
            for (BizSupplyPlanProductSku sku : CollUtil.emptyIfNull(product.getSkuList())) {
                if (Objects.isNull(sku.getStockUp())) {
                    continue;
                }
                String key = skuStockUpKey(product.getPdId(), sku.getSkuPdId(), sku.getStockUp());
                SkuQuantityAgg agg = result.computeIfAbsent(key, k -> {
                    SkuQuantityAgg created = new SkuQuantityAgg();
                    created.setPdId(product.getPdId());
                    created.setSkuPdId(sku.getSkuPdId());
                    created.setStockUp(sku.getStockUp());
                    created.setNormalQuantity(BigDecimal.ZERO);
                    created.setGiveawayQuantity(BigDecimal.ZERO);
                    created.setSourceSku(sku);
                    return created;
                });
                agg.setNormalQuantity(AmountUtil.add(agg.getNormalQuantity(), sku.getSkuNormalQuantity()));
                agg.setGiveawayQuantity(AmountUtil.add(agg.getGiveawayQuantity(), sku.getSkuGiveawayQuantity()));
                agg.setReceiptQuantity(AmountUtil.add(agg.getReceiptQuantity(), sku.getReceiptQuantity()));
            }
        }
        return result;
    }

    /**
     * 剩余已提交计划单 pd 维度累计提交量（标品/赠品），用于撤回单已发量重置
     *
     * @param sourceOrderId  源单id
     * @param excludePlanIds 排除的供货计划单id
     * @return pdId -> [Σ标品, Σ赠品]
     */
    public Map<Long, BigDecimal[]> sumSubmittedByPdId(Long sourceOrderId, Collection<Long> excludePlanIds) {
        Map<Long, BigDecimal[]> result = new LinkedHashMap<>();
        for (SkuQuantityAgg agg : sumSubmittedSkuExclude(sourceOrderId, excludePlanIds).values()) {
            BigDecimal[] pair = result.computeIfAbsent(agg.getPdId(), k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            pair[0] = AmountUtil.add(pair[0], agg.getNormalQuantity());
            pair[1] = AmountUtil.add(pair[1], agg.getGiveawayQuantity());
        }
        return result;
    }

    /**
     * 剩余已提交计划单 pd 维度入库量汇总（spu行receiptQuantity，全备货线），
     * 用于撤回后回写销售订单入库数量
     *
     * @param sourceOrderId  源单id
     * @param excludePlanIds 排除的供货计划单id
     * @return pdId -> Σ入库数量
     */
    public Map<Long, BigDecimal> sumReceiptByPdId(Long sourceOrderId, Collection<Long> excludePlanIds) {
        Map<Long, BigDecimal> result = new HashMap<>();
        List<BizSupplyPlanBase> plans = listSubmittedPlans(sourceOrderId);
        plans = plans.stream().filter(p -> !excludePlanIds.contains(p.getId())).toList();
        if (CollUtil.isEmpty(plans)) {
            return result;
        }
        List<Long> planIds = plans.stream().map(BizSupplyPlanBase::getId).toList();
        List<BizSupplyPlanProduct> products = supplyPlanProductService.getBaseMapper()
                .selectList(new LambdaQueryWrapper<BizSupplyPlanProduct>().in(BizSupplyPlanProduct::getSupplyPlanId, planIds));
        // pdId 在快照父类上是 @TableField(exist=false)，普通查询恒 null，必须经 spuSnapshotId 转查快照取 pdId
        List<Long> snapshotIds = products.stream().map(BizSupplyPlanProduct::getSpuSnapshotId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, Long> pdIdBySnapshotId = CollUtil.isEmpty(snapshotIds) ? Collections.emptyMap()
                : productSpuSnapshotService.queryPdIdBySpuSnapshotIds(snapshotIds).stream()
                .collect(Collectors.toMap(BizProductSpuSnapshot::getSpuSnapshotId, BizProductSpuSnapshot::getPdId, (v1, v2) -> v1));
        for (BizSupplyPlanProduct product : products) {
            Long pdId = pdIdBySnapshotId.get(product.getSpuSnapshotId());
            if (Objects.isNull(pdId)) {
                continue;
            }
            result.merge(pdId, AmountUtil.add(product.getReceiptQuantity()), BigDecimal::add);
        }
        return result;
    }

    /**
     * 指定供货计划单集合的已出库数量汇总（skuPdId 维度）
     * 冻结差额释放用：changeInv 内部按"新数量 − 订单级出库量"推算，被释放单据的已出库量需要回加到 newCount，
     * 否则会多释放其他计划单的冻结
     *
     * @param planIds 供货计划单id集合
     * @return skuPdId -> Σ(标品出库+赠品出库)
     */
    public Map<Long, BigDecimal> sumOutboundSkuByPlans(Collection<Long> planIds) {
        Map<Long, BigDecimal> result = new HashMap<>();
        if (CollUtil.isEmpty(planIds)) {
            return result;
        }
        // 必须走join查询：skuPdId 在实体上非表字段
        List<BizSupplyPlanProduct> products = supplyPlanProductService.listBySupplyPlanIdList(planIds.stream().toList());
        for (BizSupplyPlanProduct product : products) {
            for (BizSupplyPlanProductSku sku : CollUtil.emptyIfNull(product.getSkuList())) {
                BigDecimal outbound = AmountUtil.add(sku.getNormalOutboundQuantity(), sku.getGiveawayOutboundQuantity());
                if (outbound.compareTo(BigDecimal.ZERO) <= 0 || Objects.isNull(sku.getSkuPdId())) {
                    continue;
                }
                result.merge(sku.getSkuPdId(), outbound, (v1, v2) -> AmountUtil.add(v1, v2));
            }
        }
        return result;
    }

    /**
     * 指定供货计划单集合的库存备货行 skuPdId 维度数量汇总（用于冻结差额计算）
     *
     * @param planIds 供货计划单id集合
     * @return skuPdId -> Σ(标品+赠品)（仅库存备货行）
     */
    public Map<Long, BigDecimal> sumInventorySkuByPlans(Collection<Long> planIds) {
        Map<Long, BigDecimal> result = new HashMap<>();
        if (CollUtil.isEmpty(planIds)) {
            return result;
        }
        List<BizSupplyPlanProduct> products = supplyPlanProductService.listBySupplyPlanIdList(planIds.stream().toList());
        for (BizSupplyPlanProduct product : products) {
            for (BizSupplyPlanProductSku sku : CollUtil.emptyIfNull(product.getSkuList())) {
                if (!BizPdStockUpEnum.REPERTORY.getStockUp().equals(sku.getStockUp())) {
                    continue;
                }
                result.merge(sku.getSkuPdId(), AmountUtil.add(sku.getSkuNormalQuantity(), sku.getSkuGiveawayQuantity()),
                        AmountUtil::add);
            }
        }
        return result;
    }

    /**
     * 指定供货计划单集合的应锁量 skuPdId 维度汇总：库存备货量 + 非库存行实际入库量
     * 拆单后同一 sku 的订单级冻结 = 库存备货提交冻结 + 采购/生产/委外入库回写冻结，
     * 撤回差额释放必须用该口径与 changeInv 的订单级冻结分组对齐，
     * 否则会把其他计划单的入库冻结当差额错放（changeInv 内部释放 组内冻结合计-新数量）
     *
     * @param planIds 供货计划单id集合
     * @return skuPdId -> Σ(库存备货标品+赠品 / 非库存行 receiptQuantity)
     */
    public Map<Long, BigDecimal> sumLockableSkuByPlans(Collection<Long> planIds) {
        Map<Long, BigDecimal> result = new HashMap<>();
        if (CollUtil.isEmpty(planIds)) {
            return result;
        }
        List<BizSupplyPlanProduct> products = supplyPlanProductService.listBySupplyPlanIdList(planIds.stream().toList());
        for (BizSupplyPlanProduct product : products) {
            for (BizSupplyPlanProductSku sku : CollUtil.emptyIfNull(product.getSkuList())) {
                if (Objects.isNull(sku.getSkuPdId())) {
                    continue;
                }
                BigDecimal lockable = BizPdStockUpEnum.REPERTORY.getStockUp().equals(sku.getStockUp())
                        ? AmountUtil.add(sku.getSkuNormalQuantity(), sku.getSkuGiveawayQuantity())
                        : AmountUtil.add(sku.getReceiptQuantity());
                if (lockable.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }
                result.merge(sku.getSkuPdId(), lockable, (v1, v2) -> AmountUtil.add(v1, v2));
            }
        }
        return result;
    }

    /**
     * 源单维度供货计划单聚合结果
     */
    @Data
    public static class SupplyPlanAggregate implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 已提交计划单（提交时间正序）
         */
        private List<BizSupplyPlanBase> plans = Collections.emptyList();

        /**
         * 产品行（pdId维度，属性取最早提交计划单）
         */
        private Map<Long, BizSupplyPlanProduct> productByPdId = new LinkedHashMap<>();

        /**
         * 产品行订单量累计（pdId -> [标品累计, 赠品累计]，不论是否拆出sku桶），判定"产品已全部发完"用
         */
        private Map<Long, BigDecimal[]> productQuantityByPdId = new LinkedHashMap<>();

        /**
         * sku数量汇总（pdId:skuPdId:stockUp -> 标品/赠品累计）
         */
        private Map<String, SkuQuantityAgg> skuQuantityMap = new LinkedHashMap<>();

        public boolean isEmpty() {
            return CollUtil.isEmpty(skuQuantityMap);
        }

        /**
         * 已提交计划单名下是否仍有可用产品（存在正数量的备货桶）。
         * <p>变更收口先把 spu/sku 行删空、主单延到最后才物理删除，只判主单存在会把空壳单
         * 当成出运计划单的有效支撑，导致出运单删不掉也建不起。</p>
         */
        public boolean hasUsableProduct() {
            return skuQuantityMap.values().stream().anyMatch(agg -> agg.total().compareTo(BigDecimal.ZERO) > 0);
        }
    }

    /**
     * sku+备货方式维度数量汇总
     */
    @Data
    public static class SkuQuantityAgg implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        private Long pdId;
        private Long skuPdId;
        private Integer stockUp;
        private BigDecimal normalQuantity = BigDecimal.ZERO;
        private BigDecimal giveawayQuantity = BigDecimal.ZERO;
        /**
         * 该备货桶的累计入库数量（多张计划单同键求和），出运计划单判断"有货可发"用
         */
        private BigDecimal receiptQuantity = BigDecimal.ZERO;
        /**
         * 用于补齐出运sku行快照属性的来源sku行
         */
        private BizSupplyPlanProductSku sourceSku;

        public String key() {
            return skuStockUpKey(pdId, skuPdId, stockUp);
        }

        public BigDecimal total() {
            return AmountUtil.add(normalQuantity, giveawayQuantity);
        }
    }
}
