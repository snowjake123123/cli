package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizDomesticOrderProductMapper;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.enums.BizOrderSourceEnum;
import com.huake.erp.business.enums.BizPdStockUpEnum;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.req.BizDomesticOrderAddReqVo;
import com.huake.erp.business.vo.req.BizDomesticOrderBaseAdd;
import com.huake.erp.business.vo.req.BizDomesticOrderBaseReqVo;
import com.huake.erp.business.vo.req.BizDomesticOrderProductAdd;
import com.huake.erp.business.vo.req.pd.BizProductPackageSnapshotReqVo;
import com.huake.erp.business.vo.req.pd.snapshot.CommonSpuSnapshotConvertUtil;
import com.huake.erp.business.vo.resp.BizDomesticOrderProductDetailRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductAndCostRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountVo;
import com.huake.erp.business.vo.resp.SaleOrderPdInfoVo;
import com.huake.erp.business.vo.resp.trace.BizProductEntryTraceVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.system.enums.WarehouseTypeEnum;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdInfoSpuTwoService;
import com.huake.erp.product.vo.req.ProductSalesAnalysisReqVo;
import com.huake.erp.product.vo.resp.PdInfoSpuBrandVo;
import com.huake.erp.system.util.AmountUtil;
import com.huake.erp.wms.enums.WmsEntryStatusEnum;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.huake.erp.system.util.DecimalFormatUtil.settingAmountFormat;

/**
 * 内销订单产品信息服务实现类
 *
 * @author jiangzc
 * @since 2023-03-06
 */
@Service
@Slf4j
public class BizDomesticOrderProductService extends ServiceImpl<BizDomesticOrderProductMapper, BizDomesticOrderProduct> {

    @Resource
    private PdInfoDetailService pdInfoDetailService;
    @Resource
    private PdInfoSpuTwoService pdInfoSpuTwoService;

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;

    @Resource
    private BizProductPackSnapshotService bizProductPackSnapshotService;

    /**
     * 根据产品ID集统计购买的客户数
     *
     * @param pdIds          产品id集合
     * @param orderDateBegin 开始时间
     * @param orgId          组织id
     */
    public Integer sumCustomerByPdIds(List<Long> pdIds, Date orderDateBegin, Long orgId) {
        if (CollectionUtils.isEmpty(pdIds) || ObjectUtils.isEmpty(orgId) || ObjectUtils.isEmpty(orderDateBegin)) {
            return NumberConstants.ZERO;
        }

        Integer customerNum = baseMapper.sumCustomerByPdIds(pdIds, orgId, orderDateBegin);

        return ObjectUtils.isEmpty(customerNum) ? NumberConstants.ZERO : customerNum;
    }

    /**
     * 通过【产品ID集】查询成功转化为出口订单的订单个数
     *
     * @param pdIds          产品ID集
     * @param orgId          组织ID
     * @param orderDateBegin 单据日期开始
     * @param orderDateEnd   单据日期结束
     * @return
     */
    public Map<Long, Integer> listOrderPdNumByPdIds(List<Long> pdIds, Long orgId, Date orderDateBegin, Date orderDateEnd) {
        if (CollectionUtils.isEmpty(pdIds)) {
            return Collections.emptyMap();
        }

        List<Map<String, Object>> pdNumMaps = baseMapper.listOrderPdNumByPdIds(pdIds, orgId, orderDateBegin, orderDateEnd);
        if (CollectionUtils.isEmpty(pdNumMaps)) {
            return Collections.emptyMap();
        }

        Map<Long, Integer> pdNumResMap = new HashMap<>();
        pdNumMaps.forEach(n -> pdNumResMap.put(Long.valueOf(n.get("pd_id").toString()),
                Integer.valueOf(String.valueOf(ObjectUtils.isEmpty(n.get("total_num")) ? NumberConstants.ZERO : n.get("total_num").toString()))));

        return pdNumResMap;
    }

    /**
     * 条件查询产品ID集
     * <p>服务于产品销量分析报表，定制化接口</p>
     *
     * @param reqVo 查询条件
     * @return
     */
    public List<Long> listPdId(ProductSalesAnalysisReqVo reqVo) {
        if (ObjectUtils.isEmpty(reqVo)) {
            return Collections.emptyList();
        }
        return baseMapper.listPdId(reqVo);
    }

    /**
     * 条件查询订单及订单产品信息
     * <p>服务于产品销量分析报表，定制化接口</p>
     *
     * @param reqVo 查询条件
     * @return
     */
    public List<SaleOrderPdInfoVo> listOrderPdInfo(ProductSalesAnalysisReqVo reqVo) {
        if (ObjectUtils.isEmpty(reqVo)) {
            return Collections.emptyList();
        }

        List<Long> pdIds = reqVo.getPdIds();
        if (CollUtil.isEmpty(pdIds)) {
            return Collections.emptyList();
        }
        List<SaleOrderPdInfoVo> allOrderProductList = new ArrayList<>();
        List<List<Long>> partitionPdIds = Lists.partition(pdIds, NumberConstants.TWO_THOUSAND);
        AtomicReference<Long> maxOrderProductId = new AtomicReference<>(NumberConstants.LONG_ZERO);

        // 循环获取数据
        partitionPdIds.forEach(partitionPdIdsList -> {
            ProductSalesAnalysisReqVo analysisReqVo = new ProductSalesAnalysisReqVo();
            BeanUtils.copyProperties(reqVo, analysisReqVo);
            analysisReqVo.setPdIds(partitionPdIdsList);
            List<SaleOrderPdInfoVo> orderPdInfoList = baseMapper.listOrderPdInfo(analysisReqVo, maxOrderProductId.get());
            if (CollectionUtils.isNotEmpty(orderPdInfoList)) {
                allOrderProductList.addAll(orderPdInfoList);
                maxOrderProductId.set(orderPdInfoList.stream().map(SaleOrderPdInfoVo::getOrderProductId).max(Long::compareTo).orElse(NumberConstants.LONG_ZERO));
            }
        });

        return allOrderProductList;
    }


    /**
     * 新增订单产品列表
     *
     * @param addReqVo 订单参数
     * @param orderId  订单id
     * @param submitDateRate 原币兑组织本位币固定快照
     * @return 订单内产品金额合计
     */
    @Transactional(rollbackFor = Exception.class)
    public void addProductsWithOrder(BizDomesticOrderAddReqVo addReqVo, Long orderId, BigDecimal submitDateRate) {
        BizDomesticOrderBaseAdd orderBase = addReqVo.getOrderBase();
        String currencyName = orderBase.getCurrencyType();
        List<BizDomesticOrderProductAdd> orderProductList = addReqVo.getOrderProducts();

        // 销售订单是否从销售报价单生成
        boolean isGenerate = BizOrderSourceEnum.GENERATE.getValue().equals(orderBase.getSource());

        if (CollUtil.isNotEmpty(orderProductList)) {
            // 查询产品品牌
            List<Long> pdIds = orderProductList.stream().map(BizDomesticOrderProductAdd::getPdId).toList();
            Map<Long, PdInfoSpuBrandVo> brandMap = pdInfoSpuTwoService.getBrandMapByPdIds(pdIds);

            List<BizDomesticOrderProduct> entityList = new ArrayList<>(orderProductList.size());
            List<BizProductPackageSnapshotReqVo> newPackageEntityList = new ArrayList<>(orderProductList.size());
            // 预备新增快照的产品信息
            List<BizDomesticOrderProduct> needGenerateSpuSnapshotProductList = new ArrayList<>(orderProductList.size());
            for (BizDomesticOrderProductAdd orderProductAdd : orderProductList) {
                BizDomesticOrderProduct productEntity = new BizDomesticOrderProduct();
                BeanUtil.copyProperties(orderProductAdd, productEntity, "id");
                productEntity.setOrderId(orderId);
                // 非上游生成的产品时 设置产品快照ID
                if (!isGenerate || Objects.isNull(productEntity.getSpuSnapshotId())) {
                    productEntity.setSpuSnapshotId(IdWorker.getId());
                    // 处理产品品牌
                    if (brandMap.containsKey(orderProductAdd.getPdId())) {
                        PdInfoSpuBrandVo spuBrandVo = brandMap.get(orderProductAdd.getPdId());
                        orderProductAdd.setBrandId(spuBrandVo.getBrandId());
                        orderProductAdd.setBrandNameCn(spuBrandVo.getBrandNameCn());
                        orderProductAdd.setBrandNameEn(spuBrandVo.getBrandNameEn());
                    }
                    needGenerateSpuSnapshotProductList.add(productEntity);
                }
                if (StringUtils.isNotBlank(currencyName) && ObjectUtil.isNotNull(orderProductAdd.getOrderAmount())) {
                    BigDecimal convert = CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyName, orderProductAdd.getOrderAmount(),
                            submitDateRate);
                    productEntity.setBaseCurrencyProductAmount(settingAmountFormat(convert));
                }
                if (SalesOrderProductTypeEnum.GIFT.getCode().equals(productEntity.getProductType())) {
                    productEntity.setUnitPrice(BigDecimal.ZERO);
                    productEntity.setCount(BigDecimal.ZERO);
                }
                productEntity.setGiveawayOutboundQuantity(BigDecimal.ZERO);
                productEntity.setNormalOutboundQuantity(BigDecimal.ZERO);
                productEntity.setReceiptQuantity(BigDecimal.ZERO);
                entityList.add(productEntity);
                // 组装产品包装快照信息
                buildPackageList(orderId, orderProductAdd, productEntity, newPackageEntityList, new ArrayList<>());
            }
            saveBatch(entityList);

            bizProductPackSnapshotService.addPackageSnapshots(newPackageEntityList, SecurityUtil.getUser().getOrgId());

            // 存在需要新增产品快照的产品 生成订单产品快照
            if (CollUtil.isNotEmpty(needGenerateSpuSnapshotProductList)) {
                List<BizProductSpuSnapshot> spuSnapshots = BeanUtil.copyToList(needGenerateSpuSnapshotProductList, BizProductSpuSnapshot.class);
                productSpuSnapshotService.generateSnapshotWithSpu(spuSnapshots, orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            }
        }
    }

    /**
     * 更新订单产品列表
     *
     * @param addReqVo 订单参数
     * @param orderId  订单id
     * @param submitDateRate 原币兑组织本位币固定快照
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateProducts(BizDomesticOrderAddReqVo addReqVo, Long orderId, BigDecimal submitDateRate) {
        log.debug("更新内销订单产品，orderId = {}", orderId);
        // 1. 读取原产品及需保留的快照。
        BizDomesticOrderBaseAdd orderBase = addReqVo.getOrderBase();
        String currencyName = orderBase.getCurrencyType();
        List<BizDomesticOrderProductAdd> orderProductList = addReqVo.getOrderProducts();

        // 获取订单产品列表
        List<BizDomesticOrderProduct> oldProductList = getProductBaseListByOrderId(orderId);
        Map<Long, BizDomesticOrderProduct> orderProductMap = oldProductList.stream().collect(Collectors.toMap(BizDomesticOrderProduct::getId, Function.identity()));
        List<Long> dbIds = oldProductList.stream().map(BizDomesticOrderProduct::getId).collect(Collectors.toList());
        List<Long> updateIds = orderProductList.stream().map(BizDomesticOrderProductAdd::getId).filter(Objects::nonNull).collect(Collectors.toList());
        List<Long> delSpuSnapshots = new ArrayList<>();
        // 统计需要删除的快照
        List<Long> delIds = CollUtil.subtractToList(dbIds, updateIds);
        for (Long delId : delIds) {
            BizDomesticOrderProduct orderProduct = orderProductMap.get(delId);
            if (Objects.nonNull(orderProduct)) {
                delSpuSnapshots.add(orderProduct.getSpuSnapshotId());
            }
        }
        List<Long> hisPackageSnapshotIds = oldProductList.stream().map(BizDomesticOrderProduct::getPackageSnapshotId).filter(ObjectUtil::isNotNull).toList();

        // 2. 替换旧产品，按同一提交快照计算新增产品的本位金额。
        delProductsWithOrderIds(Lists.newArrayList(orderId));
        // 删除所有的产品包装信息
        if (CollUtil.isNotEmpty(hisPackageSnapshotIds)) {
            List<Long> list = orderProductList.stream().map(BizDomesticOrderProductAdd::getPackageSnapshotId).filter(Objects::nonNull).toList();
            List<Long> needDeletedSnapshotIds = CollUtil.subtractToList(hisPackageSnapshotIds, list);
            bizProductPackSnapshotService.deletePackageSnapshots(needDeletedSnapshotIds, orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        }

        if (CollUtil.isNotEmpty(orderProductList)) {
            List<BizProductSpuSnapshot> spuSnapshots = new ArrayList<>();
            List<BizDomesticOrderProduct> entityList = new ArrayList<>(orderProductList.size());
            List<BizProductPackageSnapshotReqVo> newPackageEntityList = new ArrayList<>(orderProductList.size());
            List<BizProductPackageSnapshotReqVo> updatePackageEntityList = new ArrayList<>();

            for (BizDomesticOrderProductAdd orderProductAdd : orderProductList) {
                BizDomesticOrderProduct productEntity = new BizDomesticOrderProduct();
                BeanUtil.copyProperties(orderProductAdd, productEntity);
                productEntity.setOrderId(orderId);
                if (StringUtils.isNotBlank(currencyName) && ObjectUtil.isNotNull(orderProductAdd.getOrderAmount())) {
                    BigDecimal convert = CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyName, orderProductAdd.getOrderAmount(),
                            submitDateRate);
                    productEntity.setBaseCurrencyProductAmount(convert);
                }
                if (SalesOrderProductTypeEnum.GIFT.getCode().equals(productEntity.getProductType())) {
                    productEntity.setUnitPrice(BigDecimal.ZERO);
                    productEntity.setCount(BigDecimal.ZERO);
                }
                // 主键ID为空 说明是新增 新增的需要重新生成快照
                if (Objects.isNull(orderProductAdd.getId())) {
                    productEntity.setSpuSnapshotId(IdWorker.getId());
                    spuSnapshots.add(BeanUtil.copyProperties(productEntity, BizProductSpuSnapshot.class));
                }
                // 组装产品包装快照信息
                buildPackageList(orderId, orderProductAdd, productEntity, newPackageEntityList, updatePackageEntityList);
                entityList.add(productEntity);
            }
            saveBatch(entityList);

            // 新增包装快照信息
            bizProductPackSnapshotService.addPackageSnapshots(newPackageEntityList, SecurityUtil.getUser().getOrgId());

            // 修改包装快照信息
            bizProductPackSnapshotService.updatePackageSnapshots(updatePackageEntityList);

            // 非上游生成时 生成订单产品快照
            if (CollUtil.isNotEmpty(spuSnapshots)) {
                productSpuSnapshotService.generateSnapshotWithSpu(spuSnapshots, orderId, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            }
        }
        // 删除订单产品快照
        if (CollUtil.isNotEmpty(delSpuSnapshots)) {
            productSpuSnapshotService.deleteBySnapshotIdsAndType(delSpuSnapshots, BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
        }
        log.debug("更新内销订单产品完成，orderId = {}", orderId);
    }

    private static void buildPackageList(Long orderId, BizDomesticOrderProductAdd orderProductAdd,
                                         BizDomesticOrderProduct productEntity,
                                         List<BizProductPackageSnapshotReqVo> packageEntityList,
                                         List<BizProductPackageSnapshotReqVo> updatePackageEntityList) {
        if (ObjectUtil.isNull(orderProductAdd.getPackageSnapshotId()) && ObjectUtil.isNotNull(orderProductAdd.getPdPackageId())) {
            BizProductPackageSnapshotReqVo snapshotReqVo = new BizProductPackageSnapshotReqVo();
            long pdPackageSnapshotId = IdWorker.getId();
            productEntity.setPackageSnapshotId(pdPackageSnapshotId);
            BeanUtil.copyProperties(orderProductAdd, snapshotReqVo);

            snapshotReqVo.setPdPackageSnapshotId(pdPackageSnapshotId);
            snapshotReqVo.setOrderId(orderId);
            snapshotReqVo.setOrderType(BizSourceBillTypeEnum.DOMESTIC_ORDER.getValue());
            packageEntityList.add(snapshotReqVo);
        } else {
            if (ObjectUtil.isNotNull(orderProductAdd.getPackageSnapshotId())) {
                BizProductPackageSnapshotReqVo snapshotReqVo = new BizProductPackageSnapshotReqVo();
                snapshotReqVo.setPdPackageSnapshotId(orderProductAdd.getPackageSnapshotId());
                snapshotReqVo.setPdPackageId(orderProductAdd.getPdPackageId());
                snapshotReqVo.setPackageNetWeight(orderProductAdd.getPackageNetWeight());
                snapshotReqVo.setPackageGrossWeight(orderProductAdd.getPackageGrossWeight());
                snapshotReqVo.setPackageModes(orderProductAdd.getPackageModes());
                updatePackageEntityList.add(snapshotReqVo);
            }
        }
    }

    /**
     * 删除订单产品列表
     *
     * @param ids 订单id列表
     */
    public void delProductsWithOrderIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        baseMapper.delete(new LambdaQueryWrapper<BizDomesticOrderProduct>()
                .in(BizDomesticOrderProduct::getOrderId, ids));
    }

    /**
     * 实时修改产品信息
     *
     * @param id 订单id
     * @param currencyType 原币别
     * @param isTax 是否含税
     * @param submitDateRate 原币兑组织本位币固定快照
     * @param rateDate 原换算日期
     * @return 入库状态
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer frozenData(Long id, String currencyType, Boolean isTax, BigDecimal submitDateRate, Date rateDate) {
        List<BizDomesticOrderProduct> orderProducts = getProductDetailListByOrderId(id);
        List<Long> pdIds = orderProducts.stream().map(BizDomesticOrderProduct::getPdId).toList();
        if (CollUtil.isNotEmpty(pdIds)) {
            Map<Long, BigDecimal> pdAddedTaxMap = pdInfoDetailService.getTaxMap(pdIds);
            for (BizDomesticOrderProduct orderProduct : orderProducts) {
                //本位币金额计算
                BigDecimal orderAmount = orderProduct.getOrderAmount();
                if (SalesOrderProductTypeEnum.GIFT.getCode().equals(orderProduct.getProductType())) {
                    orderAmount = BigDecimal.ZERO;
                }
                BigDecimal baseCurrencyProductAmount = CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyType, orderAmount, submitDateRate);
                orderProduct.setBaseCurrencyProductAmount(baseCurrencyProductAmount);

                if (ObjectUtil.isNotNull(pdAddedTaxMap.get(orderProduct.getPdId()))) {
                    BigDecimal tax = pdAddedTaxMap.get(orderProduct.getPdId());
                    setTaxAmount(isTax, orderProduct, tax, baseCurrencyProductAmount);
                }
            }
        }
        return getWarehousingStatus(orderProducts);
    }

    private static void setTaxAmount(Boolean isTax, BizDomesticOrderProduct orderProduct,
                                     BigDecimal tax, BigDecimal baseCurrencyProductAmount) {
        if (Boolean.TRUE.equals(isTax)) {
            orderProduct.setValueAddedTax(tax);
            if (ObjectUtil.isNotNull(tax) && ObjectUtil.isNotNull(baseCurrencyProductAmount)) {
                BigDecimal add = AmountUtil.addSevenPlaces(tax, BigDecimal.ONE);
                BigDecimal divide = AmountUtil.divideSevenPlaces(baseCurrencyProductAmount, add);
                orderProduct.setBaseCurrencyTaxAmount(AmountUtil.formatMultiply(divide, tax));
            }
        }
    }

    /**
     * 根据产品列表返回完成标识
     *
     * @param orderProducts 产品列表
     * @return 完成标识
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer getWarehousingStatus(List<BizDomesticOrderProduct> orderProducts) {
        updateBatchById(orderProducts);
        Integer warehousingStatus = WmsEntryStatusEnum.NO_ENTRY.getEntryStatus();
        if (orderProducts.stream().anyMatch(product -> BizPdStockUpEnum.warehousingStockUp().contains(product.getStockUp()))) {
            // 入库状态设置
            warehousingStatus = WmsEntryStatusEnum.PART_ENTRY.getEntryStatus();
            // 判断所有商品是否是库存商品
            if (orderProducts.stream().allMatch(product ->
                    Objects.equals(product.getStockUp(), BizPdStockUpEnum.REPERTORY.getStockUp()))) {
                warehousingStatus = WmsEntryStatusEnum.IS_ENTRY.getEntryStatus();
            }
        }
        return warehousingStatus;
    }

    /**
     * 根据订单id查询产品详细信息列表（包括产品详情、主图、库存等）
     *
     * @param orderId 订单id
     * @return 产品信息对象列表
     */
    public List<BizDomesticOrderProduct> getProductDetailListByOrderId(Long orderId) {
        return getProductDetailListByOrderIds(Lists.newArrayList(orderId));
    }


    /**
     * 根据订单id集合批量查询产品详细信息列表（包括产品详情、主图、库存等）
     *
     * @param orderIds 订单id
     * @return 产品信息对象列表
     */
    public List<BizDomesticOrderProduct> getProductDetailListByOrderIds(List<Long> orderIds) {
        if (CollUtil.isEmpty(orderIds)) {
            return new ArrayList<>();
        }
        List<BizDomesticOrderProduct> products = baseMapper.selectList(new LambdaQueryWrapper<BizDomesticOrderProduct>()
                .in(BizDomesticOrderProduct::getOrderId, orderIds));
        // 填充产品快照属性
        fillSpuSnapshot(products);
        // 设置产品可用库存
        setAvailableStock(products);
        return products;
    }

    public List<BizDomesticOrderProductDetailRespVo> getProductDetailByOrderId(Long orderId) {
        List<BizDomesticOrderProductDetailRespVo> productDetailRespVos = baseMapper.selectProductDetailList(orderId);

        if (CollUtil.isNotEmpty(productDetailRespVos)) {
            List<Long> pdIds = productDetailRespVos.stream().map(BizDomesticOrderProduct::getPdId).toList();
            Map<Long, BigDecimal> longBigDecimalMap = wmsInvRemoteQueryService.queryPdInventoryMap(
                    pdIds, Collections.singletonList(WarehouseTypeEnum.STANDARD.getValue()));
            for (BizDomesticOrderProductDetailRespVo product : productDetailRespVos) {
                product.setAvailableStock(longBigDecimalMap.getOrDefault(product.getPdId(), BigDecimal.ZERO));
            }

            // 查询产品快照
            List<Long> snapshotIds = productDetailRespVos.stream().map(BizDomesticOrderProductDetailRespVo::getSpuSnapshotId).collect(Collectors.toList());
            List<BizProductSpuSnapshot> spuSnapshots = productSpuSnapshotService.querySpuSnapshotByIds(snapshotIds);
            CommonSpuSnapshotConvertUtil.convert(spuSnapshots, productDetailRespVos);
        }
        return productDetailRespVos;
    }


    /**
     * 填充产品快照属性
     *
     * @param products 产品信息列表
     */
    private void fillSpuSnapshot(List<BizDomesticOrderProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        // 查询产品快照
        List<Long> snapshotIds = products.stream().map(BizDomesticOrderProduct::getSpuSnapshotId).collect(Collectors.toList());
        List<BizProductSpuSnapshot> spuSnapshots = productSpuSnapshotService.querySpuSnapshotByIds(snapshotIds);
        CommonSpuSnapshotConvertUtil.convert(spuSnapshots, products);
    }


    /**
     * 根据订单id查询产品基础信息列表（不包括产品pdId、skuPdId和详情、主图、库存等）
     *
     * @param orderId 订单id
     * @return 产品信息
     */
    public List<BizDomesticOrderProduct> getProductBaseListByOrderId(Long orderId) {
        LambdaQueryWrapper<BizDomesticOrderProduct> queryWrapper =
                new LambdaQueryWrapper<BizDomesticOrderProduct>()
                        .eq(BizDomesticOrderProduct::getOrderId, orderId);
        return list(queryWrapper);
    }

    /**
     * 根据订单id查询产品轻量信息列表（仅产品行映射字段 + SPU快照回填pdId）
     * <p>服务于出运计划等仅需 pdId、产品行ID、包装快照映射的场景，两条本地SQL，
     * 不查产品详情、主图与可用库存，避免触发 WMS 远程库存查询；禁止为补字段改回详情查询</p>
     *
     * @param orderId 订单id
     * @return 产品信息列表（仅包含 id、pdId、spuSnapshotId、packageSnapshotId 字段）
     */
    public List<BizDomesticOrderProduct> listPdLightweightByOrderId(Long orderId) {
        // 1. 仅查询映射所需的订单产品行字段；pdId 在 BizCommonSpuSnapshotVo 中为 @TableField(exist = false)，
        // 不属于表字段，进入 select 列会在运行期抛 lambda cache 异常，只能由下方 SPU 快照回填
        List<BizDomesticOrderProduct> products = list(new LambdaQueryWrapper<BizDomesticOrderProduct>()
                .select(BizDomesticOrderProduct::getId,
                        BizDomesticOrderProduct::getSpuSnapshotId, BizDomesticOrderProduct::getPackageSnapshotId)
                .eq(BizDomesticOrderProduct::getOrderId, orderId));
        if (CollUtil.isEmpty(products)) {
            return products;
        }
        // 2. 批量查询SPU快照回填pdId，覆盖规则与详情查询路径的快照转换保持一致
        List<Long> spuSnapshotIds = products.stream()
                .map(BizDomesticOrderProduct::getSpuSnapshotId).filter(ObjectUtil::isNotNull).toList();
        Map<Long, Long> pdIdMap = new HashMap<>();
        for (BizProductSpuSnapshot snapshot : productSpuSnapshotService.queryPdIdBySpuSnapshotIds(spuSnapshotIds)) {
            if (ObjectUtil.isNotNull(snapshot.getPdId())) {
                pdIdMap.put(snapshot.getSpuSnapshotId(), snapshot.getPdId());
            }
        }
        for (BizDomesticOrderProduct product : products) {
            Long pdId = pdIdMap.get(product.getSpuSnapshotId());
            if (ObjectUtil.isNotNull(pdId)) {
                product.setPdId(pdId);
            }
        }
        return products;
    }


    /**
     * 根据内销订单id获取相关产品信息
     *
     * @param orderId 内销订单id
     * @return 产品信息列表
     */
    public Page<BizDomesticOrderProduct> findProducts(Long orderId, Page<BizDomesticOrderProduct> page) {
        Page<BizDomesticOrderProduct> result = baseMapper.selectProductList(orderId, page);
        List<BizDomesticOrderProduct> products = result.getRecords();
        // 填充产品快照属性
        fillSpuSnapshot(products);
        // 设置产品可用库存
        setAvailableStock(products);
        return result;
    }

    private void setAvailableStock(List<BizDomesticOrderProduct> products) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        List<Long> pdIds = products.stream().map(BizDomesticOrderProduct::getPdId).toList();
        Map<Long, BigDecimal> longBigDecimalMap = wmsInvRemoteQueryService.queryPdInventoryMap(
                pdIds, Collections.singletonList(WarehouseTypeEnum.STANDARD.getValue()));
        for (BizDomesticOrderProduct product : products) {
            product.setAvailableStock(longBigDecimalMap.getOrDefault(product.getPdId(), BigDecimal.ZERO));
        }
    }

    public List<BizSaleOrderProductCountVo> selectProductCountByOrderId(List<Long> orderIds) {
        return baseMapper.selectProductCountByOrderId(orderIds);
    }

    public List<BizSaleOrderProductCountVo> findProductNum(List<Long> orderIds, BizDomesticOrderBaseReqVo.AdvancedSearch searchCriteria) {
        return baseMapper.findProductNum(orderIds, searchCriteria);
    }


    /**
     * 内销订单备货记录-供货计划单分支
     *
     * @param orderId 内销订单id
     * @return {@link BizProductEntryTraceVo }
     */
    public List<BizProductEntryTraceVo> getWarehousingRecordWithSupply(Long orderId) {
        return baseMapper.getWarehousingRecordWithSupply(orderId);
    }


    /**
     * 内销订单备货记录-无供货计划单分支
     *
     * @param orderId 内销订单id
     * @return {@link BizProductEntryTraceVo }
     */
    public List<BizProductEntryTraceVo> getWarehousingRecordWithOutSupply(Long orderId) {
        return baseMapper.getWarehousingRecordWithOutSupply(orderId);
    }


    public List<BizDomesticOrderProduct> selectProductByOrderPdId(List<Long> orderIds, List<Long> pdIds) {
        return baseMapper.selectProductByOrderPdId(orderIds, pdIds);
    }

    public List<BizDomesticOrderProduct> selectProductByOrderSpuSnapshotIds(List<Long> orderIds, List<Long> spuSnapshotIds) {
        return baseMapper.selectProductByOrderSpuSnapshotIds(orderIds, spuSnapshotIds);
    }

    public List<BizSaleOrderProductAndCostRespVo.ProductRespVo> getAllProductInfosBySaleOrderId(Long saleOrderId) {
        return baseMapper.getAllProductInfosBySaleOrderId(saleOrderId);
    }

    public List<BizSaleOrderProductAndCostRespVo.ProductRespVo> getAllProductInfosBySaleOrderIds(List<Long> saleOrderIds) {
        return baseMapper.getAllProductInfosBySaleOrderIds(saleOrderIds);
    }
}
