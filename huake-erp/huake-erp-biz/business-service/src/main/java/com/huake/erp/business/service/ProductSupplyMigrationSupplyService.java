package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.ProductSupplyMigrationMapper;
import com.huake.erp.business.entity.supply.BizSupplyPlanBase;
import com.huake.erp.business.entity.supply.BizSupplyPlanProduct;
import com.huake.erp.business.entity.supply.BizSupplyPlanProductSku;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.supply.BizSupplyPlanProductService;
import com.huake.erp.business.service.supply.BizSupplyPlanProductSkuService;
import com.huake.erp.business.vo.req.supply.BizSupplyPlanProductTempVo;
import com.huake.erp.business.vo.resp.BizSupplierProductMigrationQuantityVo;
import com.huake.erp.model.base.constants.CommonConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 一货多供服务类
 *
 * @author heyangyang
 * @since 2026-04-21
 */

@Service
@Slf4j
public class ProductSupplyMigrationSupplyService {
    @Resource
    private ProductSupplyMigrationMapper baseMapper;
    @Resource
    private BizSupplyPlanProductSkuService bizSupplyPlanProductSkuService;
    @Resource
    private BizSupplyPlanProductService bizSupplyPlanProductService;

    /**
     * 一货多供出运计划单数据处理
     *
     * @param orgId 组织Id
     */
    public void handlerSupply(Long orgId) {
        List<BizSupplyPlanBase> supplyPlanBaseList = baseMapper.selectSupplyPlanBaseByOrgId(orgId);
        List<BizSupplyPlanProductTempVo> productList = baseMapper.selectSupplyPlanProductByOrgId(orgId);
        Map<Long, List<BizSupplyPlanProductTempVo>> supplyPlanProductMap = productList.stream().collect(Collectors.groupingBy(BizSupplyPlanProductTempVo::getSupplyPlanId));
        List<BizSupplyPlanProductSku> productSkuList = new ArrayList<>();
        // 入库数量
        Map<String, BigDecimal> receiptQuantityMap = new HashMap<>();
        // 出库数量
        Map<String, BigDecimal> outboundQuantityMap = new HashMap<>();
        getQuantityMap(supplyPlanBaseList, receiptQuantityMap, outboundQuantityMap);

        List<Integer> completedStatusList = Arrays.asList(BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.CLOSED.getValue());
        // 新增供货计划单产品信息
        for (BizSupplyPlanBase bizSupplyPlanBase : supplyPlanBaseList) {
            List<BizSupplyPlanProductTempVo> supplyPlanProductList = supplyPlanProductMap.get(bizSupplyPlanBase.getId());
            if (CollUtil.isEmpty(supplyPlanProductList)) {
                log.info("供货计划单Code：{}没有产品信息", bizSupplyPlanBase.getCode());
                continue;
            }
            // 增加产品信息
            for (BizSupplyPlanProductTempVo bizSupplyPlanProduct : supplyPlanProductList) {
                BigDecimal receiptQuantity = BigDecimal.ZERO;
                BigDecimal outboundQuantity = BigDecimal.ZERO;
                if (Objects.isNull(bizSupplyPlanProduct.getSkuSnapshotId()) || Objects.equals(bizSupplyPlanProduct.getSkuSnapshotId(), 0L) || Objects.isNull(bizSupplyPlanProduct.getStockUp())) {
                    log.info("供货计划单Code：{}产品快照id：{}没有sku快照信息,新增空行", bizSupplyPlanBase.getCode(), bizSupplyPlanProduct.getSpuSnapshotId());
                    productSkuList.add(extractedSupplyPlanProductSku(bizSupplyPlanProduct, bizSupplyPlanProduct.getSkuSnapshotId(), null, null, receiptQuantity, outboundQuantity));
                    continue;
                }

                // 存在库存的数据
                if (BizPdStockUpEnum.warehousingStockUp().contains(bizSupplyPlanProduct.getStockUp())) {
                    // 已完成的取实际的出入库数量
                    if (completedStatusList.contains(bizSupplyPlanBase.getStatus())) {
                        receiptQuantity = receiptQuantityMap.getOrDefault(getQuantityKey(bizSupplyPlanBase.getSourceOrderId(), bizSupplyPlanProduct.getSkuPdId(), 0), BigDecimal.ZERO);
                        outboundQuantity = outboundQuantityMap.getOrDefault(getQuantityKey(bizSupplyPlanBase.getSourceOrderId(), bizSupplyPlanProduct.getSkuPdId(), 0), BigDecimal.ZERO);
                    }
                    productSkuList.add(extractedSupplyPlanProductSku(bizSupplyPlanProduct, bizSupplyPlanProduct.getSkuSnapshotId(),
                            BizPdStockUpEnum.REPERTORY.getStockUp(), bizSupplyPlanProduct.getLockQuantity(), receiptQuantity, outboundQuantity));
                }

                // 已完成的取实际的出入库数量
                if (completedStatusList.contains(bizSupplyPlanBase.getStatus())) {
                    receiptQuantity = receiptQuantityMap.getOrDefault(getQuantityKey(bizSupplyPlanBase.getSourceOrderId(), bizSupplyPlanProduct.getSkuPdId(), 1), BigDecimal.ZERO);
                    outboundQuantity = outboundQuantityMap.getOrDefault(getQuantityKey(bizSupplyPlanBase.getSourceOrderId(), bizSupplyPlanProduct.getSkuPdId(), 1), BigDecimal.ZERO);
                }

                // 存在采购的
                if (BizPdStockUpEnum.purchaseStockUp().contains(bizSupplyPlanProduct.getStockUp())) {
                    productSkuList.add(extractedSupplyPlanProductSku(bizSupplyPlanProduct, bizSupplyPlanProduct.getSkuSnapshotId(),
                            BizPdStockUpEnum.PURCHASE.getStockUp(), bizSupplyPlanProduct.getReplenishmentQuantity(), receiptQuantity, outboundQuantity));

                }

                // 存在生产的
                if (BizPdStockUpEnum.productionStockUp().contains(bizSupplyPlanProduct.getStockUp())) {
                    productSkuList.add(extractedSupplyPlanProductSku(bizSupplyPlanProduct, bizSupplyPlanProduct.getSkuSnapshotId(),
                            BizPdStockUpEnum.PRODUCTION.getStockUp(), bizSupplyPlanProduct.getReplenishmentQuantity(), receiptQuantity, outboundQuantity));
                }

                // 存在委外的
                if (BizPdStockUpEnum.outsourcingStockUp().contains(bizSupplyPlanProduct.getStockUp())) {
                    productSkuList.add(extractedSupplyPlanProductSku(bizSupplyPlanProduct, bizSupplyPlanProduct.getSkuSnapshotId(),
                            BizPdStockUpEnum.OUTSOURCING.getStockUp(), bizSupplyPlanProduct.getReplenishmentQuantity(), receiptQuantity, outboundQuantity));
                }
            }
        }

        // 无数据的时候进行数据组装
        if (CollUtil.isNotEmpty(productSkuList)) {
            List<List<BizSupplyPlanProductSku>> partition = Lists.partition(productSkuList, 2000);
            for (List<BizSupplyPlanProductSku> bizSupplyPlanProductSkus : partition) {
                bizSupplyPlanProductSkuService.getBaseMapper().insertBatch(bizSupplyPlanProductSkus);
            }

            List<BizSupplyPlanProduct> updateProductList = Lists.newArrayList();
            Map<Long, List<BizSupplyPlanProductSku>> productIdMap = productSkuList.stream().collect(Collectors.groupingBy(BizSupplyPlanProductSku::getProductId));
            for (Map.Entry<Long, List<BizSupplyPlanProductSku>> entry : productIdMap.entrySet()) {
                BizSupplyPlanProduct bizSupplyPlanProduct = new BizSupplyPlanProduct();
                bizSupplyPlanProduct.setProductId(entry.getKey());

                List<BizSupplyPlanProductSku> productSkus = entry.getValue();
                BigDecimal receiptQuantity = productSkus.stream().map(BizSupplyPlanProductSku::getReceiptQuantity).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
                BigDecimal outboundQuantity = productSkus.stream().map(BizSupplyPlanProductSku::getNormalOutboundQuantity).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
                bizSupplyPlanProduct.setReceiptQuantity(receiptQuantity);
                bizSupplyPlanProduct.setNormalOutboundQuantity(outboundQuantity);
                updateProductList.add(bizSupplyPlanProduct);
            }

            for (BizSupplyPlanProduct bizSupplyPlanProduct : updateProductList) {
                LambdaUpdateWrapper<BizSupplyPlanProduct> updateWrapper = new LambdaUpdateWrapper<BizSupplyPlanProduct>()
                        .eq(BizSupplyPlanProduct::getProductId, bizSupplyPlanProduct.getProductId())
                        .set(BizSupplyPlanProduct::getReceiptQuantity, bizSupplyPlanProduct.getReceiptQuantity())
                        .set(BizSupplyPlanProduct::getNormalOutboundQuantity, bizSupplyPlanProduct.getNormalOutboundQuantity());
                bizSupplyPlanProductService.update(updateWrapper);
            }

        }
    }

    /**
     * 组装供货计划单产品SKU信息
     *
     * @param bizSupplyPlanProduct 供货计划单产品信息
     * @param skuSnapshotId
     * @param stockUp
     * @param pdCount
     * @param receiptQuantity
     * @param outboundQuantity
     * @return
     */
    private static BizSupplyPlanProductSku extractedSupplyPlanProductSku(BizSupplyPlanProductTempVo bizSupplyPlanProduct, Long skuSnapshotId,
                                                                         Integer stockUp, BigDecimal pdCount, BigDecimal receiptQuantity,
                                                                         BigDecimal outboundQuantity) {
        BizSupplyPlanProductSku bizSupplyPlanProductSku = new BizSupplyPlanProductSku();
        bizSupplyPlanProductSku.setProductSkuId(IdWorker.getId());
        bizSupplyPlanProductSku.setSkuSnapshotId(skuSnapshotId);
        bizSupplyPlanProductSku.setProductId(bizSupplyPlanProduct.getId());
        bizSupplyPlanProductSku.setStockUp(stockUp);
        bizSupplyPlanProductSku.setSkuNormalQuantity(pdCount);
        bizSupplyPlanProductSku.setReceiptQuantity(receiptQuantity);
        bizSupplyPlanProductSku.setNormalOutboundQuantity(outboundQuantity);
        return bizSupplyPlanProductSku;
    }

    /**
     * 获取入库出库数量
     *
     * @param supplyPlanBaseList  供货计划单列表
     * @param receiptQuantityMap  入库数量
     * @param outboundQuantityMap 出库数量
     */
    private void getQuantityMap(List<BizSupplyPlanBase> supplyPlanBaseList, Map<String, BigDecimal> receiptQuantityMap, Map<String, BigDecimal> outboundQuantityMap) {
        // 只查询已完成的供货计划单的销售订单数据
        List<Long> orderIdList = supplyPlanBaseList.stream().filter(plan -> Arrays.asList(BizOrderStatusEnum.COMPLETED.getValue(), BizOrderStatusEnum.CLOSED.getValue()).contains(plan.getStatus()))
                .map(BizSupplyPlanBase::getSourceOrderId).toList();
        if (CollUtil.isEmpty(orderIdList)) {
            return;
        }

        // 供货计划单的出入库数量查询
        List<BizSupplierProductMigrationQuantityVo> receiptQuantityList = baseMapper.selectReceiptQuantityByOrderIdList(orderIdList);
        handlerCalculate(receiptQuantityList, receiptQuantityMap);

        // 获取出库数量
        List<BizSupplierProductMigrationQuantityVo> outboundQuantityList = baseMapper.selectOutboundQuantityByOrderIdList(orderIdList);
        handlerCalculate(outboundQuantityList, outboundQuantityMap);
    }

    /**
     * 计算出入库数量
     *
     * @param receiptQuantityList 入库数量
     * @param quantityMap         出入库数量组装数据
     */
    private void handlerCalculate(List<BizSupplierProductMigrationQuantityVo> receiptQuantityList, Map<String, BigDecimal> quantityMap) {
        if (CollUtil.isEmpty(receiptQuantityList)) {
            return;
        }

        // 分组按照订单Id
        Map<Long, List<BizSupplierProductMigrationQuantityVo>> supplyPlanProductQuantityMap = receiptQuantityList.stream()
                .collect(Collectors.groupingBy(BizSupplierProductMigrationQuantityVo::getOrderId));
        for (Map.Entry<Long, List<BizSupplierProductMigrationQuantityVo>> entry : supplyPlanProductQuantityMap.entrySet()) {
            // 当前单据的所有入库数量
            List<BizSupplierProductMigrationQuantityVo> quantityVoList = entry.getValue();

            // 获取第一个单据的信息，组装数据使用
            BizSupplierProductMigrationQuantityVo bizSupplyPlanProductQuantityVo = entry.getValue().get(0);

            BigDecimal stockQuantity = quantityVoList.stream().filter(quantityVo -> StringUtils.equals(CommonConstants.SALE_ORDER_CODE_EMPTY, quantityVo.getSaleOrderCode()))
                    .map(BizSupplierProductMigrationQuantityVo::getOperateCount).reduce(BigDecimal.ZERO, BigDecimal::add);
            quantityMap.put(getQuantityKey(bizSupplyPlanProductQuantityVo.getOrderId(), bizSupplyPlanProductQuantityVo.getPdId(), 0), stockQuantity);

            BigDecimal outboundQuantity = quantityVoList.stream().filter(quantityVo -> !StringUtils.equals(CommonConstants.SALE_ORDER_CODE_EMPTY, quantityVo.getSaleOrderCode()))
                    .map(BizSupplierProductMigrationQuantityVo::getOperateCount).reduce(BigDecimal.ZERO, BigDecimal::add);
            quantityMap.put(getQuantityKey(bizSupplyPlanProductQuantityVo.getOrderId(), bizSupplyPlanProductQuantityVo.getPdId(), 1), outboundQuantity);
        }
    }

    /**
     * 获取入库数量key
     *
     * @param saleId      销售订单Id
     * @param skuId       skuId
     * @param stockUpType 库存类型 0 表示库存 1 表示非库存数据
     * @return 入库数量key
     */
    public String getQuantityKey(Long saleId, Long skuId, Integer stockUpType) {
        return String.valueOf(saleId).concat(".").concat(String.valueOf(skuId)).concat(".").concat(String.valueOf(stockUpType));
    }

}
