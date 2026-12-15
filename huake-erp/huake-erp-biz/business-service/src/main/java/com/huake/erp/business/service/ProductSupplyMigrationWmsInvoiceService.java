package com.huake.erp.business.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.huake.erp.business.dao.ProductSupplyMigrationMapper;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.resp.BizSupplierProductInvoiceVo;
import com.huake.erp.business.vo.resp.BizSupplierProductMigrationQuantityVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.FmsErrorCode;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.system.util.NumberCompareUtil;
import com.huake.erp.wms.entity.WmsInvoiceBase;
import com.huake.erp.wms.entity.WmsInvoiceProductSku;
import com.huake.erp.wms.vo.resp.WmsInvoiceProductMigrationVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 一货多供服务类
 *
 * @author heyangyang
 * @since 2026-04-21
 */

@Service
@Slf4j
public class ProductSupplyMigrationWmsInvoiceService {

    @Resource
    private ProductSupplyMigrationMapper baseMapper;

    /**
     * 一货多供出运计划单数据处理
     *
     * @param orgId 组织Id
     */
    public void handlerWmsInvoice(Long orgId) {
        List<WmsInvoiceBase> invoiceBaseList = baseMapper.selectWmsInvoiceByOrgId(orgId);

        if (CollUtil.isEmpty(invoiceBaseList)) {
            return;
        }

        // 合并单id信息
        List<Long> mergeIdList = invoiceBaseList.stream().filter(WmsInvoiceBase::getIsMerged).map(WmsInvoiceBase::getParentId).distinct().toList();

        // 需要移除合并单且非作废的的数据进行处理
        List<WmsInvoiceBase> noMergeWmsInvoice = invoiceBaseList.stream().filter(invoiceBase -> !mergeIdList.contains(invoiceBase.getInvoiceId()))
                .toList();
        List<WmsInvoiceProductSku> wmsInvoiceProductSkus = handlerNoMergeWmsInvoice(noMergeWmsInvoice);

        // 合并单的数据处理
        List<WmsInvoiceBase> mergeWmsInvoiceList = invoiceBaseList.stream().filter(invoiceBase -> mergeIdList.contains(invoiceBase.getInvoiceId())).toList();
        handlerMergeWmsInvoice(mergeIdList, mergeWmsInvoiceList, wmsInvoiceProductSkus);

        // 作废单处理
        List<WmsInvoiceBase> cancelWmsInvoice = invoiceBaseList.stream().filter(invoiceBase -> Objects.equals(invoiceBase.getBillStatus(), BizOrderStatusEnum.CANCELLED.getValue())).toList();
        handlerCancelWmsInvoice(cancelWmsInvoice);

        if (CollUtil.isNotEmpty(wmsInvoiceProductSkus)) {
            List<List<WmsInvoiceProductSku>> partition = Lists.partition(wmsInvoiceProductSkus, 1000);
            for (List<WmsInvoiceProductSku> invoiceProductSkus : partition) {
                baseMapper.insertBatchInvoiceProductSku(invoiceProductSkus);
            }
        }

    }

    /**
     * 处理非合并单
     *
     * @param noMergeWmsInvoiceList 未合并的出运计划单
     * @return
     */
    private List<WmsInvoiceProductSku> handlerNoMergeWmsInvoice(List<WmsInvoiceBase> noMergeWmsInvoiceList) {
        if (CollUtil.isEmpty(noMergeWmsInvoiceList)) {
            return Lists.newArrayList();
        }
        // 要新增的产品sku信息
        List<WmsInvoiceProductSku> invoiceProductSkuList = Lists.newArrayList();

        List<Long> saleIdList = noMergeWmsInvoiceList.stream().map(WmsInvoiceBase::getSaleId).distinct().toList();
        List<List<Long>> saleIdPartitionList = Lists.partition(saleIdList, 1000);
        // 出运计划单1000条算作一个批次进行数据查询
        for (List<Long> saleIds : saleIdPartitionList) {
            // 出口订单处理
            invoiceProductSkuList.addAll(handlerExportOrder(saleIds, noMergeWmsInvoiceList));

            // 内销订单处理
            invoiceProductSkuList.addAll(handlerDomesticSaleOrder(saleIds, noMergeWmsInvoiceList));

            // 赠品订单处理
            invoiceProductSkuList.addAll(handlerGiftOrder(saleIds, noMergeWmsInvoiceList));

            // 售后服务单处理
            invoiceProductSkuList.addAll(handlerAfterSaleOrder(saleIds, noMergeWmsInvoiceList));

        }
        return invoiceProductSkuList;
    }

    /**
     * 处理出口订单
     *
     * @param saleIds               销售订单Id列表
     * @param noMergeWmsInvoiceList 未合并的出运计划单
     * @return 出运计划单sku信息
     */
    private List<WmsInvoiceProductSku> handlerExportOrder(List<Long> saleIds, List<WmsInvoiceBase> noMergeWmsInvoiceList) {
        // 销售订单是出口订单，源单也是出口订单的数据
        List<WmsInvoiceBase> invoiceBaseExportList = noMergeWmsInvoiceList.stream().filter(invoice -> saleIds.contains(invoice.getSaleId()))
                .filter(invoice -> Objects.equals(invoice.getSourceOrderType(), BizSourceBillTypeEnum.EXPORT_ORDER.getValue()))
                .toList();
        List<WmsInvoiceProductSku> invoiceProductSkuBatch = Lists.newArrayList();
        if (CollUtil.isEmpty(invoiceBaseExportList)) {
            return invoiceProductSkuBatch;
        }

        // 获取出运计划单的产品信息
        List<Long> invoiceIdList = invoiceBaseExportList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        List<WmsInvoiceProductMigrationVo> wmsInvoiceProducts = baseMapper.selectWmsInvoiceProductByInvoiceIdList(invoiceIdList);
        Map<Long, List<WmsInvoiceProductMigrationVo>> invoiceProductMap = wmsInvoiceProducts.stream().collect(Collectors.groupingBy(WmsInvoiceProductMigrationVo::getInvoiceId));

        List<Long> saleIdList = invoiceBaseExportList.stream().map(WmsInvoiceBase::getSaleId).toList();
        // 构建出运计划单的总数量信息
        Map<String, BigDecimal> quantityMap = handlerExportQuantityMap(saleIdList);

        // 获取冻结数量
        Map<String, BigDecimal> receiptQuantityMap = handlerReceiptQuantityMap(saleIdList);

        // 构建已发货数量
        Map<String, BigDecimal> sendQuantityMap = new HashMap<>();

        // 绑定数量进行数据组装
        List<Long> ibdRelationIdList = getInvoiceIdList(invoiceBaseExportList);
        List<BizSupplierProductMigrationQuantityVo> ibdQuantityList = baseMapper.selectIbdQuantityByOrderIdList(saleIdList, ibdRelationIdList);


        for (WmsInvoiceBase wmsInvoiceBase : invoiceBaseExportList) {
            List<WmsInvoiceProductMigrationVo> invoiceProductList = invoiceProductMap.get(wmsInvoiceBase.getInvoiceId());

            if (CollUtil.isEmpty(invoiceProductList)) {
                log.info("组织id：{}, 出运计划单编码：{}， 获取产品信息失败", wmsInvoiceBase.getOrgId(), wmsInvoiceBase.getBillCode());
                continue;
            }

            // 当前出运计划单的绑定数量
            Map<String, BigDecimal> skuBdQuantityMap = new HashMap<>();
            Long relationInvoiceId = NumberCompareUtil.isGreaterThanZero(wmsInvoiceBase.getParentId()) ? wmsInvoiceBase.getParentId() : wmsInvoiceBase.getInvoiceId();
            List<BizSupplierProductMigrationQuantityVo> list = ibdQuantityList.stream().filter(ibdQuantity -> Objects.equals(ibdQuantity.getRelationId(), relationInvoiceId)).toList();
            for (BizSupplierProductMigrationQuantityVo bizSupplierProductMigrationQuantityVo : list) {
                if (!bizSupplierProductMigrationQuantityVo.getOrderId().equals(wmsInvoiceBase.getSaleId())) {
                    continue;
                }
                // 库存
                String skuPrimaryKey = getProductPrimaryKey(wmsInvoiceBase.getSaleId(), bizSupplierProductMigrationQuantityVo.getPdId(), 0);
                if (!StringUtils.equals(CommonConstants.SALE_ORDER_CODE_EMPTY, bizSupplierProductMigrationQuantityVo.getSaleOrderCode())) {
                    skuPrimaryKey = getProductPrimaryKey(wmsInvoiceBase.getSaleId(), bizSupplierProductMigrationQuantityVo.getPdId(), 1);
                }
                BigDecimal ibdQuantity = skuBdQuantityMap.getOrDefault(skuPrimaryKey, BigDecimal.ZERO);
                skuBdQuantityMap.put(skuPrimaryKey, ibdQuantity.add(bizSupplierProductMigrationQuantityVo.getOperateCount()));
            }

            for (WmsInvoiceProductMigrationVo wmsInvoiceProduct : invoiceProductList) {
                // 判断是否存在库存数据
                String skuPrimaryKey = getProductPrimaryKey(wmsInvoiceBase.getSaleId(), wmsInvoiceProduct.getPdId(), 0);
                BigDecimal lockQuantity = quantityMap.getOrDefault(skuPrimaryKey, BigDecimal.ZERO);
                WmsInvoiceProductSku invertoryProductSkuInfo = null;
                if (lockQuantity.compareTo(BigDecimal.ZERO) > 0) {
                    // 需要增加sku信息
                    invertoryProductSkuInfo = handlerInvoiceInventoryProductSkuInfo(wmsInvoiceBase, wmsInvoiceProduct, quantityMap, sendQuantityMap, receiptQuantityMap, skuBdQuantityMap);
                    if (Objects.nonNull(invertoryProductSkuInfo)) {
                        invoiceProductSkuBatch.add(invertoryProductSkuInfo);
                    }
                }

                // 判断是否存在非库存数据
                skuPrimaryKey = getProductPrimaryKey(wmsInvoiceBase.getSaleId(), wmsInvoiceProduct.getPdId(), 1);
                BigDecimal receiptQuantity = quantityMap.getOrDefault(skuPrimaryKey, BigDecimal.ZERO);
                if (receiptQuantity.compareTo(BigDecimal.ZERO) > 0) {
                    // 需要增加sku信息
                    WmsInvoiceProductSku wmsInvoiceProductSku = handlerInvoiceNoninventoryProductSkuInfo(wmsInvoiceBase, wmsInvoiceProduct,
                            invertoryProductSkuInfo, quantityMap, sendQuantityMap, receiptQuantityMap, skuBdQuantityMap);
                    if (Objects.nonNull(wmsInvoiceProductSku)) {
                        invoiceProductSkuBatch.add(wmsInvoiceProductSku);
                    }
                }
            }
        }
        return invoiceProductSkuBatch;
    }

    /**
     * 处理内销订单
     *
     * @param saleIds               销售订单Id列表
     * @param noMergeWmsInvoiceList 未合并的出运计划单
     * @return 出运计划单sku信息
     */
    private List<WmsInvoiceProductSku> handlerDomesticSaleOrder(List<Long> saleIds, List<WmsInvoiceBase> noMergeWmsInvoiceList) {
        // 销售订单是出口订单，源单也是出口订单的数据
        List<WmsInvoiceBase> invoiceBaseDomesticList = noMergeWmsInvoiceList.stream().filter(invoice -> saleIds.contains(invoice.getSaleId()))
                .filter(invoice -> Objects.equals(invoice.getSourceOrderType(), BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue()))
                .toList();
        List<WmsInvoiceProductSku> invoiceProductSkuBatch = Lists.newArrayList();
        if (CollUtil.isEmpty(invoiceBaseDomesticList)) {
            return invoiceProductSkuBatch;
        }

        // 获取出运计划单的产品信息
        List<Long> invoiceIdList = invoiceBaseDomesticList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        List<WmsInvoiceProductMigrationVo> wmsInvoiceProducts = baseMapper.selectWmsInvoiceProductByInvoiceIdList(invoiceIdList);
        Map<Long, List<WmsInvoiceProductMigrationVo>> invoiceProductMap = wmsInvoiceProducts.stream().collect(Collectors.groupingBy(WmsInvoiceProductMigrationVo::getInvoiceId));

        // 构建出运计划单的总数量信息
        List<Long> saleIdList = invoiceBaseDomesticList.stream().map(WmsInvoiceBase::getSaleId).toList();
        Map<String, BigDecimal> quantityMap = handlerDomesticQuantityMap(saleIdList);

        // 构建已发货数量
        Map<String, BigDecimal> sendQuantityMap = new HashMap<>();
        // 获取冻结数量
        Map<String, BigDecimal> receiptQuantityMap = handlerReceiptQuantityMap(saleIdList);

        // 绑定数量进行数据组装
        List<Long> ibdRelationIdList = getInvoiceIdList(invoiceBaseDomesticList);
        List<BizSupplierProductMigrationQuantityVo> ibdQuantityList = baseMapper.selectIbdQuantityByOrderIdList(saleIdList, ibdRelationIdList);


        for (WmsInvoiceBase wmsInvoiceBase : invoiceBaseDomesticList) {
            List<WmsInvoiceProductMigrationVo> invoiceProductList = invoiceProductMap.get(wmsInvoiceBase.getInvoiceId());
            if (CollUtil.isEmpty(invoiceProductList)) {
                log.info("组织id：{}, 出运计划单编码：{}， 获取产品信息失败", wmsInvoiceBase.getOrgId(), wmsInvoiceBase.getBillCode());
                continue;
            }
            // 当前出运计划单的绑定数量
            Map<String, BigDecimal> skuBdQuantityMap = new HashMap<>();
            Long relationInvoiceId = NumberCompareUtil.isGreaterThanZero(wmsInvoiceBase.getParentId()) ? wmsInvoiceBase.getParentId() : wmsInvoiceBase.getInvoiceId();
            List<BizSupplierProductMigrationQuantityVo> list = ibdQuantityList.stream().filter(ibdQuantity -> Objects.equals(ibdQuantity.getRelationId(), relationInvoiceId)).toList();
            for (BizSupplierProductMigrationQuantityVo bizSupplierProductMigrationQuantityVo : list) {
                if (!bizSupplierProductMigrationQuantityVo.getOrderId().equals(wmsInvoiceBase.getSaleId())) {
                    continue;
                }
                // 库存
                String skuPrimaryKey = getProductPrimaryKey(wmsInvoiceBase.getSaleId(), bizSupplierProductMigrationQuantityVo.getPdId(), 0);
                if (!StringUtils.equals(CommonConstants.SALE_ORDER_CODE_EMPTY, bizSupplierProductMigrationQuantityVo.getSaleOrderCode())) {
                    skuPrimaryKey = getProductPrimaryKey(wmsInvoiceBase.getSaleId(), bizSupplierProductMigrationQuantityVo.getPdId(), 1);
                }
                BigDecimal ibdQuantity = skuBdQuantityMap.getOrDefault(skuPrimaryKey, BigDecimal.ZERO);
                skuBdQuantityMap.put(skuPrimaryKey, ibdQuantity.add(bizSupplierProductMigrationQuantityVo.getOperateCount()));
            }

            for (WmsInvoiceProductMigrationVo wmsInvoiceProduct : invoiceProductList) {
                // 判断是否存在库存数据
                String skuPrimaryKey = getProductPrimaryKey(wmsInvoiceBase.getSaleId(), wmsInvoiceProduct.getPdId(), 0);
                BigDecimal lockQuantity = quantityMap.getOrDefault(skuPrimaryKey, BigDecimal.ZERO);
                WmsInvoiceProductSku invertoryProductSkuInfo = null;
                if (lockQuantity.compareTo(BigDecimal.ZERO) > 0) {
                    // 需要增加sku信息
                    invertoryProductSkuInfo = handlerInvoiceInventoryProductSkuInfo(wmsInvoiceBase, wmsInvoiceProduct, quantityMap, sendQuantityMap, receiptQuantityMap, skuBdQuantityMap);
                    if (Objects.nonNull(invertoryProductSkuInfo)) {
                        invoiceProductSkuBatch.add(invertoryProductSkuInfo);
                    }
                }

                // 判断是否存在非库存数据
                skuPrimaryKey = getProductPrimaryKey(wmsInvoiceBase.getSaleId(), wmsInvoiceProduct.getPdId(), 1);
                BigDecimal receiptQuantity = quantityMap.getOrDefault(skuPrimaryKey, BigDecimal.ZERO);
                if (receiptQuantity.compareTo(BigDecimal.ZERO) > 0) {
                    // 需要增加sku信息
                    WmsInvoiceProductSku wmsInvoiceProductSku = handlerInvoiceNoninventoryProductSkuInfo(wmsInvoiceBase, wmsInvoiceProduct,
                            invertoryProductSkuInfo, quantityMap, sendQuantityMap, receiptQuantityMap, skuBdQuantityMap);
                    if (Objects.nonNull(wmsInvoiceProductSku)) {
                        invoiceProductSkuBatch.add(wmsInvoiceProductSku);
                    }
                }
            }
        }
        return invoiceProductSkuBatch;
    }

    /**
     * 处理赠品订单
     *
     * @param saleIds               销售订单Id列表
     * @param noMergeWmsInvoiceList 未合并的出运计划单
     * @return 出运计划单sku信息
     */
    private List<WmsInvoiceProductSku> handlerGiftOrder(List<Long> saleIds, List<WmsInvoiceBase> noMergeWmsInvoiceList) {
        // 销售订单是出口订单，源单也是出口订单的数据
        List<WmsInvoiceBase> invoiceBaseDomesticList = noMergeWmsInvoiceList.stream().filter(invoice -> saleIds.contains(invoice.getSaleId()))
                .filter(invoice -> Objects.equals(invoice.getSourceOrderType(), BizSourceBillTypeEnum.GIVEAWAY_ORDER.getValue()))
                .toList();
        List<WmsInvoiceProductSku> invoiceProductSkuBatch = Lists.newArrayList();
        if (CollUtil.isEmpty(invoiceBaseDomesticList)) {
            return invoiceProductSkuBatch;
        }

        // 获取出运计划单的产品信息
        List<Long> invoiceIdList = invoiceBaseDomesticList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        List<WmsInvoiceProductMigrationVo> wmsInvoiceProducts = baseMapper.selectWmsInvoiceProductByInvoiceIdList(invoiceIdList);
        Map<Long, List<WmsInvoiceProductMigrationVo>> invoiceProductMap = wmsInvoiceProducts.stream().collect(Collectors.groupingBy(WmsInvoiceProductMigrationVo::getInvoiceId));

        List<Long> saleIdList = invoiceBaseDomesticList.stream().map(WmsInvoiceBase::getSaleId).toList();
        // 构建出运计划单的总数量信息
        Map<String, BigDecimal> quantityMap = handlerGiftQuantityMap(saleIdList);

        // 构建已发货数量
        Map<String, BigDecimal> sendQuantityMap = new HashMap<>();
        // 获取冻结数量
        Map<String, BigDecimal> receiptQuantityMap = handlerReceiptQuantityMap(saleIdList);

        // 绑定数量进行数据组装
        List<Long> ibdRelationIdList = getInvoiceIdList(invoiceBaseDomesticList);
        List<BizSupplierProductMigrationQuantityVo> ibdQuantityList = baseMapper.selectIbdQuantityByOrderIdList(saleIdList, ibdRelationIdList);


        for (WmsInvoiceBase wmsInvoiceBase : invoiceBaseDomesticList) {
            List<WmsInvoiceProductMigrationVo> invoiceProductList = invoiceProductMap.get(wmsInvoiceBase.getInvoiceId());
            if (CollUtil.isEmpty(invoiceProductList)) {
                log.info("组织id：{}, 出运计划单编码：{}， 获取产品信息失败", wmsInvoiceBase.getOrgId(), wmsInvoiceBase.getBillCode());
                continue;
            }
            // 当前出运计划单的绑定数量
            Map<String, BigDecimal> skuBdQuantityMap = new HashMap<>();
            Long relationInvoiceId = NumberCompareUtil.isGreaterThanZero(wmsInvoiceBase.getParentId()) ? wmsInvoiceBase.getParentId() : wmsInvoiceBase.getInvoiceId();
            List<BizSupplierProductMigrationQuantityVo> list = ibdQuantityList.stream().filter(ibdQuantity -> Objects.equals(ibdQuantity.getRelationId(), relationInvoiceId)).toList();
            for (BizSupplierProductMigrationQuantityVo bizSupplierProductMigrationQuantityVo : list) {
                if (!bizSupplierProductMigrationQuantityVo.getOrderId().equals(wmsInvoiceBase.getSaleId())) {
                    continue;
                }
                // 库存
                String skuPrimaryKey = getProductPrimaryKey(wmsInvoiceBase.getSaleId(), bizSupplierProductMigrationQuantityVo.getPdId(), 0);
                if (!StringUtils.equals(CommonConstants.SALE_ORDER_CODE_EMPTY, bizSupplierProductMigrationQuantityVo.getSaleOrderCode())) {
                    skuPrimaryKey = getProductPrimaryKey(wmsInvoiceBase.getSaleId(), bizSupplierProductMigrationQuantityVo.getPdId(), 1);
                }
                BigDecimal ibdQuantity = skuBdQuantityMap.getOrDefault(skuPrimaryKey, BigDecimal.ZERO);
                skuBdQuantityMap.put(skuPrimaryKey, ibdQuantity.add(bizSupplierProductMigrationQuantityVo.getOperateCount()));
            }

            for (WmsInvoiceProductMigrationVo wmsInvoiceProduct : invoiceProductList) {
                // 判断是否存在库存数据
                String spuPrimaryKey = getProductPrimaryKey(wmsInvoiceBase.getSaleId(), wmsInvoiceProduct.getPdId(), 0);
                BigDecimal lockQuantity = quantityMap.getOrDefault(spuPrimaryKey, BigDecimal.ZERO);
                WmsInvoiceProductSku invertoryProductSkuInfo = null;
                if (lockQuantity.compareTo(BigDecimal.ZERO) > 0) {
                    // 需要增加sku信息
                    invertoryProductSkuInfo = handlerInvoiceInventoryProductSkuInfo(wmsInvoiceBase, wmsInvoiceProduct, quantityMap, sendQuantityMap, receiptQuantityMap, skuBdQuantityMap);
                    if (Objects.nonNull(invertoryProductSkuInfo)) {
                        invoiceProductSkuBatch.add(invertoryProductSkuInfo);
                    }
                }

                // 判断是否存在非库存数据
                spuPrimaryKey = getProductPrimaryKey(wmsInvoiceBase.getSaleId(), wmsInvoiceProduct.getPdId(), 1);
                BigDecimal receiptQuantity = quantityMap.getOrDefault(spuPrimaryKey, BigDecimal.ZERO);
                if (receiptQuantity.compareTo(BigDecimal.ZERO) > 0) {
                    // 需要增加sku信息
                    WmsInvoiceProductSku wmsInvoiceProductSku = handlerInvoiceNoninventoryProductSkuInfo(wmsInvoiceBase, wmsInvoiceProduct,
                            invertoryProductSkuInfo, quantityMap, sendQuantityMap, receiptQuantityMap, skuBdQuantityMap);
                    if (Objects.nonNull(wmsInvoiceProductSku)) {
                        invoiceProductSkuBatch.add(wmsInvoiceProductSku);
                    }
                }
            }
        }
        return invoiceProductSkuBatch;
    }

    /**
     * 处理售后订单
     *
     * @param saleIds               销售订单Id列表
     * @param noMergeWmsInvoiceList 未合并的出运计划单
     * @return 出运计划单sku信息
     */
    private List<WmsInvoiceProductSku> handlerAfterSaleOrder(List<Long> saleIds, List<WmsInvoiceBase> noMergeWmsInvoiceList) {
        // 销售订单是出口订单，源单也是出口订单的数据
        List<WmsInvoiceBase> invoiceAfterSaleList = noMergeWmsInvoiceList.stream().filter(invoice -> saleIds.contains(invoice.getSaleId()))
                .filter(invoice -> Objects.equals(invoice.getSourceOrderType(), BizSourceBillTypeEnum.AFTER_SALES_ORDER.getValue()))
                .toList();
        List<WmsInvoiceProductSku> invoiceProductSkuBatch = Lists.newArrayList();
        if (CollUtil.isEmpty(invoiceAfterSaleList)) {
            return invoiceProductSkuBatch;
        }

        // 获取出运计划单的产品信息
        List<Long> invoiceIdList = invoiceAfterSaleList.stream().map(WmsInvoiceBase::getInvoiceId).toList();
        List<WmsInvoiceProductMigrationVo> wmsInvoiceProducts = baseMapper.selectWmsInvoiceProductByInvoiceIdList(invoiceIdList);
        Map<Long, List<WmsInvoiceProductMigrationVo>> invoiceProductMap = wmsInvoiceProducts.stream().collect(Collectors.groupingBy(WmsInvoiceProductMigrationVo::getInvoiceId));

        // 构建出运计划单的总数量信息
        List<Long> sourceIdList = invoiceAfterSaleList.stream().map(WmsInvoiceBase::getSourceOrderId).toList();
        Map<String, BigDecimal> quantityMap = handlerAfterSaleQuantityMap(sourceIdList);

        // 构建已发货数量
        Map<String, BigDecimal> sendQuantityMap = new HashMap<>();

        for (WmsInvoiceBase wmsInvoiceBase : invoiceAfterSaleList) {
            List<WmsInvoiceProductMigrationVo> invoiceProductList = invoiceProductMap.get(wmsInvoiceBase.getInvoiceId());
            if (CollUtil.isEmpty(invoiceProductList)) {
                log.info("组织id：{}, 出运计划单编码：{}， 获取产品信息失败", wmsInvoiceBase.getOrgId(), wmsInvoiceBase.getBillCode());
                continue;
            }

            for (WmsInvoiceProductMigrationVo wmsInvoiceProduct : invoiceProductList) {
                // 判断是否存在库存数据
                String skuPrimaryKey = getProductPrimaryKey(wmsInvoiceBase.getSourceOrderId(), wmsInvoiceProduct.getPdId(), 0);
                BigDecimal lockQuantity = quantityMap.getOrDefault(skuPrimaryKey, BigDecimal.ZERO);
                if (lockQuantity.compareTo(BigDecimal.ZERO) > 0) {
                    // 需要增加sku信息
                    WmsInvoiceProductSku inventoryProductSkuInfo = handlerAfterSaleInvoiceInventoryProductSkuInfo(wmsInvoiceBase, wmsInvoiceProduct, quantityMap, sendQuantityMap);
                    if (Objects.nonNull(inventoryProductSkuInfo)) {
                        invoiceProductSkuBatch.add(inventoryProductSkuInfo);
                    }
                }
            }
        }
        return invoiceProductSkuBatch;
    }

    /**
     * 处理售后单
     *
     * @param afterSaleIdList 销售订单id集合
     * @return 售后单的总数量信息
     */
    private Map<String, BigDecimal> handlerAfterSaleQuantityMap(List<Long> afterSaleIdList) {
        Map<String, BigDecimal> result = new HashMap<>();
        if (CollUtil.isEmpty(afterSaleIdList)) {
            return result;
        }

        List<BizSupplierProductInvoiceVo> afterSaleQuantityList = baseMapper.selectAfterSaleProductBySaleIds(afterSaleIdList);
        for (BizSupplierProductInvoiceVo bizSupplierProductInvoiceVo : afterSaleQuantityList) {
            if (bigDecimalNotDefault(bizSupplierProductInvoiceVo.getLockQuantity())) {
                result.put(getProductPrimaryKey(bizSupplierProductInvoiceVo.getOrderId(), bizSupplierProductInvoiceVo.getPdId(), 0), bizSupplierProductInvoiceVo.getLockQuantity());
            }
        }
        return result;
    }

    /**
     * 处理合并单
     *
     * @param mergeIdList           合并单id
     * @param mergeWmsInvoiceList   合并的出运计划单
     * @param wmsInvoiceProductSkus 需要新增的出运计划单信息
     */
    private void handlerMergeWmsInvoice(List<Long> mergeIdList, List<WmsInvoiceBase> mergeWmsInvoiceList, List<WmsInvoiceProductSku> wmsInvoiceProductSkus) {
        if (CollUtil.isEmpty(mergeWmsInvoiceList) || CollUtil.isEmpty(wmsInvoiceProductSkus)) {
            return;
        }

        // 获取合并单的产品信息
        List<WmsInvoiceProductMigrationVo> mergeWmsInvoiceProductList = baseMapper.selectWmsInvoiceProductByInvoiceIdList(mergeIdList);
        Map<String, Long> mergeWmsInoviceProductMap = mergeWmsInvoiceProductList.stream().collect(
                Collectors.toMap(WmsInvoiceProductMigrationVo::sourceInvoiceIdPdId, WmsInvoiceProductMigrationVo::getInvoiceProductId));

        // 获取合并单的子单信息
        List<WmsInvoiceProductMigrationVo> childWmsInvoiceProductList = baseMapper.selectWmsInvoiceProductByInvoiceParentIdList(mergeIdList);
        Map<String, Long> childWmsInoviceProductMap = childWmsInvoiceProductList.stream().collect(
                Collectors.toMap(WmsInvoiceProductMigrationVo::sourceInvoiceIdPdId, WmsInvoiceProductMigrationVo::getInvoiceProductId));

        // 获取转换的数据
        Map<Long, Long> invoiceProductIdMap = new HashMap<>();
        for (Map.Entry<String, Long> entry : mergeWmsInoviceProductMap.entrySet()) {
            invoiceProductIdMap.put(entry.getValue(), childWmsInoviceProductMap.get(entry.getKey()));
        }

        // 获取转换后的数据
        Map<Long, List<WmsInvoiceProductSku>> wmsInvoiceProductSkuMap = wmsInvoiceProductSkus.stream().collect(Collectors.groupingBy(WmsInvoiceProductSku::getInvoiceProductId));
        List<WmsInvoiceProductSku> insertProductSkus = Lists.newArrayList();
        for (Map.Entry<Long, Long> entry : invoiceProductIdMap.entrySet()) {
            List<WmsInvoiceProductSku> invoiceProductSkus = wmsInvoiceProductSkuMap.get(entry.getValue());
            if (CollUtil.isEmpty(invoiceProductSkus)) {
                continue;
            }
            for (WmsInvoiceProductSku wmsInvoiceProductSku : invoiceProductSkus) {
                WmsInvoiceProductSku newWmsInvoiceProductSku = new WmsInvoiceProductSku();
                cn.hutool.core.bean.BeanUtil.copyProperties(wmsInvoiceProductSku, newWmsInvoiceProductSku);
                newWmsInvoiceProductSku.setInvoiceProductId(entry.getKey());
                newWmsInvoiceProductSku.setInvoiceProductSkuId(IdWorker.getId());
                insertProductSkus.add(newWmsInvoiceProductSku);
            }
        }
        wmsInvoiceProductSkus.addAll(insertProductSkus);
    }

    /**
     * 处理作废单
     *
     * @param cancelWmsInvoice
     */
    private void handlerCancelWmsInvoice(List<WmsInvoiceBase> cancelWmsInvoice) {

    }


    /**
     * 组装出运计划单唯一信息
     *
     * @param sourceId 出运计划单信息
     * @param pdId     出运计划单产品spu信息
     * @param stockUp  备货方式 0 ：库存 1 ：非库存
     * @return
     */
    private String getProductPrimaryKey(Long sourceId, Long pdId, Integer stockUp) {
        return sourceId + "_" + pdId + "_" + stockUp;
    }

    /**
     * 获取出运计划单绑定的数量信息
     *
     * @param invoiceBaseList 出运计划单信息
     * @return 出运计划单绑定的数量信息
     */
    private List<Long> getInvoiceIdList(List<WmsInvoiceBase> invoiceBaseList) {
        List<Long> result = Lists.newArrayList();
        for (WmsInvoiceBase wmsInvoiceBase : invoiceBaseList) {
            if (longNotDefault(wmsInvoiceBase.getParentId())) {
                result.add(wmsInvoiceBase.getParentId());
                continue;
            }
            result.add(wmsInvoiceBase.getInvoiceId());
        }
        return result;
    }

    /**
     * 处理内销订单出运计划单数量信息
     *
     * @param saleIds 销售订单id
     * @return 出运计划单数量信息
     */
    private Map<String, BigDecimal> handlerExportQuantityMap(List<Long> saleIds) {
        Map<String, BigDecimal> result = new HashMap<>();
        // 供货计划单获取数量
        List<BizSupplierProductInvoiceVo> invoiceBaseExportQuantityList = baseMapper.selectSupplyPlanProductBySaleIds(saleIds);
        List<Long> supplySaleIdList = invoiceBaseExportQuantityList.stream().map(BizSupplierProductInvoiceVo::getOrderId).distinct().toList();

        // 未在供货计划单获取的到的数量从销售订单获取数量
        List<Long> noSupplySaleIdList = saleIds.stream().filter(saleId -> !supplySaleIdList.contains(saleId)).toList();
        List<BizSupplierProductInvoiceVo> noSupplySaleIdQuantityList = Lists.newArrayList();
        if (CollUtil.isNotEmpty(noSupplySaleIdList)) {
            noSupplySaleIdQuantityList = baseMapper.selectExportProductBySaleIds(noSupplySaleIdList);
        }

        if (noSupplySaleIdQuantityList.stream().anyMatch(sale -> !noSupplySaleIdList.contains(sale.getOrderId()))) {
            throw new ServiceException(FmsErrorCode.E70858);
        }
        // 产品数量进行数据组装
        invoiceBaseExportQuantityList.addAll(noSupplySaleIdQuantityList);

        for (BizSupplierProductInvoiceVo bizSupplierProductInvoiceVo : invoiceBaseExportQuantityList) {
            if (bigDecimalNotDefault(bizSupplierProductInvoiceVo.getLockQuantity())) {
                result.put(getProductPrimaryKey(bizSupplierProductInvoiceVo.getOrderId(), bizSupplierProductInvoiceVo.getPdId(), 0), bizSupplierProductInvoiceVo.getLockQuantity());
            }
            if (bigDecimalNotDefault(bizSupplierProductInvoiceVo.getReplenishmentQuantity())) {
                result.put(getProductPrimaryKey(bizSupplierProductInvoiceVo.getOrderId(), bizSupplierProductInvoiceVo.getPdId(), 1), bizSupplierProductInvoiceVo.getReplenishmentQuantity());
            }
        }
        return result;
    }

    /**
     * 处理出口订单出运计划单数量信息
     *
     * @param saleIds 销售订单id
     * @return 出运计划单数量信息
     */
    private Map<String, BigDecimal> handlerDomesticQuantityMap(List<Long> saleIds) {
        Map<String, BigDecimal> result = new HashMap<>();
        // 供货计划单获取数量
        List<BizSupplierProductInvoiceVo> invoiceBaseExportQuantityList = baseMapper.selectSupplyPlanProductBySaleIds(saleIds);
        List<Long> supplySaleIdList = invoiceBaseExportQuantityList.stream().map(BizSupplierProductInvoiceVo::getOrderId).distinct().toList();

        // 未在供货计划单获取的到的数量从销售订单获取数量
        List<Long> noSupplySaleIdList = saleIds.stream().filter(saleId -> !supplySaleIdList.contains(saleId)).toList();
        List<BizSupplierProductInvoiceVo> noSupplySaleIdQuantityList = Lists.newArrayList();
        if (CollUtil.isNotEmpty(noSupplySaleIdList)) {
            noSupplySaleIdQuantityList = baseMapper.selectDomesticProductBySaleIds(noSupplySaleIdList);
        }

        if (noSupplySaleIdQuantityList.stream().anyMatch(sale -> !noSupplySaleIdList.contains(sale.getOrderId()))) {
            throw new ServiceException(FmsErrorCode.E70858);
        }
        // 产品数量进行数据组装
        invoiceBaseExportQuantityList.addAll(noSupplySaleIdQuantityList);

        for (BizSupplierProductInvoiceVo bizSupplierProductInvoiceVo : invoiceBaseExportQuantityList) {
            if (bigDecimalNotDefault(bizSupplierProductInvoiceVo.getLockQuantity())) {
                result.put(getProductPrimaryKey(bizSupplierProductInvoiceVo.getOrderId(), bizSupplierProductInvoiceVo.getPdId(), 0), bizSupplierProductInvoiceVo.getLockQuantity());
            }
            if (bigDecimalNotDefault(bizSupplierProductInvoiceVo.getReplenishmentQuantity())) {
                result.put(getProductPrimaryKey(bizSupplierProductInvoiceVo.getOrderId(), bizSupplierProductInvoiceVo.getPdId(), 1), bizSupplierProductInvoiceVo.getReplenishmentQuantity());
            }
        }
        return result;
    }

    /**
     * 处理赠品订单出运计划单数量信息
     *
     * @param saleIds 销售订单id
     * @return 出运计划单数量信息
     */
    private Map<String, BigDecimal> handlerGiftQuantityMap(List<Long> saleIds) {
        Map<String, BigDecimal> result = new HashMap<>();
        // 供货计划单获取数量
        List<BizSupplierProductInvoiceVo> invoiceBaseExportQuantityList = baseMapper.selectSupplyPlanProductBySaleIds(saleIds);
        List<Long> supplySaleIdList = invoiceBaseExportQuantityList.stream().map(BizSupplierProductInvoiceVo::getOrderId).distinct().toList();

        // 未在供货计划单获取的到的数量从销售订单获取数量
        List<Long> noSupplySaleIdList = saleIds.stream().filter(saleId -> !supplySaleIdList.contains(saleId)).toList();
        List<BizSupplierProductInvoiceVo> noSupplySaleIdQuantityList = Lists.newArrayList();
        if (CollUtil.isNotEmpty(noSupplySaleIdList)) {
            noSupplySaleIdQuantityList = baseMapper.selectGiftProductBySaleIds(noSupplySaleIdList);
        }

        if (noSupplySaleIdQuantityList.stream().anyMatch(sale -> !noSupplySaleIdList.contains(sale.getOrderId()))) {
            throw new ServiceException(FmsErrorCode.E70858);
        }
        // 产品数量进行数据组装
        invoiceBaseExportQuantityList.addAll(noSupplySaleIdQuantityList);

        for (BizSupplierProductInvoiceVo bizSupplierProductInvoiceVo : invoiceBaseExportQuantityList) {
            if (bigDecimalNotDefault(bizSupplierProductInvoiceVo.getLockQuantity())) {
                result.put(getProductPrimaryKey(bizSupplierProductInvoiceVo.getOrderId(), bizSupplierProductInvoiceVo.getPdId(), 0), bizSupplierProductInvoiceVo.getLockQuantity());
            }
            if (bigDecimalNotDefault(bizSupplierProductInvoiceVo.getReplenishmentQuantity())) {
                result.put(getProductPrimaryKey(bizSupplierProductInvoiceVo.getOrderId(), bizSupplierProductInvoiceVo.getPdId(), 1), bizSupplierProductInvoiceVo.getReplenishmentQuantity());
            }
        }
        return result;
    }

    /**
     * 判断数字是否非默认值
     *
     * @param number 数字
     * @return true/false
     */
    private boolean bigDecimalNotDefault(BigDecimal number) {
        return number != null && number.compareTo(BigDecimal.ZERO) > 0;
    }

    /**
     * 判断数字是否非默认值
     *
     * @param number 数字
     * @return true/false
     */
    private boolean longNotDefault(Long number) {
        return number != null && number.compareTo(NumberConstants.LONG_ZERO) > 0;
    }

    /**
     * @param wmsInvoiceBase     出运计划单
     * @param wmsInvoiceProduct  出运计划单产品信息
     * @param quantityMap        订单数量
     * @param sendQuantityMap    发货数量
     * @param receiptQuantityMap 入库数量
     * @param bdQuantityMap      绑定数量
     * @return
     */
    private WmsInvoiceProductSku handlerInvoiceInventoryProductSkuInfo(WmsInvoiceBase wmsInvoiceBase, WmsInvoiceProductMigrationVo wmsInvoiceProduct,
                                                                       Map<String, BigDecimal> quantityMap, Map<String, BigDecimal> sendQuantityMap,
                                                                       Map<String, BigDecimal> receiptQuantityMap, Map<String, BigDecimal> bdQuantityMap) {
        WmsInvoiceProductSku invoiceProductSku = new WmsInvoiceProductSku();
        invoiceProductSku.setInvoiceProductSkuId(IdWorker.getId());
        invoiceProductSku.setInvoiceProductId(wmsInvoiceProduct.getInvoiceProductId());
        invoiceProductSku.setStockUp(0);
        String primaryKey = getProductPrimaryKey(wmsInvoiceProduct.getSaleId(), wmsInvoiceProduct.getPdId(), 0);
        BigDecimal orderNumber = quantityMap.get(primaryKey);
//        invoiceProductSku.setSkuOrderNum(orderNumber);
        BigDecimal sendOrderNumber = sendQuantityMap.getOrDefault(primaryKey, BigDecimal.ZERO);
        // 无发货数量
        if (sendOrderNumber.compareTo(orderNumber) >= 0 && receiptQuantityMap.getOrDefault(primaryKey, BigDecimal.ZERO).compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        if (!Objects.equals(wmsInvoiceBase.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            invoiceProductSku.setSkuFreezeCount(orderNumber.subtract(sendOrderNumber));
        }
        invoiceProductSku.setSkuSnapshotId(wmsInvoiceProduct.getSkuSnapshotId());
        invoiceProductSku.setSkuSentCount(sendOrderNumber);
        BigDecimal skuShouldBeCount = orderNumber.subtract(sendOrderNumber).compareTo(BigDecimal.ZERO) > 0 ? orderNumber.subtract(sendOrderNumber) : BigDecimal.ZERO;
        invoiceProductSku.setSkuShouldBeCount(skuShouldBeCount);
        invoiceProductSku.setSkuPlannedShipmentCount(bdQuantityMap.get(primaryKey));
        invoiceProductSku.setDirectDeliveryNum(new BigDecimal("0"));
        invoiceProductSku.setNonDirectDeliveryNum(new BigDecimal("0"));
        if (Objects.nonNull(invoiceProductSku.getSkuPlannedShipmentCount())) {
            BigDecimal amount = AmountUtil.multiplySevenPlaces(invoiceProductSku.getSkuPlannedShipmentCount().multiply(wmsInvoiceProduct.getPrice()));
            invoiceProductSku.setAmount(amount);
            invoiceProductSku.setBcAmount(CurrencyRateConvertUtil.convert(wmsInvoiceBase.getCurrencyName(), invoiceProductSku.getAmount()));
        }
        invoiceProductSku.setOrgId(wmsInvoiceBase.getOrgId());
        invoiceProductSku.setTenantId(wmsInvoiceBase.getTenantId());

        // 获取绑定库存数量
        sendQuantityMap.put(primaryKey, bdQuantityMap.getOrDefault(primaryKey, BigDecimal.ZERO).add(sendOrderNumber));
        receiptQuantityMap.put(primaryKey, bdQuantityMap.getOrDefault(primaryKey, BigDecimal.ZERO).add(sendOrderNumber));
        return invoiceProductSku;
    }

    /**
     * @param wmsInvoiceBase    出运计划单
     * @param wmsInvoiceProduct 出运计划单产品信息
     * @param quantityMap       订单数量
     * @param sendQuantityMap   发货数量
     * @return
     */
    private WmsInvoiceProductSku handlerAfterSaleInvoiceInventoryProductSkuInfo(WmsInvoiceBase wmsInvoiceBase, WmsInvoiceProductMigrationVo wmsInvoiceProduct,
                                                                                Map<String, BigDecimal> quantityMap, Map<String, BigDecimal> sendQuantityMap) {
        WmsInvoiceProductSku invoiceProductSku = new WmsInvoiceProductSku();
        invoiceProductSku.setInvoiceProductSkuId(IdWorker.getId());
        invoiceProductSku.setInvoiceProductId(wmsInvoiceProduct.getInvoiceProductId());
        invoiceProductSku.setStockUp(0);
        String primaryKey = getProductPrimaryKey(wmsInvoiceBase.getSourceOrderId(), wmsInvoiceProduct.getPdId(), 0);
        BigDecimal orderNumber = quantityMap.get(primaryKey);
//        invoiceProductSku.setSkuOrderNum(orderNumber);
        BigDecimal sendOrderNumber = sendQuantityMap.getOrDefault(primaryKey, BigDecimal.ZERO);
        // 无发货数量
        if (sendOrderNumber.compareTo(orderNumber) >= 0) {
            return null;
        }
        if (!Objects.equals(wmsInvoiceBase.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            invoiceProductSku.setSkuFreezeCount(orderNumber.subtract(sendOrderNumber));
        }
        invoiceProductSku.setSkuSnapshotId(wmsInvoiceProduct.getSkuSnapshotId());
        invoiceProductSku.setSkuSentCount(sendOrderNumber);
        BigDecimal skuShouldBeCount = orderNumber.subtract(sendOrderNumber).compareTo(BigDecimal.ZERO) > 0 ? orderNumber.subtract(sendOrderNumber) : BigDecimal.ZERO;
        invoiceProductSku.setSkuShouldBeCount(skuShouldBeCount);
        invoiceProductSku.setSkuPlannedShipmentCount(wmsInvoiceProduct.getPlannedShipmentCount());
        invoiceProductSku.setDirectDeliveryNum(new BigDecimal("0"));
        invoiceProductSku.setNonDirectDeliveryNum(new BigDecimal("0"));
        if (Objects.nonNull(invoiceProductSku.getSkuPlannedShipmentCount())) {
            BigDecimal amount = AmountUtil.multiplySevenPlaces(invoiceProductSku.getSkuPlannedShipmentCount().multiply(wmsInvoiceProduct.getPrice()));
            invoiceProductSku.setAmount(amount);
            invoiceProductSku.setBcAmount(CurrencyRateConvertUtil.convert(wmsInvoiceBase.getCurrencyName(), invoiceProductSku.getAmount()));
        }
        invoiceProductSku.setOrgId(wmsInvoiceBase.getOrgId());
        invoiceProductSku.setTenantId(wmsInvoiceBase.getTenantId());

        // 获取绑定库存数量
        BigDecimal plannedShipmentCount = Optional.ofNullable(wmsInvoiceProduct.getPlannedShipmentCount()).orElse(BigDecimal.ZERO);
        sendQuantityMap.put(primaryKey, plannedShipmentCount.add(sendOrderNumber));
        return invoiceProductSku;
    }

    private WmsInvoiceProductSku handlerInvoiceNoninventoryProductSkuInfo(WmsInvoiceBase wmsInvoiceBase, WmsInvoiceProductMigrationVo wmsInvoiceProduct, WmsInvoiceProductSku inventoryProductSkuInfo,
                                                                          Map<String, BigDecimal> quantityMap, Map<String, BigDecimal> sendQuantityMap, Map<String, BigDecimal> receiptQuantityMap,
                                                                          Map<String, BigDecimal> bdQuantityMap) {

        WmsInvoiceProductSku invoiceProductSku = new WmsInvoiceProductSku();
        invoiceProductSku.setInvoiceProductSkuId(IdWorker.getId());
        invoiceProductSku.setInvoiceProductId(wmsInvoiceProduct.getInvoiceProductId());
        invoiceProductSku.setStockUp(handlerHistoryStockUp(wmsInvoiceProduct.getStockUp()));
        String primaryKey = getProductPrimaryKey(wmsInvoiceProduct.getSaleId(), wmsInvoiceProduct.getPdId(), 1);
        BigDecimal orderNumber = quantityMap.get(primaryKey);
//        invoiceProductSku.setSkuOrderNum(orderNumber);
        BigDecimal sendOrderNumber = sendQuantityMap.getOrDefault(primaryKey, BigDecimal.ZERO);
        // 无发货数量
        if (sendOrderNumber.compareTo(orderNumber) >= 0 && receiptQuantityMap.getOrDefault(primaryKey, BigDecimal.ZERO).compareTo(orderNumber) == 0) {
            return null;
        }
        if (!Objects.equals(wmsInvoiceBase.getBillStatus(), BizOrderStatusEnum.UN_COMPLETED.getValue())) {
            invoiceProductSku.setSkuFreezeCount(wmsInvoiceProduct.getFreezeCount());
            if (Objects.nonNull(inventoryProductSkuInfo)) {
                invoiceProductSku.setSkuFreezeCount(wmsInvoiceProduct.getFreezeCount().subtract(inventoryProductSkuInfo.getSkuFreezeCount()));
            }
        }
        invoiceProductSku.setSkuSnapshotId(wmsInvoiceProduct.getSkuSnapshotId());
        invoiceProductSku.setSkuSentCount(sendOrderNumber);
        BigDecimal skuShouldBeCount = orderNumber.subtract(sendOrderNumber).compareTo(BigDecimal.ZERO) > 0 ? orderNumber.subtract(sendOrderNumber) : BigDecimal.ZERO;
        invoiceProductSku.setSkuShouldBeCount(skuShouldBeCount);
        invoiceProductSku.setSkuPlannedShipmentCount(bdQuantityMap.get(primaryKey));
        invoiceProductSku.setDirectDeliveryNum(wmsInvoiceProduct.getDirectDeliveryNum());
        if (Objects.nonNull(invoiceProductSku.getSkuPlannedShipmentCount()) && Objects.nonNull(invoiceProductSku.getDirectDeliveryNum())) {
            invoiceProductSku.setNonDirectDeliveryNum(invoiceProductSku.getSkuPlannedShipmentCount().subtract(invoiceProductSku.getDirectDeliveryNum()));
            BigDecimal amount = AmountUtil.multiplySevenPlaces(invoiceProductSku.getSkuPlannedShipmentCount().multiply(wmsInvoiceProduct.getPrice()));
            invoiceProductSku.setAmount(amount);
            invoiceProductSku.setBcAmount(CurrencyRateConvertUtil.convert(wmsInvoiceBase.getCurrencyName(), invoiceProductSku.getAmount()));
        }
        invoiceProductSku.setOrgId(wmsInvoiceBase.getOrgId());
        invoiceProductSku.setTenantId(wmsInvoiceBase.getTenantId());
        // 获取绑定库存数量
        sendQuantityMap.put(primaryKey, bdQuantityMap.getOrDefault(primaryKey, BigDecimal.ZERO).add(sendOrderNumber));
        return invoiceProductSku;

    }

    /**
     * 处理历史库存(非单纯库存)类型
     *
     * @param stockUp 原库存类型
     * @return 新库存类型
     */
    private Integer handlerHistoryStockUp(Integer stockUp) {
        Integer historyStockUp = BizPdStockUpEnum.PURCHASE.getStockUp();
        if (BizPdStockUpEnum.productionStockUp().contains(stockUp)) {
            historyStockUp = BizPdStockUpEnum.PRODUCTION.getStockUp();
        } else if (BizPdStockUpEnum.outsourcingStockUp().contains(stockUp)) {
            historyStockUp = BizPdStockUpEnum.OUTSOURCING.getStockUp();
        }
        return historyStockUp;
    }

    /**
     * 获取入库数量
     *
     * @param saleIds 销售订单Id列表
     * @return 销售订单Id列表
     */
    private Map<String, BigDecimal> handlerReceiptQuantityMap(List<Long> saleIds) {
        HashMap<String, BigDecimal> result = Maps.newHashMap();
        if (CollUtil.isEmpty(saleIds)) {
            return result;
        }
        List<BizSupplierProductMigrationQuantityVo> receiptQuantityList = baseMapper.selectReceiptQuantityByOrderIdList(saleIds);
        // 分组按照订单Id
        Map<Long, List<BizSupplierProductMigrationQuantityVo>> supplyPlanProductQuantityMap = receiptQuantityList.stream()
                .collect(Collectors.groupingBy(BizSupplierProductMigrationQuantityVo::getOrderId));
        for (Map.Entry<Long, List<BizSupplierProductMigrationQuantityVo>> entry : supplyPlanProductQuantityMap.entrySet()) {
            // 当前单据的所有入库数量
            List<BizSupplierProductMigrationQuantityVo> quantityVoList = entry.getValue();

            // 获取第一个单据的信息，组装数据使用
            BizSupplierProductMigrationQuantityVo bizSupplyPlanProductQuantityVo = entry.getValue().get(0);

            // 库存数量
            BigDecimal stockQuantity = quantityVoList.stream().filter(quantityVo -> StringUtils.equals(CommonConstants.SALE_ORDER_CODE_EMPTY, quantityVo.getSaleOrderCode()))
                    .map(BizSupplierProductMigrationQuantityVo::getOperateCount).reduce(BigDecimal.ZERO, BigDecimal::add);
            result.put(getProductPrimaryKey(bizSupplyPlanProductQuantityVo.getOrderId(), bizSupplyPlanProductQuantityVo.getPdId(), 0), stockQuantity);

            BigDecimal receiptQuantity = quantityVoList.stream().filter(quantityVo -> !StringUtils.equals(CommonConstants.SALE_ORDER_CODE_EMPTY, quantityVo.getSaleOrderCode()))
                    .map(BizSupplierProductMigrationQuantityVo::getOperateCount).reduce(BigDecimal.ZERO, BigDecimal::add);
            result.put(getProductPrimaryKey(bizSupplyPlanProductQuantityVo.getOrderId(), bizSupplyPlanProductQuantityVo.getPdId(), 1), receiptQuantity);
        }
        return result;
    }
}
