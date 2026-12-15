package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizEcommerceOrderProductMapper;
import com.huake.erp.business.entity.BizEcommerceOrderBase;
import com.huake.erp.business.entity.BizEcommerceOrderProduct;
import com.huake.erp.business.entity.BizEcommerceOrderProductSku;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.enums.BizEcommerceOrderTypeEnum;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.service.pd.snapshot.BizProductSkuSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.vo.req.BizEcommerceOrderPageAdvancedReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderProductReqVo;
import com.huake.erp.business.vo.req.BizEcommerceOrderProductSkuReqVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountVo;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.enums.ProductTypeEnum;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoSkuService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.vo.resp.PdSkuPageVo;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 电商订单产品服务
 *
 * @author 杨海生
 * @since 2026-04-17
 */
@Service
public class BizEcommerceOrderProductService extends ServiceImpl<BizEcommerceOrderProductMapper, BizEcommerceOrderProduct> {

    @Resource
    private BizProductSpuSnapshotService bizProductSpuSnapshotService;
    @Resource
    private BizProductSkuSnapshotService bizProductSkuSnapshotService;
    @Resource
    private BizEcommerceOrderProductSkuService bizEcommerceOrderProductSkuService;
    @Resource
    private BizEcommerceOrderLogService bizEcommerceOrderLogService;
    @Resource
    private PdInfoSkuService pdInfoSkuService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    /**
     * 根据订单id查询产品明细
     *
     * @param orderId 订单id
     * @return 产品列表
     */
    public List<BizEcommerceOrderProduct> listByOrderId(Long orderId) {
        if (orderId == null) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<BizEcommerceOrderProduct>()
                .eq(BizEcommerceOrderProduct::getOrderId, orderId)
                .orderByAsc(BizEcommerceOrderProduct::getId));
    }

    /**
     * 查询提交流程与金额汇总所需产品字段
     *
     * @param orderId 订单id
     * @return 产品列表
     */
    public List<BizEcommerceOrderProduct> listFlowFieldsByOrderId(Long orderId) {
        if (Objects.isNull(orderId)) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<BizEcommerceOrderProduct>()
                .select(BizEcommerceOrderProduct::getId,
                        BizEcommerceOrderProduct::getSpuSnapshotId,
                        BizEcommerceOrderProduct::getCount,
                        BizEcommerceOrderProduct::getRemark,
                        BizEcommerceOrderProduct::getOrderAmount)
                .eq(BizEcommerceOrderProduct::getOrderId, orderId)
                .orderByAsc(BizEcommerceOrderProduct::getId));
    }

    /**
     * 根据订单id查询产品SPU快照id列表
     *
     * @param orderId 订单id
     * @return 产品SPU快照id列表
     */
    public List<Long> listSpuSnapshotIdsByOrderId(Long orderId) {
        if (Objects.isNull(orderId)) {
            return Collections.emptyList();
        }
        return list(new LambdaQueryWrapper<BizEcommerceOrderProduct>()
                .select(BizEcommerceOrderProduct::getSpuSnapshotId)
                .eq(BizEcommerceOrderProduct::getOrderId, orderId))
                .stream()
                .map(BizEcommerceOrderProduct::getSpuSnapshotId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
    }


    /**
     * 根据订单id删除产品明细
     *
     * @param orderId 订单id
     */
    public void removeByOrderId(Long orderId) {
        if (orderId == null) {
            return;
        }
        remove(new LambdaQueryWrapper<BizEcommerceOrderProduct>()
                .eq(BizEcommerceOrderProduct::getOrderId, orderId));
    }

    /**
     * 根据订单id查询带快照字段的产品明细
     *
     * @param orderId               订单id
     * @param queryLiveOffShelfFlag 是否查询实时下架状态
     * @return 产品列表
     */
    public List<BizEcommerceOrderProduct> listWithSnapshotByOrderId(Long orderId,
                                                                    boolean queryLiveOffShelfFlag) {
        if (Objects.isNull(orderId)) {
            return Collections.emptyList();
        }
        return baseMapper.listWithSnapshotByOrderId(orderId, queryLiveOffShelfFlag, ProductTypeEnum.OFF_SHELF.getType());
    }

    /**
     * 根据订单id分页查询带快照字段的产品明细
     *
     * @param orderId               订单id
     * @param page                  分页参数
     * @param queryLiveOffShelfFlag 是否查询实时下架状态
     * @return 产品分页
     */
    public Page<BizEcommerceOrderProduct> pageWithSnapshotByOrderId(Long orderId,
                                                                    Page<BizEcommerceOrderProduct> page,
                                                                    boolean queryLiveOffShelfFlag) {
        return baseMapper.pageWithSnapshotByOrderId(page, orderId, queryLiveOffShelfFlag, ProductTypeEnum.OFF_SHELF.getType());
    }

    /**
     * 批量新增产品明细
     *
     * @param productList 产品列表
     */
    public void saveBatchIfPresent(List<BizEcommerceOrderProduct> productList) {
        if (CollUtil.isEmpty(productList)) {
            return;
        }
        saveBatch(productList);
    }

    /**
     * 创建产品行并记录日志
     *
     * @param product           产品行
     * @param spuSnapshot       SPU快照
     * @param snapshotOrderType 快照单据类型
     * @return 产品行id
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Long> createProductForLog(BizEcommerceOrderProduct product,
                                                BizProductSpuSnapshot spuSnapshot,
                                                Integer snapshotOrderType) {
        bizProductSpuSnapshotService.generateSnapshotWithSpu(List.of(spuSnapshot), product.getOrderId(), snapshotOrderType);
        save(product);
        return BaseResult.ofSuccess(product.getId());
    }

    /**
     * 更新产品行并记录日志
     *
     * @param product           产品行
     * @param spuSnapshot       SPU快照
     * @param snapshotOrderType 快照单据类型
     * @return 更新结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Boolean> updateProductForLog(BizEcommerceOrderProduct product,
                                                   BizProductSpuSnapshot spuSnapshot,
                                                   Integer snapshotOrderType) {
        bizProductSpuSnapshotService.generateSnapshotWithSpu(List.of(spuSnapshot), product.getOrderId(), snapshotOrderType);
        boolean updated = update(new LambdaUpdateWrapper<BizEcommerceOrderProduct>()
                .set(BizEcommerceOrderProduct::getOrderId, product.getOrderId())
                .set(BizEcommerceOrderProduct::getProductType, product.getProductType())
                .set(BizEcommerceOrderProduct::getOffShelfFlagSnapshot, product.getOffShelfFlagSnapshot())
                .set(BizEcommerceOrderProduct::getCount, product.getCount())
                .set(BizEcommerceOrderProduct::getUnitPrice, product.getUnitPrice())
                .set(BizEcommerceOrderProduct::getOrderAmount, product.getOrderAmount())
                .set(BizEcommerceOrderProduct::getRemark, product.getRemark())
                .set(BizEcommerceOrderProduct::getSpuSnapshotId, product.getSpuSnapshotId())
                .eq(BizEcommerceOrderProduct::getId, product.getId()));
        return BaseResult.ofSuccess(updated);
    }

    /**
     * 按订单汇总产品数量
     *
     * @param orderIds 订单id集合
     * @return 订单产品数量
     */
    public List<BizSaleOrderProductCountVo> findProductNumsByOrderIds(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return Collections.emptyList();
        }
        return baseMapper.findProductNumsByOrderIds(orderIds);
    }

    /**
     * 按订单汇总命中产品数量及金额
     *
     * @param orderIds 订单id集合
     * @param advanced 产品筛选条件
     * @return 命中产品统计
     */
    public List<BizSaleOrderProductCountVo> findHitProductNum(List<Long> orderIds, BizEcommerceOrderPageAdvancedReqVo advanced) {
        if (CollUtil.isEmpty(orderIds) || Objects.isNull(advanced)) {
            return Collections.emptyList();
        }
        return baseMapper.findHitProductNum(orderIds, advanced);
    }


    /**
     * SKU与产品数量校验
     *
     * @param orderProducts 产品列表
     * @return 校验结果
     */
    public BaseResult<Object> checkProductSku(List<BizEcommerceOrderProductReqVo> orderProducts) {
        return checkProductSkuRules(orderProducts,
                BizEcommerceOrderProductReqVo::getPdId,
                BizEcommerceOrderProductReqVo::getCount,
                BizEcommerceOrderProductReqVo::getSkuList,
                BizEcommerceOrderProductSkuReqVo::getSkuPdId,
                BizEcommerceOrderProductSkuReqVo::getSkuQuantity);
    }


    /**
     * 已落库SKU与产品数量校验
     *
     * @param orderProducts 产品列表
     * @param skuList       SKU列表
     * @return 校验结果
     */
    public BaseResult<Object> checkDbProductSku(List<BizEcommerceOrderProduct> orderProducts,
                                                List<BizEcommerceOrderProductSku> skuList) {
        Map<Long, List<BizEcommerceOrderProductSku>> skuGroupMap = CollUtil.isEmpty(skuList)
                ? Collections.emptyMap()
                : skuList.stream()
                .filter(Objects::nonNull)
                .filter(sku -> JHLongUtil.isNotNullOrZero(sku.getSpuSnapshotId()))
                .collect(Collectors.groupingBy(BizEcommerceOrderProductSku::getSpuSnapshotId));
        return checkProductSkuRules(orderProducts,
                BizEcommerceOrderProduct::getPdId,
                BizEcommerceOrderProduct::getCount,
                product -> skuGroupMap.getOrDefault(product.getSpuSnapshotId(), Collections.emptyList()),
                BizEcommerceOrderProductSku::getSkuPdId,
                BizEcommerceOrderProductSku::getSkuQuantity);
    }


    /**
     * SKU数量规则校验
     *
     * @param orderProducts      产品列表
     * @param productIdGetter    产品标识获取器
     * @param productCountGetter 产品数量获取器
     * @param skuListGetter      SKU列表获取器
     * @param skuIdGetter        SKU标识获取器
     * @param skuQuantityGetter  SKU数量获取器
     * @param <P>                产品类型
     * @param <S>                SKU类型
     * @return 校验结果
     */
    private <P, S> BaseResult<Object> checkProductSkuRules(List<P> orderProducts,
                                                           Function<P, Long> productIdGetter,
                                                           Function<P, BigDecimal> productCountGetter,
                                                           Function<P, List<S>> skuListGetter,
                                                           Function<S, Long> skuIdGetter,
                                                           Function<S, BigDecimal> skuQuantityGetter) {
        if (CollUtil.isEmpty(orderProducts)) {
            return BaseResult.ofFail(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
        }
        Set<Long> productIdSet = new HashSet<>();
        Map<Long, BigDecimal> skuQuantityMap = new LinkedHashMap<>();
        for (P product : orderProducts) {
            Long productId = Objects.nonNull(product) ? productIdGetter.apply(product) : null;
            BigDecimal productCount = Objects.nonNull(product) ? defaultBigDecimal(productCountGetter.apply(product)) : BigDecimal.ZERO;
            if (Objects.isNull(product)
                    || !JHLongUtil.isNotNullOrZero(productId)
                    || productCount.compareTo(BigDecimal.ZERO) <= 0) {
                return BaseResult.ofFail(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
            }
            if (!productIdSet.add(productId)) {
                return BaseResult.ofFail(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
            }
            List<S> skuList = skuListGetter.apply(product);
            if (CollUtil.isEmpty(skuList)) {
                return BaseResult.ofFail(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
            }
            BigDecimal skuTotalQuantity = BigDecimal.ZERO;
            Set<Long> skuIdSet = new HashSet<>();
            for (S sku : skuList) {
                Long skuId = Objects.nonNull(sku) ? skuIdGetter.apply(sku) : null;
                BigDecimal skuQuantity = Objects.nonNull(sku) ? defaultBigDecimal(skuQuantityGetter.apply(sku)) : BigDecimal.ZERO;
                if (Objects.isNull(sku) || !JHLongUtil.isNotNullOrZero(skuId) || skuQuantity.compareTo(BigDecimal.ZERO) <= 0) {
                    return BaseResult.ofFail(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
                }
                if (!skuIdSet.add(skuId)) {
                    return BaseResult.ofFail(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
                }
                skuQuantityMap.merge(skuId, skuQuantity, BigDecimal::add);
                skuTotalQuantity = skuTotalQuantity.add(skuQuantity);
            }
            if (skuTotalQuantity.compareTo(productCount) != 0) {
                return BaseResult.ofFail(BusinessCenterErrorCode.E39582);
            }
        }

        // 保存、提交前按实时可用库存校验，避免前端库存快照过期。
        Map<Long, BigDecimal> availableStockMap = buildSkuAvailableStockMap(new ArrayList<>(skuQuantityMap.keySet()));
        for (Map.Entry<Long, BigDecimal> entry : skuQuantityMap.entrySet()) {
            BigDecimal availableStock = availableStockMap.getOrDefault(entry.getKey(), BigDecimal.ZERO);
            if (entry.getValue().compareTo(availableStock) > 0) {
                return BaseResult.ofFail(BusinessCenterErrorCode.E39583);
            }
        }
        return BaseResult.ofSuccess();
    }


    /**
     * 统一补齐产品金额
     *
     * @param orderProducts 产品列表
     */
    public void fillProductAmounts(List<BizEcommerceOrderProduct> orderProducts) {
        if (CollUtil.isEmpty(orderProducts)) {
            return;
        }
        for (BizEcommerceOrderProduct product : orderProducts) {
            if (Objects.isNull(product)) {
                continue;
            }
            BigDecimal unitPrice = defaultBigDecimal(product.getUnitPrice());
            BigDecimal count = defaultBigDecimal(product.getCount());
            product.setOrderAmount(settingAmountFormat(unitPrice.multiply(count)));
        }
    }


    /**
     * 是否需要查询实时产品信息
     *
     * @param orderBase 订单主表
     * @return 是否需要
     */
    public boolean needQueryLiveProductInfo(BizEcommerceOrderBase orderBase) {
        if (Objects.isNull(orderBase)) {
            return false;
        }
        if (JHLongUtil.isNotNullOrZero(orderBase.getOutboundBillId())) {
            return false;
        }
        return !Objects.equals(orderBase.getOrderStatus(), BizOrderStatusEnum.EXECUTE.getValue())
                && !Objects.equals(orderBase.getOrderStatus(), BizOrderStatusEnum.COMPLETED.getValue());
    }


    /**
     * 回填产品主图
     *
     * @param products 产品列表
     */
    public void fillProductMainImgPath(List<BizEcommerceOrderProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(products, BizEcommerceOrderProduct::getPdId, "pdMainPath");
    }


    /**
     * 查询产品下架信息
     *
     * @param pdIds 产品id集合
     * @return 下架信息映射
     */
    private Map<Long, Integer> buildProductOffShelfFlagMap(List<Long> pdIds) {
        if (CollUtil.isEmpty(pdIds)) {
            return Collections.emptyMap();
        }
        // 只查询下架判断所需字段，避免整行产品档案加载
        return pdInfoSpuService.list(new LambdaQueryWrapper<PdInfoSpu>()
                        .select(PdInfoSpu::getPdId, PdInfoSpu::getPdType)
                        .in(PdInfoSpu::getPdId, pdIds)).stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toMap(PdInfoSpu::getPdId,
                        item -> Objects.equals(item.getPdType(), ProductTypeEnum.OFF_SHELF.getType()) ? 1 : 0,
                        (v1, v2) -> v1));
    }


    /**
     * 回填SKU实时可用库存
     *
     * @param skuList SKU列表
     */
    public void fillSkuAvailableStock(List<BizEcommerceOrderProductSku> skuList) {
        if (CollUtil.isEmpty(skuList)) {
            return;
        }
        Map<Long, BigDecimal> availableStockMap = buildSkuAvailableStockMap(skuList.stream()
                .map(BizEcommerceOrderProductSku::getSkuPdId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList());
        for (BizEcommerceOrderProductSku sku : skuList) {
            Long skuPdId = sku.getSkuPdId();
            if (!JHLongUtil.isNotNullOrZero(skuPdId)) {
                continue;
            }
            sku.setAvailableStock(availableStockMap.getOrDefault(skuPdId, BigDecimal.ZERO));
        }
    }


    /**
     * 查询SKU实时库存
     *
     * @param skuPdIds SKU档案id集合
     * @return 库存映射
     */
    private Map<Long, BigDecimal> buildSkuAvailableStockMap(List<Long> skuPdIds) {
        if (CollUtil.isEmpty(skuPdIds)) {
            return Collections.emptyMap();
        }
        Map<Long, BigDecimal> availableStockMap = wmsInvRemoteQueryService.querySkuPdInventoryMap(skuPdIds);
        return Objects.nonNull(availableStockMap) ? availableStockMap : Collections.emptyMap();
    }


    /**
     * 按产品与SKU标识稳定更新订单明细，并补真实变更日志
     *
     * @param orderId   订单id
     * @param orderType 订单类型
     * @param products  新产品列表
     * @param isTemp    是否暂存
     */
    public void saveOrUpdateOrderProducts(Long orderId,
                                          Integer orderType,
                                          List<BizEcommerceOrderProduct> products,
                                          Boolean isTemp) {
        List<BizEcommerceOrderProduct> dbProducts = listWithSnapshotByOrderId(orderId, false);
        fillDbProductSkuList(dbProducts);
        Map<Long, List<BizEcommerceOrderProduct>> dbProductGroupMap = groupProductsByPdId(dbProducts);
        Map<Long, Integer> offShelfFlagMap = buildProductOffShelfFlagMap(CollUtil.isEmpty(products)
                ? Collections.emptyList()
                : products.stream()
                .map(BizEcommerceOrderProduct::getPdId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList());
        Integer snapshotOrderType = getOrderBillType(orderType).getValue();
        List<Long> removeSpuSnapshotIds = new ArrayList<>();
        List<Long> removeSkuSnapshotIds = new ArrayList<>();

        // 先按 pdId 匹配旧产品，命中的保留原行ID更新，未命中的按新增处理。
        if (CollUtil.isNotEmpty(products)) {
            for (BizEcommerceOrderProduct product : products) {
                Long pdId = Objects.nonNull(product) ? product.getPdId() : null;
                if (!JHLongUtil.isNotNullOrZero(pdId)) {
                    throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
                }
                product.setOrderId(orderId);
                product.setOffShelfFlagSnapshot(offShelfFlagMap.getOrDefault(pdId, product.getOffShelfFlagSnapshot()));
                BizEcommerceOrderProduct dbProduct = pollFirstGroupItem(dbProductGroupMap, pdId);
                if (Objects.isNull(dbProduct)) {
                    createOrderProductForLog(orderId, product, snapshotOrderType, isTemp);
                    continue;
                }
                updateOrderProductForLog(orderId, product, dbProduct, snapshotOrderType, removeSpuSnapshotIds, removeSkuSnapshotIds, isTemp);
            }
        }

        for (BizEcommerceOrderProduct dbProduct : flattenGroupMapValues(dbProductGroupMap)) {
            deleteOrderProductForLog(dbProduct, removeSpuSnapshotIds, removeSkuSnapshotIds);
        }

        deleteProductSnapshots(orderType,
                removeSpuSnapshotIds.stream().filter(JHLongUtil::isNotNullOrZero).distinct().toList(),
                removeSkuSnapshotIds.stream().filter(JHLongUtil::isNotNullOrZero).distinct().toList());
    }


    /**
     * 回填旧产品的SKU明细，供编辑时做请求级 diff
     *
     * @param dbProducts 旧产品列表
     */
    private void fillDbProductSkuList(List<BizEcommerceOrderProduct> dbProducts) {
        if (CollUtil.isEmpty(dbProducts)) {
            return;
        }
        List<Long> spuSnapshotIds = dbProducts.stream()
                .map(BizEcommerceOrderProduct::getSpuSnapshotId)
                .filter(JHLongUtil::isNotNullOrZero)
                .toList();
        Map<Long, List<BizEcommerceOrderProductSku>> dbSkuMap = bizEcommerceOrderProductSkuService.listBySpuSnapshotIds(spuSnapshotIds)
                .stream()
                .collect(Collectors.groupingBy(BizEcommerceOrderProductSku::getSpuSnapshotId,
                        LinkedHashMap::new,
                        Collectors.toCollection(ArrayList::new)));
        for (BizEcommerceOrderProduct dbProduct : dbProducts) {
            dbProduct.setSkuList(new ArrayList<>(dbSkuMap.getOrDefault(dbProduct.getSpuSnapshotId(), Collections.emptyList())));
        }
    }


    /**
     * 新增产品及其SKU，并记录创建日志
     *
     * @param orderId           订单id
     * @param product           产品
     * @param snapshotOrderType 快照单据类型
     * @param isTemp            是否暂存
     */
    private void createOrderProductForLog(Long orderId,
                                          BizEcommerceOrderProduct product,
                                          Integer snapshotOrderType,
                                          Boolean isTemp) {
        product.setId(IdWorker.getId());
        product.setOrderId(orderId);
        product.setSpuSnapshotId(IdWorker.getId());
        createProductForLog(product, buildProductSnapshot(product), snapshotOrderType);
        createOrderProductSkusForLog(orderId, product.getSpuSnapshotId(), product.getSkuList(), isTemp);
        bizEcommerceOrderLogService.recordOrderProductCreateLog(product);
    }


    /**
     * 更新命中的产品行，并同步其SKU diff
     *
     * @param orderId              订单id
     * @param product              新产品
     * @param dbProduct            旧产品
     * @param snapshotOrderType    快照单据类型
     * @param removeSpuSnapshotIds 待删SPU快照
     * @param removeSkuSnapshotIds 待删SKU快照
     * @param isTemp               是否暂存
     */
    private void updateOrderProductForLog(Long orderId,
                                          BizEcommerceOrderProduct product,
                                          BizEcommerceOrderProduct dbProduct,
                                          Integer snapshotOrderType,
                                          List<Long> removeSpuSnapshotIds,
                                          List<Long> removeSkuSnapshotIds,
                                          Boolean isTemp) {
        Long oldSpuSnapshotId = dbProduct.getSpuSnapshotId();
        product.setId(dbProduct.getId());
        product.setOrderId(orderId);
        product.setSpuSnapshotId(IdWorker.getId());
        if (Objects.isNull(product.getProductType())) {
            product.setProductType(dbProduct.getProductType());
        }
        updateProductForLog(product, buildProductSnapshot(product), snapshotOrderType);
        bizEcommerceOrderLogService.recordOrderProductUpdateLog(dbProduct, product);
        if (JHLongUtil.isNotNullOrZero(oldSpuSnapshotId)) {
            removeSpuSnapshotIds.add(oldSpuSnapshotId);
        }
        saveOrUpdateProductSkus(orderId, product.getSpuSnapshotId(), dbProduct.getSkuList(), product.getSkuList(), removeSkuSnapshotIds, isTemp);
    }


    /**
     * 按 skuPdId 稳定更新产品下SKU
     *
     * @param orderId              订单id
     * @param spuSnapshotId        当前产品SPU快照id
     * @param dbSkuList            旧SKU列表
     * @param skuList              新SKU列表
     * @param removeSkuSnapshotIds 待删SKU快照
     * @param isTemp               是否暂存
     */
    private void saveOrUpdateProductSkus(Long orderId,
                                         Long spuSnapshotId,
                                         List<BizEcommerceOrderProductSku> dbSkuList,
                                         List<BizEcommerceOrderProductSku> skuList,
                                         List<Long> removeSkuSnapshotIds,
                                         Boolean isTemp) {
        Map<Long, List<BizEcommerceOrderProductSku>> dbSkuGroupMap = groupSkusBySkuPdId(dbSkuList);
        if (CollUtil.isNotEmpty(skuList)) {
            for (BizEcommerceOrderProductSku sku : skuList) {
                Long skuPdId = Objects.nonNull(sku) ? sku.getSkuPdId() : null;
                if (!JHLongUtil.isNotNullOrZero(skuPdId)) {
                    if (Boolean.TRUE.equals(isTemp)) {
                        continue;
                    }
                    throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
                }
                BizEcommerceOrderProductSku dbSku = pollFirstGroupItem(dbSkuGroupMap, skuPdId);
                if (Objects.isNull(dbSku)) {
                    createOrderProductSkuForLog(orderId, spuSnapshotId, sku, true);
                    continue;
                }
                updateOrderProductSkuForLog(orderId, spuSnapshotId, sku, dbSku, removeSkuSnapshotIds);
            }
        }
        for (BizEcommerceOrderProductSku dbSku : flattenGroupMapValues(dbSkuGroupMap)) {
            deleteOrderProductSkuForLog(dbSku, removeSkuSnapshotIds);
        }
    }


    /**
     * 创建产品SKU并记录日志
     *
     * @param orderId       订单id
     * @param spuSnapshotId SPU快照id
     * @param sku           SKU信息
     */
    private void createOrderProductSkuForLog(Long orderId,
                                             Long spuSnapshotId,
                                             BizEcommerceOrderProductSku sku,
                                             boolean recordLog) {
        sku.setId(IdWorker.getId());
        sku.setOrderId(orderId);
        sku.setSpuSnapshotId(spuSnapshotId);
        sku.setSkuSnapshotId(IdWorker.getId());
        sku.setStockType(BizPdStockUpEnum.REPERTORY.getStockUp());
        bizEcommerceOrderProductSkuService.createSkuForLog(sku, buildSkuSnapshot(sku));
        if (recordLog) {
            bizEcommerceOrderLogService.recordOrderProductSkuCreateLog(sku);
        }
    }


    /**
     * 批量创建产品SKU并记录日志
     *
     * @param orderId       订单id
     * @param spuSnapshotId SPU快照id
     * @param skuList       SKU列表
     * @param isTemp        是否暂存
     */
    private void createOrderProductSkusForLog(Long orderId,
                                              Long spuSnapshotId,
                                              List<BizEcommerceOrderProductSku> skuList,
                                              Boolean isTemp) {
        if (CollUtil.isEmpty(skuList)) {
            return;
        }
        for (BizEcommerceOrderProductSku sku : skuList) {
            Long skuPdId = Objects.nonNull(sku) ? sku.getSkuPdId() : null;
            if (!JHLongUtil.isNotNullOrZero(skuPdId)) {
                if (Boolean.TRUE.equals(isTemp)) {
                    continue;
                }
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
            }
            createOrderProductSkuForLog(orderId, spuSnapshotId, sku, true);
        }
    }


    /**
     * 更新产品SKU并记录日志
     *
     * @param orderId              订单id
     * @param spuSnapshotId        SPU快照id
     * @param sku                  新SKU
     * @param dbSku                旧SKU
     * @param removeSkuSnapshotIds 待删SKU快照
     */
    private void updateOrderProductSkuForLog(Long orderId,
                                             Long spuSnapshotId,
                                             BizEcommerceOrderProductSku sku,
                                             BizEcommerceOrderProductSku dbSku,
                                             List<Long> removeSkuSnapshotIds) {
        Long oldSkuSnapshotId = dbSku.getSkuSnapshotId();
        sku.setId(dbSku.getId());
        sku.setOrderId(orderId);
        sku.setSpuSnapshotId(spuSnapshotId);
        sku.setSkuSnapshotId(IdWorker.getId());
        sku.setStockType(BizPdStockUpEnum.REPERTORY.getStockUp());
        bizEcommerceOrderProductSkuService.updateSkuForLog(sku, buildSkuSnapshot(sku));
        bizEcommerceOrderLogService.recordOrderProductSkuUpdateLog(dbSku, sku);
        if (JHLongUtil.isNotNullOrZero(oldSkuSnapshotId)) {
            removeSkuSnapshotIds.add(oldSkuSnapshotId);
        }
    }


    /**
     * 删除产品及其SKU，并记录删除动作日志
     *
     * @param dbProduct            旧产品
     * @param removeSpuSnapshotIds 待删SPU快照
     * @param removeSkuSnapshotIds 待删SKU快照
     */
    private void deleteOrderProductForLog(BizEcommerceOrderProduct dbProduct,
                                          List<Long> removeSpuSnapshotIds,
                                          List<Long> removeSkuSnapshotIds) {
        if (CollUtil.isNotEmpty(dbProduct.getSkuList())) {
            for (BizEcommerceOrderProductSku dbSku : dbProduct.getSkuList()) {
                bizEcommerceOrderLogService.recordOrderProductSkuDeleteLog(dbSku);
                bizEcommerceOrderProductSkuService.removeById(dbSku.getId());
                if (JHLongUtil.isNotNullOrZero(dbSku.getSkuSnapshotId())) {
                    removeSkuSnapshotIds.add(dbSku.getSkuSnapshotId());
                }
            }
        }
        bizEcommerceOrderLogService.recordOrderProductDeleteLog(dbProduct);
        removeById(dbProduct.getId());
        if (JHLongUtil.isNotNullOrZero(dbProduct.getSpuSnapshotId())) {
            removeSpuSnapshotIds.add(dbProduct.getSpuSnapshotId());
        }
    }


    /**
     * 删除产品SKU并记录删除动作日志
     *
     * @param dbSku                旧SKU
     * @param removeSkuSnapshotIds 待删SKU快照
     */
    private void deleteOrderProductSkuForLog(BizEcommerceOrderProductSku dbSku,
                                             List<Long> removeSkuSnapshotIds) {
        bizEcommerceOrderLogService.recordOrderProductSkuDeleteLog(dbSku);
        bizEcommerceOrderProductSkuService.removeById(dbSku.getId());
        if (JHLongUtil.isNotNullOrZero(dbSku.getSkuSnapshotId())) {
            removeSkuSnapshotIds.add(dbSku.getSkuSnapshotId());
        }
    }


    /**
     * 按 pdId 分组旧产品，兼容历史脏数据残留同 pdId 多行
     *
     * @param products 产品列表
     * @return 分组结果
     */
    private Map<Long, List<BizEcommerceOrderProduct>> groupProductsByPdId(List<BizEcommerceOrderProduct> products) {
        Map<Long, List<BizEcommerceOrderProduct>> result = new LinkedHashMap<>();
        if (CollUtil.isEmpty(products)) {
            return result;
        }
        for (BizEcommerceOrderProduct product : products) {
            if (Objects.isNull(product) || !JHLongUtil.isNotNullOrZero(product.getId())) {
                continue;
            }
            Long groupKey = JHLongUtil.isNotNullOrZero(product.getPdId()) ? product.getPdId() : -product.getId();
            result.computeIfAbsent(groupKey, key -> new ArrayList<>()).add(product);
        }
        return result;
    }


    /**
     * 按 skuPdId 分组旧SKU，兼容历史脏数据残留同 skuPdId 多行
     *
     * @param skuList SKU列表
     * @return 分组结果
     */
    private Map<Long, List<BizEcommerceOrderProductSku>> groupSkusBySkuPdId(List<BizEcommerceOrderProductSku> skuList) {
        Map<Long, List<BizEcommerceOrderProductSku>> result = new LinkedHashMap<>();
        if (CollUtil.isEmpty(skuList)) {
            return result;
        }
        for (BizEcommerceOrderProductSku sku : skuList) {
            if (Objects.isNull(sku) || !JHLongUtil.isNotNullOrZero(sku.getId())) {
                continue;
            }
            Long groupKey = JHLongUtil.isNotNullOrZero(sku.getSkuPdId()) ? sku.getSkuPdId() : -sku.getId();
            result.computeIfAbsent(groupKey, key -> new ArrayList<>()).add(sku);
        }
        return result;
    }


    /**
     * 取出分组中的第一条匹配数据
     *
     * @param groupMap 分组数据
     * @param key      分组键
     * @param <T>      数据类型
     * @return 命中的第一条数据
     */
    private <T> T pollFirstGroupItem(Map<Long, List<T>> groupMap, Long key) {
        if (Objects.isNull(groupMap) || Objects.isNull(key)) {
            return null;
        }
        List<T> itemList = groupMap.get(key);
        if (CollUtil.isEmpty(itemList)) {
            return null;
        }
        T item = itemList.remove(0);
        if (itemList.isEmpty()) {
            groupMap.remove(key);
        }
        return item;
    }


    /**
     * 拉平分组剩余数据
     *
     * @param groupMap 分组结果
     * @param <T>      数据类型
     * @return 剩余数据
     */
    private <T> List<T> flattenGroupMapValues(Map<Long, List<T>> groupMap) {
        if (Objects.isNull(groupMap) || groupMap.isEmpty()) {
            return Collections.emptyList();
        }
        return groupMap.values().stream()
                .filter(CollUtil::isNotEmpty)
                .flatMap(List::stream)
                .toList();
    }


    /**
     * 构建产品快照
     *
     * @param product 产品信息
     * @return 产品快照
     */
    private BizProductSpuSnapshot buildProductSnapshot(BizEcommerceOrderProduct product) {
        return BeanUtil.copyProperties(product, BizProductSpuSnapshot.class);
    }


    /**
     * 构建SKU快照
     *
     * @param sku SKU信息
     * @return SKU快照
     */
    private BizProductSkuSnapshot buildSkuSnapshot(BizEcommerceOrderProductSku sku) {
        return buildSkuSnapshot(sku, buildSkuInfoMapBySkuPdIds(Collections.singletonList(sku.getSkuPdId())));
    }


    private BizProductSkuSnapshot buildSkuSnapshot(BizEcommerceOrderProductSku sku, Map<Long, PdSkuPageVo> skuInfoMap) {
        BizProductSkuSnapshot skuSnapshot = BeanUtil.copyProperties(sku, BizProductSkuSnapshot.class);
        PdSkuPageVo skuInfo = skuInfoMap.get(sku.getSkuPdId());
        if (Objects.isNull(skuInfo)) {
            return skuSnapshot;
        }
        // SKU快照必须沉淀供货商等档案信息，避免下游单据只拿到空快照。
        if (CharSequenceUtil.isNotBlank(skuInfo.getSkuPdCode())) {
            skuSnapshot.setSkuPdCode(skuInfo.getSkuPdCode());
        }
        skuSnapshot.setSupplierId(skuInfo.getSupplierId());
        skuSnapshot.setSupplierCode(skuInfo.getSupplierCode());
        skuSnapshot.setSupplierName(skuInfo.getSupplierName());
        skuSnapshot.setSupplierType(skuInfo.getSupplierType());
        skuSnapshot.setSupplyGrade(skuInfo.getSupplyGrade());
        skuSnapshot.setReplenishSpecs(skuInfo.getReplenishSpecs());
        skuSnapshot.setManufacturerNo(skuInfo.getManufacturerNo());
        skuSnapshot.setProductionCycle(skuInfo.getProductionCycle());
        skuSnapshot.setSkuPdRemark(skuInfo.getRemarks());
        return skuSnapshot;
    }


    private Map<Long, PdSkuPageVo> buildSkuInfoMap(List<BizEcommerceOrderProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return Collections.emptyMap();
        }
        List<Long> skuPdIds = products.stream()
                .filter(Objects::nonNull)
                .map(BizEcommerceOrderProduct::getSkuList)
                .filter(skuList -> CollUtil.isNotEmpty(skuList))
                .flatMap(List::stream)
                .map(BizEcommerceOrderProductSku::getSkuPdId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList();
        return buildSkuInfoMapBySkuPdIds(skuPdIds);
    }


    private Map<Long, PdSkuPageVo> buildSkuInfoMapBySkuPdIds(List<Long> skuPdIds) {
        if (CollUtil.isEmpty(skuPdIds)) {
            return Collections.emptyMap();
        }
        List<PdSkuPageVo> skuInfos = pdInfoSkuService.getSkuInfoBySkuIds(skuPdIds);
        if (CollUtil.isEmpty(skuInfos)) {
            return Collections.emptyMap();
        }
        return skuInfos.stream()
                .filter(Objects::nonNull)
                .filter(skuInfo -> JHLongUtil.isNotNullOrZero(skuInfo.getSkuPdId()))
                .collect(Collectors.toMap(PdSkuPageVo::getSkuPdId, Function.identity(), (oldValue, newValue) -> oldValue));
    }


    public void saveOrderProducts(Long orderId, Integer orderType, List<BizEcommerceOrderProduct> products, Boolean isTemp) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        BizSourceBillTypeEnum billTypeEnum = getOrderBillType(orderType);
        Map<Long, PdSkuPageVo> skuInfoMap = buildSkuInfoMap(products);
        List<BizEcommerceOrderProduct> insertProducts = new ArrayList<>(products.size());
        List<BizEcommerceOrderProductSku> insertSkus = new ArrayList<>();
        List<BizProductSpuSnapshot> spuSnapshots = new ArrayList<>(products.size());
        List<BizProductSkuSnapshot> skuSnapshots = new ArrayList<>();
        Map<Long, Integer> offShelfFlagMap = buildProductOffShelfFlagMap(products.stream()
                .map(BizEcommerceOrderProduct::getPdId)
                .filter(JHLongUtil::isNotNullOrZero)
                .distinct()
                .toList());
        for (BizEcommerceOrderProduct product : products) {
            Long pdId = product.getPdId();
            if (!JHLongUtil.isNotNullOrZero(pdId)) {
                throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
            }
            product.setId(IdWorker.getId());
            product.setOrderId(orderId);
            product.setSpuSnapshotId(IdWorker.getId());
            product.setOffShelfFlagSnapshot(offShelfFlagMap.getOrDefault(pdId, product.getOffShelfFlagSnapshot()));
            insertProducts.add(product);
            spuSnapshots.add(BeanUtil.copyProperties(product, BizProductSpuSnapshot.class));

            List<BizEcommerceOrderProductSku> skuList = product.getSkuList();
            if (CollUtil.isEmpty(skuList)) {
                continue;
            }
            for (BizEcommerceOrderProductSku sku : skuList) {
                Long skuPdId = sku.getSkuPdId();
                if (!JHLongUtil.isNotNullOrZero(skuPdId)) {
                    if (Boolean.TRUE.equals(isTemp)) {
                        continue;
                    }
                    throw new ServiceException(CommonErrorCode.ORDER_PARAM_CHECK_ERROR);
                }
                sku.setId(IdWorker.getId());
                sku.setOrderId(orderId);
                sku.setSkuPdId(skuPdId);
                sku.setSpuSnapshotId(product.getSpuSnapshotId());
                sku.setSkuSnapshotId(IdWorker.getId());
                insertSkus.add(sku);

                BizProductSkuSnapshot skuSnapshot = buildSkuSnapshot(sku, skuInfoMap);
                skuSnapshot.setSpuSnapshotId(product.getSpuSnapshotId());
                skuSnapshots.add(skuSnapshot);
            }
        }
        saveBatchIfPresent(insertProducts);
        bizEcommerceOrderProductSkuService.saveBatchIfPresent(insertSkus);
        bizProductSpuSnapshotService.generateSnapshotWithSpu(spuSnapshots, orderId, billTypeEnum.getValue());
        bizProductSkuSnapshotService.batchInsert(skuSnapshots);
    }


    public void removeOrderProducts(Long orderId, Integer orderType) {
        List<Long> spuSnapshotIds = listSpuSnapshotIdsByOrderId(orderId);
        List<Long> skuSnapshotIds = bizEcommerceOrderProductSkuService.listSkuSnapshotIdsByOrderId(orderId);
        bizEcommerceOrderProductSkuService.removeByOrderId(orderId);
        removeByOrderId(orderId);
        deleteProductSnapshots(orderType, spuSnapshotIds, skuSnapshotIds);
    }


    /**
     * 删除产品与SKU快照
     *
     * @param orderType      订单类型
     * @param spuSnapshotIds SPU快照id列表
     * @param skuSnapshotIds SKU快照id列表
     */
    private void deleteProductSnapshots(Integer orderType,
                                        List<Long> spuSnapshotIds,
                                        List<Long> skuSnapshotIds) {
        if (CollUtil.isNotEmpty(spuSnapshotIds)) {
            BizSourceBillTypeEnum billTypeEnum = getOrderBillType(orderType);
            bizProductSpuSnapshotService.deleteBySnapshotIdsAndType(spuSnapshotIds, billTypeEnum.getValue());
        }
        if (CollUtil.isNotEmpty(skuSnapshotIds)) {
            bizProductSkuSnapshotService.deleteByIds(skuSnapshotIds);
        }
    }


    public void fillProductPdIdBySnapshot(List<BizEcommerceOrderProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<Long> snapshotIds = products.stream()
                .map(BizEcommerceOrderProduct::getSpuSnapshotId)
                .filter(JHLongUtil::isNotNullOrZero)
                .toList();
        if (CollUtil.isEmpty(snapshotIds)) {
            return;
        }
        Map<Long, Long> snapshotPdIdMap = bizProductSpuSnapshotService.queryPdIdBySpuSnapshotIds(snapshotIds).stream()
                .filter(Objects::nonNull)
                .filter(snapshot -> JHLongUtil.isNotNullOrZero(snapshot.getSpuSnapshotId()))
                .collect(Collectors.toMap(BizProductSpuSnapshot::getSpuSnapshotId,
                        BizProductSpuSnapshot::getPdId,
                        (v1, v2) -> v1,
                        LinkedHashMap::new));
        for (BizEcommerceOrderProduct product : products) {
            if (Objects.isNull(product) || !JHLongUtil.isNotNullOrZero(product.getSpuSnapshotId())) {
                continue;
            }
            product.setPdId(snapshotPdIdMap.get(product.getSpuSnapshotId()));
        }
    }


    private BizSourceBillTypeEnum getOrderBillType(Integer orderType) {
        return getOrderTypeEnum(orderType).getBillTypeEnum();
    }


    /**
     * 获取电商订单类型枚举
     *
     * @param orderType 订单类型
     * @return 电商订单类型枚举
     */
    private BizEcommerceOrderTypeEnum getOrderTypeEnum(Integer orderType) {
        BizEcommerceOrderTypeEnum orderTypeEnum = BizEcommerceOrderTypeEnum.getByValue(orderType);
        if (Objects.isNull(orderTypeEnum)) {
            throw new ServiceException(BusinessCenterErrorCode.E39571);
        }
        return orderTypeEnum;
    }

    private BigDecimal defaultBigDecimal(BigDecimal value) {
        return Objects.nonNull(value) ? value : BigDecimal.ZERO;
    }
}
