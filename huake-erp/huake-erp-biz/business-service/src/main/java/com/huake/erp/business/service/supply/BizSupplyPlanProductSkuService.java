package com.huake.erp.business.service.supply;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizProductionOrderProductMapper;
import com.huake.erp.business.dao.BizPurchaseOrderProductMapper;
import com.huake.erp.business.dao.BizSupplyPlanProductSkuMapper;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.pm.dao.PmOutsourcingOrderProductMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrderProduct;
import com.huake.erp.wms.dao.WmsEntryProductMapper;
import com.huake.erp.wms.entity.WmsEntryProduct;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 供货计划产品sku信息表 服务实现类
 *
 * @author heyangyang
 * @since 2026-04-21
 */
@Service
public class BizSupplyPlanProductSkuService extends ServiceImpl<BizSupplyPlanProductSkuMapper, BizSupplyPlanProductSku> implements IService<BizSupplyPlanProductSku> {

    @Resource
    private BizSupplyPlanProductService supplyPlanProductService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private BizProductionOrderProductMapper productionOrderProductMapper;
    @Resource
    private PmOutsourcingOrderProductMapper outsourcingOrderProductMapper;
    @Resource
    private BizPurchaseOrderProductMapper purchaseOrderProductMapper;
    @Resource
    private WmsEntryProductMapper entryProductMapper;

    /**
     * 更加供货计划单id获取供货计划单sku信息
     *
     * @param supplyPlanIds 供货计划单id
     * @return 供货计划单sku信息
     */
    public List<BizSupplyPlanProductSku> getSupplyPlanProductSkuList(List<Long> supplyPlanIds) {
        List<BizSupplyPlanProduct> supplyPlanProducList = supplyPlanProductService.listBySupplyPlanIdList(supplyPlanIds);
        if (CollUtil.isEmpty(supplyPlanProducList)) {
            return Lists.newArrayList();
        }
        return supplyPlanProducList.stream().flatMap(supplyPlanProduct -> supplyPlanProduct.getSkuList().stream()).toList();
    }

    /**
     * 删除供货计划单sku信息
     *
     * @param supplyPlanId 供货计划单id
     */
    public void deleteBySupplyPlanId(Long supplyPlanId) {
        deleteBySupplyPlanId(supplyPlanId, null);
    }

    /**
     * 删除供货计划单sku信息（拆单场景：同源其他计划单复用的快照不能删除）
     *
     * @param supplyPlanId       供货计划单id
     * @param protectSnapshotIds 需要保护的sku快照id（被同源其他计划单引用），不删除
     */
    public void deleteBySupplyPlanId(Long supplyPlanId, Set<Long> protectSnapshotIds) {
        if (Objects.isNull(supplyPlanId)) {
            return;
        }

        // 同步删除产品sku快照信息
        List<BizSupplyPlanProduct> supplyPlanProducList = supplyPlanProductService.listBySupplyPlanIdList(Lists.newArrayList(supplyPlanId));

        List<Long> productSkuIds = supplyPlanProducList.stream()
                .flatMap(supplyPlanProduct -> supplyPlanProduct.getSkuList().stream().map(BizSupplyPlanProductSku::getProductSkuId)).toList();
        // 删除快照信息 (销售订单来源的需要删除，售后来源的不需要删除)；
        // 被同源其他计划单复用的快照需要保留，否则会破坏其他单据的sku快照信息
        List<Long> candidateSnapshotIds = supplyPlanProducList.stream()
                .flatMap(supplyPlanProduct -> supplyPlanProduct.getSkuList().stream().map(BizSupplyPlanProductSku::getSkuSnapshotId))
                .filter(Objects::nonNull)
                .filter(snapshotId -> CollUtil.isEmpty(protectSnapshotIds) || !protectSnapshotIds.contains(snapshotId))
                .distinct()
                .toList();
        // 计划sku快照会被生产任务单/委外订单匹配复用时，被下游引用的不能删除，否则下游单据快照引用悬空
        Set<Long> downstreamReferenced = collectDownstreamReferencedSnapshotIds(candidateSnapshotIds);
        List<Long> skuSnapshotIds = candidateSnapshotIds.stream()
                .filter(snapshotId -> !downstreamReferenced.contains(snapshotId))
                .toList();
        productSpuSnapshotService.deleteBySkuIds(skuSnapshotIds);

        // 删除sku信息
        removeBatchByIds(productSkuIds);
    }

    /**
     * 收集被下游单据产品行引用的sku快照id（生产任务单/委外订单与供货计划共享快照，采购/入库防御性检查）
     *
     * @param skuSnapshotIds 候选删除的sku快照id
     * @return 已被下游引用的快照id集合
     */
    private Set<Long> collectDownstreamReferencedSnapshotIds(List<Long> skuSnapshotIds) {
        if (CollUtil.isEmpty(skuSnapshotIds)) {
            return Collections.emptySet();
        }
        Set<Long> referenced = new HashSet<>();
        productionOrderProductMapper.selectList(new LambdaQueryWrapper<BizProductionOrderProduct>()
                        .select(BizProductionOrderProduct::getSkuSnapshotId)
                        .in(BizProductionOrderProduct::getSkuSnapshotId, skuSnapshotIds))
                .forEach(p -> referenced.add(p.getSkuSnapshotId()));
        outsourcingOrderProductMapper.selectList(new LambdaQueryWrapper<PmOutsourcingOrderProduct>()
                        .select(PmOutsourcingOrderProduct::getSkuSnapshotId)
                        .in(PmOutsourcingOrderProduct::getSkuSnapshotId, skuSnapshotIds))
                .forEach(p -> referenced.add(p.getSkuSnapshotId()));
        purchaseOrderProductMapper.selectList(new LambdaQueryWrapper<BizPurchaseOrderProduct>()
                        .select(BizPurchaseOrderProduct::getSkuSnapshotId)
                        .in(BizPurchaseOrderProduct::getSkuSnapshotId, skuSnapshotIds))
                .forEach(p -> referenced.add(p.getSkuSnapshotId()));
        entryProductMapper.selectList(new LambdaQueryWrapper<WmsEntryProduct>()
                        .select(WmsEntryProduct::getSkuSnapshotId)
                        .in(WmsEntryProduct::getSkuSnapshotId, skuSnapshotIds))
                .forEach(p -> referenced.add(p.getSkuSnapshotId()));
        return referenced;
    }

    /**
     * 获取供货计划单产品sku信息
     *
     * @param productIdList 产品id集合
     * @return 供货计划单产品sku信息
     */
    public List<BizSupplyPlanProductSku> getSupplyPlanProductSkuListByProductIdList(List<Long> productIdList) {
        if (CollUtil.isEmpty(productIdList)) {
            return Lists.newArrayList();
        }
        return baseMapper.getSupplyPlanProductSkuListByProductIdList(productIdList);
    }
}
