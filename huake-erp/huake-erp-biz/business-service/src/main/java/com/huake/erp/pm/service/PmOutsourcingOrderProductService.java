package com.huake.erp.pm.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.enums.BizLabelTypeEnum;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.common.service.BizLabelRelationService;
import com.huake.erp.common.service.BizLabelService;
import com.huake.erp.common.vo.BizLabelAddVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.pm.dao.PmOutsourcingOrderProductMapper;
import com.huake.erp.pm.entity.PmOutsourcingOrder;
import com.huake.erp.pm.entity.PmOutsourcingOrderProduct;
import com.huake.erp.pm.vo.req.PmOutsourcingOrderProductUpsertVo;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 委外订单-产品信息表 服务实现类
 *
 * @author heyangyang
 * @since 2025-08-05
 */
@Service
public class PmOutsourcingOrderProductService extends ServiceImpl<PmOutsourcingOrderProductMapper, PmOutsourcingOrderProduct> {

    @Resource
    private BizProductSpuSnapshotService bizProductSpuSnapshotService;
    @Resource
    private BizProductSkuSnapshotService bizProductSkuSnapshotService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private BizLabelService bizLabelService;
    @Resource
    private BizLabelRelationService labelRelationService;

    /**
     * 批量插入
     *
     * @param order            委外订单
     * @param orderProductList 委外订单产品信息
     */
    public void insertBatch(PmOutsourcingOrder order, List<PmOutsourcingOrderProductUpsertVo> orderProductList) {
        if (CollUtil.isEmpty(orderProductList)) {
            return;
        }
        // 新增的产品快照信息
        List<BizProductSpuSnapshot> spuSnapshots = Lists.newArrayList();
        // 新增的产品sku快照信息
        List<BizProductSkuSnapshot> skuSnapshots = Lists.newArrayList();
        List<BizLabelAddVo> labels = Lists.newArrayList();
        for (PmOutsourcingOrderProductUpsertVo product : orderProductList) {
            product.setProductId(IdWorker.getId());
            product.setOrderId(order.getOrderId());
            BigDecimal saleNum = Objects.isNull(product.getSaleNum()) ? BigDecimal.ZERO : product.getSaleNum();
            product.setSaleNum(saleNum);
            // 静默生成的委外订单不带数量，避免空数量参与减法。
            product.setReplenishmentQuantity(Objects.isNull(product.getProductionNum())
                    ? null : product.getProductionNum().subtract(product.getSaleNum()));

            BizProductSpuSnapshot insertSpuSnapshot = new BizProductSpuSnapshot();
            BeanUtil.copyProperties(product, insertSpuSnapshot);
            insertSpuSnapshot.setSpuSnapshotId(IdWorker.getId());
            product.setSpuSnapshotId(insertSpuSnapshot.getSpuSnapshotId());
            spuSnapshots.add(insertSpuSnapshot);

            BizProductSkuSnapshot insertSkuSnapshot = new BizProductSkuSnapshot();
            BeanUtil.copyProperties(product, insertSkuSnapshot);
            insertSkuSnapshot.setSkuSnapshotId(IdWorker.getId());
            insertSkuSnapshot.setSpuSnapshotId(insertSpuSnapshot.getSpuSnapshotId());
            insertSkuSnapshot.setOrgId(order.getOrgId());
            insertSkuSnapshot.setTenantId(order.getTenantId());
            product.setSkuSnapshotId(insertSkuSnapshot.getSkuSnapshotId());
            skuSnapshots.add(insertSkuSnapshot);
            if (CollUtil.isNotEmpty(product.getLabels())) {
                labels.add(new BizLabelAddVo().withObjId(product.getProductId())
                        .withObjType(BizLabelTypeEnum.PRODUCT_LABEL.getType())
                        .withLabels(product.getLabels()));
            }
        }

        // 新增生产任务单产品信息
        List<PmOutsourcingOrderProduct> pmOutsourcingOrderProductList = BeanUtil.copyToList(orderProductList, PmOutsourcingOrderProduct.class);
        baseMapper.insertBatchSomeColumn(pmOutsourcingOrderProductList);
        bizLabelService.addBatchTag(labels);
        // 新增快照信息
        if (CollUtil.isNotEmpty(spuSnapshots)) {
            bizProductSpuSnapshotService.generateSnapshotWithSpu(spuSnapshots, order.getOrderId(), BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue());
            bizProductSkuSnapshotService.batchInsert(skuSnapshots);
        }
    }

    /**
     * 根据订单ID查询产品信息
     *
     * @param orderId 订单id
     * @return 订单产品信息
     */
    public List<PmOutsourcingOrderProduct> getProductByOrderId(Long orderId) {
        List<PmOutsourcingOrderProduct> result = baseMapper.getProductByOrderId(orderId);
        bizLabelService.setLabelByObjIds(result,
                PmOutsourcingOrderProduct::getProductId, BizLabelTypeEnum.PRODUCT_LABEL.getType(), "labels");
        // 设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(result, PmOutsourcingOrderProduct::getPdId, "pdMainPath");
        return result;
    }

    /**
     * 修改产品信息
     *
     * @param order            委外订单
     * @param orderProductList 委外订单产品信息
     */
    public void updateBatch(PmOutsourcingOrder order, List<PmOutsourcingOrderProductUpsertVo> orderProductList) {
        // 自动流转 不允许删除 只能修改
        if (Objects.equals(order.getSource(), 1)) {
            if (CollUtil.isEmpty(orderProductList)) {
                return;
            }
            List<BizLabelAddVo> labels = Lists.newArrayList();
            orderProductList.forEach(product -> {
                if (CollUtil.isNotEmpty(product.getLabels())) {
                    labels.add(new BizLabelAddVo().withObjId(product.getProductId())
                            .withObjType(BizLabelTypeEnum.PRODUCT_LABEL.getType())
                            .withLabels(product.getLabels()));
                }
            });
            List<PmOutsourcingOrderProduct> pmOutsourcingOrderProductList = BeanUtil.copyToList(orderProductList, PmOutsourcingOrderProduct.class);
            updateBatchById(pmOutsourcingOrderProductList);
            bizLabelService.addBatchTag(labels);
            return;
        }

        // 手动新增的 先删除 后新增
        deleteByOrderIds(Collections.singletonList(order.getOrderId()));

        // 新增
        insertBatch(order, orderProductList);
    }

    /**
     * 根据订单ID删除产品信息
     *
     * @param orderIdList 委外订单id集合
     */
    public void deleteByOrderIds(List<Long> orderIdList) {
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }

        LambdaQueryWrapper<PmOutsourcingOrderProduct> queryWrapper = new LambdaQueryWrapper<PmOutsourcingOrderProduct>()
                .in(PmOutsourcingOrderProduct::getOrderId, orderIdList);
        List<PmOutsourcingOrderProduct> dbProductList = list(queryWrapper);

        if (CollUtil.isEmpty(dbProductList)) {
            return;
        }
        // 删除快照信息
        List<Long> spuSnapshotIdList = dbProductList.stream().map(PmOutsourcingOrderProduct::getSpuSnapshotId).toList();
        List<BizProductSpuSnapshot> bizProductSpuSnapshots = bizProductSpuSnapshotService.listByIds(spuSnapshotIdList);
        Map<Long, BizProductSpuSnapshot> supSnapshotMap = bizProductSpuSnapshots.stream()
                .filter(spuSnapshot -> Objects.equals(spuSnapshot.getSnapshotOrderType(), BizSourceBillTypeEnum.OUTSOURCING_ORDER.getValue()))
                .collect(Collectors.toMap(BizProductSpuSnapshot::getSpuSnapshotId, Function.identity()));
        List<Long> removeSpuSnapshotIdList = Lists.newArrayList();
        List<Long> removeSkuSnapshotIdList = Lists.newArrayList();
        for (PmOutsourcingOrderProduct orderProduct : dbProductList) {
            BizProductSpuSnapshot spuSnapshot = supSnapshotMap.get(orderProduct.getSpuSnapshotId());
            if (Objects.isNull(spuSnapshot)) {
                continue;
            }
            removeSpuSnapshotIdList.add(orderProduct.getSpuSnapshotId());
            removeSkuSnapshotIdList.add(orderProduct.getSkuSnapshotId());
        }

        // 删除快照信息
        if (CollUtil.isNotEmpty(removeSpuSnapshotIdList)) {
            bizProductSpuSnapshotService.deleteByIds(removeSpuSnapshotIdList);
            bizProductSkuSnapshotService.deleteByIds(removeSkuSnapshotIdList);
        }
        labelRelationService.deleteByObjIds(dbProductList.stream()
                .map(PmOutsourcingOrderProduct::getProductId).toList());
        // 删除本单产品信息
        List<Long> productIdList = dbProductList.stream().map(PmOutsourcingOrderProduct::getProductId).toList();
        removeBatchByIds(productIdList);
    }

    public List<PmOutsourcingOrderProduct> queryEntryInCountBySupplyPlanId(Long supplyPlanId, Set<Long> skuIds) {
        return baseMapper.queryEntryInCountBySupplyPlanId(supplyPlanId, skuIds);
    }
}
