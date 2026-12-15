package com.huake.erp.business.service;


import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizProductionOrderProductMapper;
import com.huake.erp.business.entity.BizProductionOrderBase;
import com.huake.erp.business.entity.BizProductionOrderProduct;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizLabelTypeEnum;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.vo.req.BizProductionOrderProductUpdateVo;
import com.huake.erp.common.service.BizLabelRelationService;
import com.huake.erp.common.service.BizLabelService;
import com.huake.erp.common.vo.BizLabelAddVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * 生产任务单-产品信息表(BizProductionOrderProduct)表服务实现类
 *
 * @author jiangzc
 * @since 2023-04-04
 */

@Service
@Slf4j
public class BizProductionOrderProductService extends ServiceImpl<BizProductionOrderProductMapper, BizProductionOrderProduct> {

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private BizSupplyPlanProductService bizSupplyPlanProductService;
    @Resource
    private BizProductSpuSnapshotService bizProductSpuSnapshotService;
    @Resource
    private BizProductSkuSnapshotService bizProductSkuSnapshotService;
    @Resource
    private BizLabelService bizLabelService;
    @Resource
    private BizLabelRelationService labelRelationService;

    /**
     * 根据单据id获取产品信息列表
     *
     * @param orderId 单据id
     * @return 产品信息列表
     */
    public List<BizProductionOrderProduct> getBizProductionOrderProductByOrderId(Long orderId) {
        List<BizProductionOrderProduct> orderProducts = baseMapper.getProductByOrderId(orderId);
        // 设置产品主图
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(orderProducts, BizProductionOrderProduct::getPdId, "pdMainPath");
        bizLabelService.setLabelByObjIds(orderProducts,
                BizProductionOrderProduct::getId, BizLabelTypeEnum.PRODUCT_LABEL.getType(), "labels");
        return orderProducts;
    }

    /**
     * 修改产品信息
     *
     * @param productionOrderBase 生产订单信息
     * @param productList         产品信息列表
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateProducts(BizProductionOrderBase productionOrderBase, List<BizProductionOrderProductUpdateVo> productList) {
        // 删除历史数据
        deleteByOrderIds(Collections.singletonList(productionOrderBase.getId()));

        // 新增数据
        insertBatch(productionOrderBase, productList);
    }

    /**
     * 删除生产任务单产品信息以及快照信息
     *
     * @param orderIdList 生产任务单id集合
     */
    public void deleteByOrderIds(List<Long> orderIdList) {
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }

        LambdaQueryWrapper<BizProductionOrderProduct> queryWrapper = new LambdaQueryWrapper<BizProductionOrderProduct>()
                .in(BizProductionOrderProduct::getOrderId, orderIdList);
        List<BizProductionOrderProduct> dbProductList = list(queryWrapper);

        if (CollUtil.isEmpty(dbProductList)) {
            return;
        }
        // 删除快照信息
        List<Long> spuSnapshotIdList = dbProductList.stream().map(BizProductionOrderProduct::getSpuSnapshotId).toList();
        List<BizProductSpuSnapshot> bizProductSpuSnapshots = bizProductSpuSnapshotService.listByIds(spuSnapshotIdList);
        Map<Long, BizProductSpuSnapshot> supSnapshotMap = bizProductSpuSnapshots.stream()
                .filter(spuSnapshot -> Objects.equals(spuSnapshot.getSnapshotOrderType(), BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue()))
                .collect(Collectors.toMap(BizProductSpuSnapshot::getSpuSnapshotId, Function.identity()));
        List<Long> removeSpuSnapshotIdList = Lists.newArrayList();
        List<Long> removeSkuSnapshotIdList = Lists.newArrayList();
        for (BizProductionOrderProduct orderProduct : dbProductList) {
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

        // 删除本单产品信息
        List<Long> productIdList = dbProductList.stream().map(BizProductionOrderProduct::getId).toList();
        labelRelationService.deleteByObjIds(productIdList);
        removeBatchByIds(productIdList);
    }

    /**
     * 根据生产任务单id分页获取相关产品信息列表
     *
     * @param orderId 生产任务单id
     * @param page    分页对象
     * @return 产品信息列表
     */
    public Page<BizProductionOrderProduct> findProductByOrderId(Long orderId, Page<BizProductionOrderProduct> page) {
        Page<BizProductionOrderProduct> orderProductPage = baseMapper.getProductByOrderId(orderId, page);
        if (CollUtil.isEmpty(orderProductPage.getRecords())) {
            return orderProductPage;
        }

        List<Long> pdIds = orderProductPage.getRecords().stream().map(BizProductionOrderProduct::getPdId).toList();
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        for (BizProductionOrderProduct product : orderProductPage.getRecords()) {
            product.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
        }
        bizLabelService.setLabelByObjIds(orderProductPage.getRecords(),
                BizProductionOrderProduct::getId, BizLabelTypeEnum.PRODUCT_LABEL.getType(), "labels");
        return orderProductPage;
    }

    /**
     * 新增产品以及快照信息
     * 判断是否存在源单
     * 不存在源单、直接新增快照信息
     * 存在源单，比对源单的spu信息是否一致 一致使用spu的快照信息   sku是否一致 一致使用供货计划单的快照信息
     * spu一致 sku不一致 则spu使用销售订单的快照信息  sku新增快照信息 (作废： 否则后面不知道怎么删除)
     *
     * @param productList         产品信息
     * @param productionOrderBase 生产任务单基础信息
     */
    public void insertBatch(BizProductionOrderBase productionOrderBase, List<BizProductionOrderProductUpdateVo> productList) {
        if (CollUtil.isEmpty(productList)) {
            return;
        }

        // 1. 处理源单相关逻辑
        Map<Long, List<BizSupplyPlanProduct>> sourceSnapshotMap = getSourceSnapshotMap(productionOrderBase);

        // 2. 准备待插入的数据
        BatchInsertData batchData = prepareBatchInsertData(productionOrderBase, productList, sourceSnapshotMap);

        // 3. 执行批量插入
        executeBatchInsert(batchData, productionOrderBase);
    }

    /**
     * 获取源单快照映射
     *
     * @param productionOrderBase 生产任务单基础信息
     * @return 源单快照映射
     */
    private Map<Long, List<BizSupplyPlanProduct>> getSourceSnapshotMap(BizProductionOrderBase productionOrderBase) {
        if (Objects.isNull(productionOrderBase.getSourceOrderId())) {
            return Collections.emptyMap();
        }

        List<BizSupplyPlanProduct> sourceProducts = bizSupplyPlanProductService.selectSupplyPlanProductSnapshot(
                productionOrderBase.getSaleId(), productionOrderBase.getSaleType());

        return sourceProducts.stream().collect(Collectors.groupingBy(BizSupplyPlanProduct::getPdId));
    }

    /**
     * 准备批量插入所需的数据
     *
     * @param productionOrderBase 生产任务单基础信息
     * @param productList         产品信息
     * @param sourceSnapshotMap   源单快照映射
     * @return 批量插入所需数据
     */
    private BatchInsertData prepareBatchInsertData(BizProductionOrderBase productionOrderBase,
                                                   List<BizProductionOrderProductUpdateVo> productList,
                                                   Map<Long, List<BizSupplyPlanProduct>> sourceSnapshotMap) {
        BatchInsertData data = new BatchInsertData();

        // 先将所有产品添加到productList
        data.productList.addAll(productList);

        for (BizProductionOrderProductUpdateVo product : productList) {
            // 设置基础信息
            setupProductBaseInfo(product, productionOrderBase);

            // 处理标签
            processProductLabels(product, data.labels);

            // 处理快照信息
            processSnapshots(product, productionOrderBase, sourceSnapshotMap, data);
        }

        return data;
    }

    /**
     * 设置产品基础信息
     *
     * @param product             产品信息
     * @param productionOrderBase 生产任务单基础信息
     */
    private void setupProductBaseInfo(BizProductionOrderProductUpdateVo product,
                                      BizProductionOrderBase productionOrderBase) {
        product.setId(IdWorker.getId());
        product.setTenantId(productionOrderBase.getTenantId());
        product.setOrderId(productionOrderBase.getId());

        // 页面将0视为未填写的入库成本；有分项时按物料费与费用重建，无成本依据则保留NULL。
        BigDecimal warehouseCost = product.getWarehouseCost();
        if (warehouseCost == null || warehouseCost.signum() == 0) {
            BigDecimal materialCost = product.getMaterialCost();
            BigDecimal cost = product.getCost();
            if (materialCost != null || cost != null) {
                warehouseCost = (materialCost == null ? BigDecimal.ZERO : materialCost)
                        .add(cost == null ? BigDecimal.ZERO : cost);
                product.setWarehouseCost(warehouseCost);
            } else {
                warehouseCost = null;
            }
        }
        product.setBaseCurrencyProductAmount(warehouseCost);

        // 无源单时设置默认数量
        if (Objects.isNull(productionOrderBase.getSourceOrderId())) {
            log.info("无源单，设置销售数量为0: orderId={}", productionOrderBase.getId());
            product.setSaleNum(BigDecimal.ZERO);
            product.setReplenishmentQuantity(product.getProductionNum());
        }
    }

    /**
     * 处理产品标签
     *
     * @param product   产品信息
     * @param labelList 标签信息
     */
    private void processProductLabels(BizProductionOrderProductUpdateVo product,
                                      List<BizLabelAddVo> labelList) {
        if (CollUtil.isNotEmpty(product.getLabels())) {
            labelList.add(new BizLabelAddVo()
                    .withObjId(product.getId())
                    .withObjType(BizLabelTypeEnum.PRODUCT_LABEL.getType())
                    .withLabels(product.getLabels()));
        }
    }

    /**
     * 处理快照信息
     *
     * @param product             待插入的产品信息
     * @param productionOrderBase 订单信息
     * @param sourceSnapshotMap   源单快照映射
     * @param data                批量插入数据
     */
    private void processSnapshots(BizProductionOrderProductUpdateVo product,
                                  BizProductionOrderBase productionOrderBase,
                                  Map<Long, List<BizSupplyPlanProduct>> sourceSnapshotMap,
                                  BatchInsertData data) {
        List<BizSupplyPlanProduct> sourceProducts = sourceSnapshotMap.getOrDefault(product.getPdId(), new ArrayList<>());
        // 如果存在匹配的源单产品，则复用快照
        for (BizSupplyPlanProduct sourceProduct : sourceProducts) {
            for (BizSupplyPlanProductSku planProductSku : sourceProduct.getSkuList()) {
                if (planProductSku.getSkuSnapshotId().equals(product.getSkuSnapshotId())) {
                    product.setSpuSnapshotId(sourceProduct.getSpuSnapshotId());
                    product.setSkuSnapshotId(planProductSku.getSkuSnapshotId());
                    return;
                }
            }
        }

        // 如果存在匹配的源单产品，则复用快照
//        if (CollUtil.isNotEmpty(sourceProducts) &&
//                sourceProducts.stream().anyMatch(s -> s.getSkuPdId().equals(product.getSkuPdId()))) {
//
//            BizSupplyPlanProduct matchedProduct = sourceProducts.get(0);
//            product.setSpuSnapshotId(matchedProduct.getSpuSnapshotId());
//
//            BizSupplyPlanProduct skuProduct = sourceProducts.stream()
//                    .filter(s -> s.getSkuPdId().equals(product.getSkuPdId()))
//                    .findFirst().orElse(null);
//
//            if (Objects.nonNull(skuProduct)) {
//                product.setSkuSnapshotId(skuProduct.getSkuSnapshotId());
//            }
//            return;
//        }

        // 创建新的快照
        createNewSnapshots(product, productionOrderBase, data.spuSnapshots, data.skuSnapshots);
    }

    /**
     * 创建新的快照信息
     *
     * @param product             产品信息
     * @param productionOrderBase 订单信息
     * @param spuSnapshots        SPU快照列表
     * @param skuSnapshots        SKU快照列表
     */
    private void createNewSnapshots(BizProductionOrderProductUpdateVo product,
                                    BizProductionOrderBase productionOrderBase,
                                    List<BizProductSpuSnapshot> spuSnapshots,
                                    List<BizProductSkuSnapshot> skuSnapshots) {

        // 创建SPU快照
        BizProductSpuSnapshot spuSnapshot = new BizProductSpuSnapshot();
        BeanUtil.copyProperties(product, spuSnapshot);
        spuSnapshot.setSpuSnapshotId(IdWorker.getId());
        product.setSpuSnapshotId(spuSnapshot.getSpuSnapshotId());
        spuSnapshots.add(spuSnapshot);

        // 创建SKU快照
        BizProductSkuSnapshot skuSnapshot = new BizProductSkuSnapshot();
        BeanUtil.copyProperties(product, skuSnapshot);
        skuSnapshot.setSkuSnapshotId(IdWorker.getId());
        skuSnapshot.setSpuSnapshotId(spuSnapshot.getSpuSnapshotId());
        skuSnapshot.setOrgId(productionOrderBase.getOrgId());
        skuSnapshot.setTenantId(productionOrderBase.getTenantId());
        product.setSkuSnapshotId(skuSnapshot.getSkuSnapshotId());
        skuSnapshots.add(skuSnapshot);
    }

    /**
     * 执行批量插入操作
     *
     * @param data                批量插入数据
     * @param productionOrderBase 订单信息
     */
    private void executeBatchInsert(BatchInsertData data, BizProductionOrderBase productionOrderBase) {
        // 插入标签
        if (CollUtil.isNotEmpty(data.labels)) {
            bizLabelService.addBatchTag(data.labels);
        }

        // 插入生产任务单产品信息
        List<BizProductionOrderProduct> orderProducts =
                BeanUtil.copyToList(data.productList, BizProductionOrderProduct.class);
        baseMapper.insertBatchSomeColumn(orderProducts);

        // 插入快照信息
        if (CollUtil.isNotEmpty(data.spuSnapshots)) {
            bizProductSpuSnapshotService.generateSnapshotWithSpu(
                    data.spuSnapshots,
                    productionOrderBase.getId(),
                    BizSourceBillTypeEnum.PRODUCTION_TASK_SHEET.getValue()
            );
            bizProductSkuSnapshotService.batchInsert(data.skuSnapshots);
        }
    }

    /**
     * 批量插入数据容器
     */
    private static class BatchInsertData {
        List<BizLabelAddVo> labels = Lists.newArrayList();
        List<BizProductSpuSnapshot> spuSnapshots = Lists.newArrayList();
        List<BizProductSkuSnapshot> skuSnapshots = Lists.newArrayList();
        List<BizProductionOrderProductUpdateVo> productList = Lists.newArrayList(); // 确保已初始化
    }
}

