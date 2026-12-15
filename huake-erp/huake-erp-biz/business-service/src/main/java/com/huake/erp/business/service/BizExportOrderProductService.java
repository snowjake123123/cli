package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizExportOrderProductMapper;
import com.huake.erp.business.entity.BizExportOrderProduct;
import com.huake.erp.business.entity.BizExportOrderProductDetailRespVo;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.enums.SalesOrderProductTypeEnum;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.vo.req.AdvancedVo;
import com.huake.erp.business.vo.req.BizExportOrderProductPageVo;
import com.huake.erp.business.vo.req.pd.BizProductPackageSnapshotReqVo;
import com.huake.erp.business.vo.req.pd.snapshot.CommonSpuSnapshotConvertUtil;
import com.huake.erp.business.vo.resp.BizSaleOrderProductAndCostRespVo;
import com.huake.erp.business.vo.resp.BizSaleOrderProductCountVo;
import com.huake.erp.business.vo.resp.SaleOrderPdInfoVo;
import com.huake.erp.business.vo.resp.trace.BizProductEntryTraceVo;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.BusinessCenterErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.product.entity.PdInfoSpu;
import com.huake.erp.product.entity.PdPackage;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoDetailService;
import com.huake.erp.product.service.PdInfoSpuService;
import com.huake.erp.product.service.PdInfoSpuTwoService;
import com.huake.erp.product.service.PdPackageService;
import com.huake.erp.product.vo.req.ProductSalesAnalysisReqVo;
import com.huake.erp.product.vo.resp.PdHsInfoVo;
import com.huake.erp.product.vo.resp.PdInfoSpuBrandVo;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 出口订单产品信息 服务实现类
 *
 * @author heyangyang
 * @since 2023-03-03
 */
@Service
@Slf4j
public class BizExportOrderProductService extends ServiceImpl<BizExportOrderProductMapper, BizExportOrderProduct> {

    @Resource
    private PdInfoSpuTwoService pdInfoSpuTwoService;
    @Resource
    private PdInfoSpuService pdInfoSpuService;
    @Resource
    private PdInfoDetailService pdInfoDetailService;

    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;
    @Resource
    private BizProductPackSnapshotService bizProductPackSnapshotService;
    @Resource
    private PdPackageService pdPackageService;

    /**
     * 根据产品ID集统计购买的客户数
     *
     * @param pdIds          产品ID集
     * @param orderDateBegin 单据日期开始
     * @param orgId          组织ID
     * @return 客户数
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
        pdNumMaps.forEach(n -> {
            pdNumResMap.put(Long.valueOf(n.get("pd_id").toString()),
                    Integer.valueOf(String.valueOf(ObjectUtils.isEmpty(n.get("total_num")) ? NumberConstants.ZERO : n.get("total_num").toString())));
        });

        return pdNumResMap;
    }

    /**
     * 条件查询产品ID集
     * <p>服务于产品销量分析报表，定制化接口</p>
     *
     * @param reqVo 查询条件
     * @return 产品ID集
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
     * @return 订单产品信息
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
     * 批量添加产品信息
     *
     * @param exportOrdId 出口订单id
     * @param products    订单信息
     * @param isGenerate  是否从报价单生成
     */
    public void insertBatch(Long exportOrdId, List<BizExportOrderProduct> products, boolean isGenerate) {
        if (CollUtil.isEmpty(products)) {
            return;
        }
        // 查询产品品牌
        List<Long> pdIds = products.stream().map(BizExportOrderProduct::getPdId).toList();
        Map<Long, PdInfoSpuBrandVo> brandMap = pdInfoSpuTwoService.getBrandMapByPdIds(pdIds);
        List<BizProductPackageSnapshotReqVo> packageList = new ArrayList<>(products.size());
        // 预备新增快照的产品信息
        List<BizExportOrderProduct> needGenerateSpuSnapshotProductList = new ArrayList<>(products.size());
        for (BizExportOrderProduct product : products) {
            product.setId(null);
            // 非上游生成的产品时 设置产品快照ID
            if (!isGenerate || Objects.isNull(product.getSpuSnapshotId())) {
                product.setSpuSnapshotId(IdWorker.getId());
                // 处理产品品牌
                if (brandMap.containsKey(product.getPdId())) {
                    PdInfoSpuBrandVo spuBrandVo = brandMap.get(product.getPdId());
                    product.setBrandId(spuBrandVo.getBrandId());
                    product.setBrandNameCn(spuBrandVo.getBrandNameCn());
                    product.setBrandNameEn(spuBrandVo.getBrandNameEn());
                }
                needGenerateSpuSnapshotProductList.add(product);
            }

            product.setExportOdId(exportOrdId);
            product.setReceiptQuantity(BigDecimal.ZERO);
            product.setNormalOutboundQuantity(BigDecimal.ZERO);
            product.setGiveawayOutboundQuantity(BigDecimal.ZERO);
            if (SalesOrderProductTypeEnum.GIFT.getCode().equals(product.getProductType())) {
                product.setUnitPrice(BigDecimal.ZERO);
                product.setOrderAmount(BigDecimal.ZERO);
            }
            // 组装产品包装快照信息
            if (ObjectUtil.isNotNull(product.getPdPackageId())) {
                BizProductPackageSnapshotReqVo snapshotReqVo = new BizProductPackageSnapshotReqVo();
                long pdPackageSnapshotId = IdWorker.getId();
                product.setPackageSnapshotId(pdPackageSnapshotId);
                BeanUtil.copyProperties(product, snapshotReqVo);

                snapshotReqVo.setOrderId(exportOrdId);
                snapshotReqVo.setOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                snapshotReqVo.setPdPackageSnapshotId(pdPackageSnapshotId);
                packageList.add(snapshotReqVo);
            }
        }

        saveBatch(products);
        bizProductPackSnapshotService.addPackageSnapshots(packageList, SecurityUtil.getUser().getOrgId());
        // 存在需要新增产品快照的产品 生成订单产品快照
        if (CollUtil.isNotEmpty(needGenerateSpuSnapshotProductList)) {
            List<BizProductSpuSnapshot> spuSnapshots = BeanUtil.copyToList(needGenerateSpuSnapshotProductList, BizProductSpuSnapshot.class);
            productSpuSnapshotService.generateSnapshotWithSpu(spuSnapshots, exportOrdId, BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
        }
    }

    /**
     * 根据出口订单id获取产品信息
     *
     * @param exportOrdId 出口订单id
     * @return 订单包含的产品信息
     */
    public List<BizExportOrderProductDetailRespVo>
    getProductByExportOrdIdWithPdImg(Long exportOrdId) {
        List<BizExportOrderProduct> list = getProductDetailListByOrderId(exportOrdId);
        // 设置产品海关编码以及缩略图信息
        handlerOtherData(list);
        List<BizExportOrderProductDetailRespVo> listResp = BeanUtil.copyToList(list, BizExportOrderProductDetailRespVo.class);
        //遍历listResp 根据packageSnapshotId查询包装信息,赋值给listResp中的元素
        for (BizExportOrderProductDetailRespVo detailRespVo : listResp) {
            if (ObjectUtil.isNotNull(detailRespVo.getPackageSnapshotId())) {
                BizProductPackSnapshot packageSnapshot = bizProductPackSnapshotService.getById(detailRespVo.getPackageSnapshotId());
                //给packageSnapshot赋值给detailRespVo
                if (packageSnapshot != null) {
                    BeanUtils.copyProperties(packageSnapshot, detailRespVo);
                    PdPackage byId = pdPackageService.getById(packageSnapshot.getPdPackageId());
                    if (byId != null) {
                        detailRespVo.setPackageEnModes(byId.getPackageEnModes());
                    }
                }
            }
        }
        return listResp;
    }

    /**
     * 根据出口订单id获取产品信息
     *
     * @param exportOrdId 出口订单id
     * @return 订单包含的产品信息
     */
    public List<BizExportOrderProduct> getProductDetailListByOrderId(Long exportOrdId) {
        return getProductDetailByExportOrderIds(Lists.newArrayList(exportOrdId));
    }

    /**
     * 根据订单id查询产品基础信息列表（不包括产品pdId、skuPdId和详情、主图、库存等）
     *
     * @param exportOrdId 出口订单id
     * @return 订单包含的产品信息
     */
    public List<BizExportOrderProduct> getProductBaseListByOrderId(Long exportOrdId) {
        LambdaQueryWrapper<BizExportOrderProduct> queryWrapper =
                new LambdaQueryWrapper<BizExportOrderProduct>()
                        .eq(BizExportOrderProduct::getExportOdId, exportOrdId);
        return list(queryWrapper);
    }

    /**
     * 根据订单id查询产品轻量信息列表（仅产品行映射字段 + SPU快照回填pdId）
     * <p>服务于出运计划等仅需 pdId、产品行ID、包装快照映射的场景，两条本地SQL，
     * 不查产品详情、主图与可用库存，避免整包快照回填；禁止为补字段改回详情查询</p>
     *
     * @param exportOrdId 出口订单id
     * @return 产品信息列表（仅包含 id、pdId、spuSnapshotId、packageSnapshotId 字段）
     */
    public List<BizExportOrderProduct> listPdLightweightByOrderId(Long exportOrdId) {
        // 1. 仅查询映射所需的订单产品行字段；pdId 在 BizCommonSpuSnapshotVo 中为 @TableField(exist = false)，
        // 不属于表字段，进入 select 列会在运行期抛 lambda cache 异常，只能由下方 SPU 快照回填
        List<BizExportOrderProduct> products = list(new LambdaQueryWrapper<BizExportOrderProduct>()
                .select(BizExportOrderProduct::getId,
                        BizExportOrderProduct::getSpuSnapshotId, BizExportOrderProduct::getPackageSnapshotId)
                .eq(BizExportOrderProduct::getExportOdId, exportOrdId));
        if (CollUtil.isEmpty(products)) {
            return products;
        }
        // 2. 批量查询SPU快照回填pdId，覆盖规则与详情查询路径的快照转换保持一致
        List<Long> spuSnapshotIds = products.stream()
                .map(BizExportOrderProduct::getSpuSnapshotId).filter(ObjectUtil::isNotNull).toList();
        Map<Long, Long> pdIdMap = new HashMap<>();
        for (BizProductSpuSnapshot snapshot : productSpuSnapshotService.queryPdIdBySpuSnapshotIds(spuSnapshotIds)) {
            if (ObjectUtil.isNotNull(snapshot.getPdId())) {
                pdIdMap.put(snapshot.getSpuSnapshotId(), snapshot.getPdId());
            }
        }
        for (BizExportOrderProduct product : products) {
            Long pdId = pdIdMap.get(product.getSpuSnapshotId());
            if (ObjectUtil.isNotNull(pdId)) {
                product.setPdId(pdId);
            }
        }
        return products;
    }

    /**
     * 根据出口订单集合 获取订单产品信息
     *
     * @param exportOrdIdList 出口订单id集合
     * @return 出口订单产品信息
     */
    public List<BizExportOrderProduct> getProductDetailByExportOrderIds(List<Long> exportOrdIdList) {
        List<BizExportOrderProduct> result = Lists.newArrayList();
        if (CollUtil.isEmpty(exportOrdIdList)) {
            return result;
        }
        LambdaQueryWrapper<BizExportOrderProduct> queryWrapper =
                new LambdaQueryWrapper<BizExportOrderProduct>()
                        .in(BizExportOrderProduct::getExportOdId, exportOrdIdList);
        List<BizExportOrderProduct> orderProductList = list(queryWrapper);

        // 查询产品快照
        List<Long> snapshotIds = orderProductList.stream().map(BizExportOrderProduct::getSpuSnapshotId).collect(Collectors.toList());
        List<BizProductSpuSnapshot> spuSnapshots = productSpuSnapshotService.querySpuSnapshotByIds(snapshotIds);
        CommonSpuSnapshotConvertUtil.convert(spuSnapshots, orderProductList);
        return orderProductList;
    }

    /**
     * 编辑订单产品信息
     *
     * @param exportOrdId 订单id
     * @param products    产品新
     */
    public void edit(Long exportOrdId, @NotNull List<BizExportOrderProduct> products) {
        List<BizExportOrderProduct> dbProducts = getProductBaseListByOrderId(exportOrdId);

        List<Long> updateIds = products.stream()
                .map(BizExportOrderProduct::getId)
                .filter(Objects::nonNull)
                .toList();

        List<Long> dbIds = dbProducts.stream().map(BizExportOrderProduct::getId).toList();
        Map<Long, BizExportOrderProduct> orderProductMap = dbProducts.stream().collect(Collectors.toMap(BizExportOrderProduct::getId, Function.identity()));

        // 编辑产品信息
        List<BizExportOrderProduct> updateBatch = products.stream()
                .filter(o -> updateIds.contains(o.getId()))
                .toList();
        List<BizProductPackageSnapshotReqVo> packageUpdateEntityList = new ArrayList<>(updateBatch.size());

        // 本次修改的产品对应的包装快照id列表
        for (BizExportOrderProduct batch : updateBatch) {
            if (ObjectUtil.isNull(batch.getPackageSnapshotId()) && ObjectUtil.isNotNull(batch.getPdPackageId())) {
                BizProductPackageSnapshotReqVo snapshotReqVo = new BizProductPackageSnapshotReqVo();
                long pdPackageSnapshotId = IdWorker.getId();
                batch.setPackageSnapshotId(pdPackageSnapshotId);
                BeanUtil.copyProperties(batch, snapshotReqVo);

                snapshotReqVo.setOrderId(exportOrdId);
                snapshotReqVo.setOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                snapshotReqVo.setPdPackageSnapshotId(pdPackageSnapshotId);

                packageUpdateEntityList.add(snapshotReqVo);
            }
        }

        updateBatchById(updateBatch);
        bizProductPackSnapshotService.addPackageSnapshots(packageUpdateEntityList, SecurityUtil.getUser().getOrgId());

        // 修改包装快照信息
        List<BizProductPackageSnapshotReqVo> updatePackageEntityList = new ArrayList<>();
        for (BizExportOrderProduct updateProduct : products) {
            if (ObjectUtil.isNotNull(updateProduct.getPackageSnapshotId())) {
                BizProductPackageSnapshotReqVo snapshotReqVo = new BizProductPackageSnapshotReqVo();
                BeanUtil.copyProperties(updateProduct, snapshotReqVo);
                snapshotReqVo.setPdPackageSnapshotId(updateProduct.getPackageSnapshotId());
                updatePackageEntityList.add(snapshotReqVo);
            }
        }
        bizProductPackSnapshotService.updatePackageSnapshots(updatePackageEntityList);


        // 删除产品信息
        List<Long> removeIds = dbIds.stream()
                .filter(id -> !updateIds.contains(id))
                .toList();
        if (CollUtil.isNotEmpty(removeIds)) {
            removeBatchByIds(removeIds);
            List<Long> delSpuSnapshots = new ArrayList<>();
            List<Long> packageSnapshotIds = new ArrayList<>();
            for (Long removeId : removeIds) {
                BizExportOrderProduct orderProduct = orderProductMap.get(removeId);
                if (Objects.nonNull(orderProduct)) {
                    delSpuSnapshots.add(orderProduct.getSpuSnapshotId());
                    packageSnapshotIds.add(orderProduct.getPackageSnapshotId());
                }
            }
            if (CollUtil.isNotEmpty(delSpuSnapshots)) {
                productSpuSnapshotService.deleteBySnapshotIdsAndType(delSpuSnapshots, BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
            }
            // 删除产品包装信息
            if (CollUtil.isNotEmpty(packageSnapshotIds)) {
                bizProductPackSnapshotService.deletePackageSnapshots(packageSnapshotIds, exportOrdId, BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
            }
        }

        // 新增产品信息
        List<BizExportOrderProduct> insertBatch = products.stream().filter(o -> Objects.isNull(o.getId())).toList();
        List<BizProductPackageSnapshotReqVo> packageEntityList = new ArrayList<>(insertBatch.size());
        if (CollUtil.isNotEmpty(insertBatch)) {
            for (BizExportOrderProduct batch : insertBatch) {
                batch.setExportOdId(exportOrdId);
                if (ObjectUtil.isNotNull(batch.getPdPackageId())) {
                    BizProductPackageSnapshotReqVo snapshotReqVo = new BizProductPackageSnapshotReqVo();
                    long pdPackageSnapshotId = IdWorker.getId();
                    batch.setPackageSnapshotId(pdPackageSnapshotId);
                    BeanUtil.copyProperties(batch, snapshotReqVo);

                    snapshotReqVo.setOrderId(exportOrdId);
                    snapshotReqVo.setOrderType(BizSourceBillTypeEnum.EXPORT_ORDER.getValue());
                    snapshotReqVo.setPdPackageSnapshotId(pdPackageSnapshotId);
                    packageEntityList.add(snapshotReqVo);
                }
            }
            insertBatch(exportOrdId, insertBatch, false);
            bizProductPackSnapshotService.addPackageSnapshots(packageEntityList, SecurityUtil.getUser().getOrgId());
        }
    }


    /**
     * 根据订单id获取产品信息
     *
     * @param productPageVo 查询条件
     * @return 订单对应的产品信息
     */
    public BaseResult<Page<BizExportOrderProduct>> getProductByExportOdId(BizExportOrderProductPageVo productPageVo) {
        Page<BizExportOrderProduct> page = new Page<>(productPageVo.getPageNum(), productPageVo.getPageSize());
        Page<BizExportOrderProduct> pageResult = baseMapper.pageExportOrderProduct(page, productPageVo);
        // 设置产品库存以及缩略图信息
        handlerOtherData(pageResult.getRecords());
        return BaseResult.ofSuccess(pageResult);
    }

    /**
     * 产品数据校验
     *
     * @param products      产品信息
     * @param nonGenerating 是否是有报价单生成  是 不进行数量校验 否进行数量校验
     * @return 是否错误
     */
    public BaseResult<String> checkProduct(List<BizExportOrderProduct> products, boolean nonGenerating) {
        if (CollUtil.isEmpty(products)) {
            return null;
        }
        Set<Long> pdIds = products.stream().map(BizExportOrderProduct::getPdId).collect(Collectors.toSet());
        List<PdInfoSpu> pdInfoSpus = pdInfoSpuService.listByIds(pdIds);
        if (!Objects.equals(pdInfoSpus.size(), pdIds.size())) {
            return BaseResult.ofFail(BusinessCenterErrorCode.BIZ_BASE_PRODUCT_NOT_EXIST);
        }
        return null;
    }


    /**
     * 根据订单id获取销售报价单id集合
     *
     * @param idList 出口订单id集合
     * @return 销售报价单id集合
     */
    public List<Long> selectQuotationIdsByExportOdIds(List<Long> idList) {
        return baseMapper.selectQuotationIdsByExportOdIds(idList);
    }

    /**
     * 设置返回数据缩略图信息以及库存信息
     *
     * @param productList 产品信息
     */
    private void handlerOtherData(List<BizExportOrderProduct> productList) {
        if (CollUtil.isEmpty(productList)) {
            return;
        }
        List<Long> pdIds = productList.stream().map(BizExportOrderProduct::getPdId).toList();
        Map<Long, PdHsInfoVo> pdHsInfoMap = pdInfoDetailService.getPdHsInfoMap(pdIds);
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        for (BizExportOrderProduct r : productList) {
            r.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(r.getPdId(), StringUtils.EMPTY));
            r.setCustomsCode(pdHsInfoMap.getOrDefault(r.getPdId(), new PdHsInfoVo()).getHsCode());
        }
    }

    public List<BizSaleOrderProductCountVo> selectProductCountByOrderId(List<Long> orderIds) {
        return baseMapper.selectProductCountByOrderId(orderIds);
    }

    public List<BizSaleOrderProductCountVo> findProductNum(List<Long> orderIds, AdvancedVo advanced) {
        return baseMapper.findProductNum(orderIds, advanced);
    }


    /**
     * 出口订单备货记录-供货计划单分支
     *
     * @param orderId 出口订单id
     * @return {@link BizProductEntryTraceVo }
     */
    public List<BizProductEntryTraceVo> getWarehousingRecordWithSupply(Long orderId) {
        return baseMapper.getWarehousingRecordWithSupply(orderId);
    }


    /**
     * 出口订单备货记录-无供货计划单分支
     *
     * @param orderId 出口订单id
     * @return {@link BizProductEntryTraceVo }
     */
    public List<BizProductEntryTraceVo> getWarehousingRecordWithOutSupply(Long orderId) {
        return baseMapper.getWarehousingRecordWithOutSupply(orderId);
    }


    public List<BizExportOrderProduct> selectPdIdAndUnitPrice(List<Long> exportOrderIdList) {
        return baseMapper.selectPdIdAndUnitPrice(exportOrderIdList);
    }

    public List<BizExportOrderProduct> selectProductByOrderPdId(List<Long> orderIds, List<Long> pdIds) {
        return baseMapper.selectProductByOrderPdId(orderIds, pdIds);
    }

    public List<BizSaleOrderProductAndCostRespVo.ProductRespVo> getAllProductInfosBySaleOrderId(Long saleOrderId) {
        return baseMapper.getAllProductInfosBySaleOrderId(saleOrderId);
    }

    public List<BizSaleOrderProductAndCostRespVo.ProductRespVo> getAllProductInfosBySaleOrderIds(List<Long> exportOrderIds) {
        return baseMapper.getAllProductInfosBySaleOrderIds(exportOrderIds);
    }
}
