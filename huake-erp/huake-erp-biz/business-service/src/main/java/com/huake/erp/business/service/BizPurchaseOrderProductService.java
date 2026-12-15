package com.huake.erp.business.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizPurchaseOrderProductMapper;
import com.huake.erp.business.entity.BizPurchaseOrderBase;
import com.huake.erp.business.entity.BizPurchaseOrderProduct;
import com.huake.erp.business.entity.pd.BizProductPackSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSkuSnapshot;
import com.huake.erp.business.entity.pd.snapshot.BizProductSpuSnapshot;
import com.huake.erp.business.enums.BizLabelTypeEnum;
import com.huake.erp.business.service.pd.BizProductPackSnapshotService;
import com.huake.erp.business.service.pd.snapshot.BizProductSpuSnapshotService;
import com.huake.erp.business.util.CurrencyRateConvertUtil;
import com.huake.erp.business.vo.req.BizPurchaseProductHistorySelVo;
import com.huake.erp.business.vo.req.pd.BizProductPackageSnapshotReqVo;
import com.huake.erp.business.vo.resp.BizPurchaseOrderProductRespVo;
import com.huake.erp.business.vo.resp.BizPurchaseProductHistoryRespVo;
import com.huake.erp.common.service.BizLabelRelationService;
import com.huake.erp.common.service.BizLabelService;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.common.vo.BizLabelAddVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.PageVO;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.product.service.PdInfoSpuTwoService;
import com.huake.erp.product.vo.resp.PdInfoSpuBrandVo;
import org.apache.commons.compress.utils.Lists;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 采购订单相关产品信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-14
 */
@Service
public class BizPurchaseOrderProductService extends ServiceImpl<BizPurchaseOrderProductMapper, BizPurchaseOrderProduct> {

    @Resource
    private BizPurchaseOrderProductService purchaseOrderProductService;
    @Resource
    private PdImgAlbumRelationService imgAlbumRelationService;
    @Resource
    private PdInfoSpuTwoService pdInfoSpuTwoService;
    @Resource
    private BizLabelService bizLabelService;
    @Resource
    private BizProductSpuSnapshotService productSpuSnapshotService;
    @Resource
    private BizProductPackSnapshotService productPackSnapshotService;
    @Resource
    private BizLabelRelationService labelRelationService;

    private static void buildPackageSnapshot(Long purchaseId,
                                             List<BizProductPackSnapshot> pdPackageSnapshots,
                                             BizPurchaseOrderProduct product) {
        BizProductPackSnapshot pdPackageSnapshot = new BizProductPackSnapshot();
        pdPackageSnapshot.setOrderId(purchaseId);
        pdPackageSnapshot.setOrderType(BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        pdPackageSnapshot.setPdPackageId(product.getPdPackageId());
        pdPackageSnapshot.setPackageModes(product.getPackageModes());
        pdPackageSnapshot.setPackageCount(product.getPackageCount());
        pdPackageSnapshot.setPackageUnit(product.getPackageUnit());
        pdPackageSnapshot.setPdPackageSnapshotId(IdWorker.getId());
        pdPackageSnapshots.add(pdPackageSnapshot);

        product.setPackageSnapshotId(pdPackageSnapshot.getPdPackageSnapshotId());
    }

    /**
     * 批量新增采购订单相关产品信息并计算产品金额总计
     *
     * @param purchaseId          采购订单id
     * @param purchaseProductList 相关产品信息
     * @param isNewOrder          是否是新增接口
     */
    @Transactional(rollbackFor = Exception.class)
    public void insertBatch(Long purchaseId, BizPurchaseOrderBase orderBase, String currencyName,
                            List<BizPurchaseOrderProduct> purchaseProductList,
                            Boolean isNewOrder) {
        if (CollUtil.isEmpty(purchaseProductList)) {
            return;
        }
        // 查询产品品牌
        List<Long> pdIds = purchaseProductList.stream().map(BizPurchaseOrderProduct::getPdId).toList();
        Map<Long, PdInfoSpuBrandVo> brandMap = pdInfoSpuTwoService.getBrandMapByPdIds(pdIds);
        List<BizProductPackSnapshot> pdPackageSnapshots = new ArrayList<>();
        Long orgId = SecurityUtil.getUser().getOrgId();
        List<BizLabelAddVo> labels = Lists.newArrayList();
        for (BizPurchaseOrderProduct product : purchaseProductList) {
            product.setId(IdWorker.getId());
            product.setPurchaseId(purchaseId);
            // 设置产品快照ID
            product.setSpuSnapshotId(IdWorker.getId());
            product.setSkuSnapshotId(IdWorker.getId());
            if (CollUtil.isNotEmpty(product.getLabels())) {
                labels.add(new BizLabelAddVo().withObjId(product.getId())
                        .withObjType(BizLabelTypeEnum.PRODUCT_LABEL.getType())
                        .withLabels(product.getLabels()));
            }
            // 计算每个产品的金额总计
            if (CharSequenceUtil.isNotBlank(currencyName) && orderBase.getSubmitDateRate() != null) {
                product.setBaseCurrencyProductAmount(CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyName, product.getOrderPrice(),
                        orderBase.getSubmitDateRate()));
                product.setBaseCurrencyUnitPrice(CurrencyRateConvertUtil.newRuleConvertByFixedRate(currencyName, product.getUnitPrice(),
                        orderBase.getSubmitDateRate()));
            }
            // 处理产品品牌
            if (brandMap.containsKey(product.getPdId())) {
                PdInfoSpuBrandVo spuBrandVo = brandMap.get(product.getPdId());
                product.setBrandId(spuBrandVo.getBrandId());
                product.setBrandNameCn(spuBrandVo.getBrandNameCn());
                product.setBrandNameEn(spuBrandVo.getBrandNameEn());
            }
            if (product.getSaleNum() == null) {
                product.setSaleNum(BigDecimal.ZERO);
            }
        }
        bizLabelService.addBatchTag(labels);
        if (Boolean.TRUE.equals(isNewOrder)) {
            purchaseProductList.forEach(product -> {
                //新增产品的包装快照处理，包装不为空，则需要加包装快照
                if (product.getPdPackageId() != null) {
                    buildPackageSnapshot(purchaseId, pdPackageSnapshots, product);
                }
            });
            if (CollUtil.isNotEmpty(pdPackageSnapshots)) {
                productPackSnapshotService.addAndBuildPackageSnapshots(pdPackageSnapshots, orgId);
            }
        }
        // 生成订单产品快照
        List<BizProductSpuSnapshot> spuSnapshots = BeanUtil.copyToList(purchaseProductList, BizProductSpuSnapshot.class);
        List<BizProductSkuSnapshot> skuSnapshots = BeanUtil.copyToList(purchaseProductList, BizProductSkuSnapshot.class);
        productSpuSnapshotService.generateSnapshotWithAll(spuSnapshots, skuSnapshots, purchaseId, BizSourceBillTypeEnum.PURCHASE_ORDER.getValue());
        purchaseOrderProductService.saveBatch(purchaseProductList);
    }

    public void packageHandle(Long purchaseId,
                              List<BizPurchaseOrderProduct> purchaseProductList) {
        Long orgId = SecurityUtil.getUser().getOrgId();
        //新加包装快照
        // 处理产品包装快照
        List<BizPurchaseOrderProductRespVo> oldPds = findProductByOrderId(purchaseId);
        Map<Long, BizPurchaseOrderProductRespVo> oldPdMap = new HashMap<>();
        if (CollUtil.isNotEmpty(oldPds)) {
            oldPdMap.putAll(oldPds.stream()
                    .collect(Collectors.toMap(BizPurchaseOrderProductRespVo::getId, Function.identity())));
        }
        List<Long> deletePackageSnapshotIds = new ArrayList<>();
        List<BizProductPackSnapshot> pdPackageSnapshots = new ArrayList<>();
        List<BizProductPackageSnapshotReqVo> updatePackageEntityList = new ArrayList<>();
        purchaseProductList.forEach(product -> {
            //新增产品的包装快照处理，包装不为空，则需要加包装快照
            if (!oldPdMap.containsKey(product.getId())
                    && Objects.isNull(product.getId())
                    && product.getPdPackageId() != null) {
                buildPackageSnapshot(purchaseId, pdPackageSnapshots, product);
            }
            //修改产品包装快照处理
            if (oldPdMap.containsKey(product.getId())) {
                BizPurchaseOrderProductRespVo oldPd = oldPdMap.get(product.getId());
                // 新包装快照id为空,说明删除旧包装了
                if (product.getPackageSnapshotId() == null) {
                    // 新包装不为空，说明有新包装，则生成包装快照
                    if (product.getPdPackageId() != null) {
                        buildPackageSnapshot(purchaseId, pdPackageSnapshots, product);
                    }
                    // 旧产品中包装快照ID不为空，且是快照所属订单，则删除旧包装快照
                    if (oldPd.getPackageSnapshotId() != null && oldPd.getIsSnapshotOrder()) {
                        deletePackageSnapshotIds.add(oldPd.getPackageSnapshotId());
                    }
                } else {
                    BizProductPackageSnapshotReqVo productPackSnapshot = new BizProductPackageSnapshotReqVo();
                    productPackSnapshot.setPdPackageSnapshotId(product.getPackageSnapshotId());
                    productPackSnapshot.setPackageModes(product.getPackageModes());
                    updatePackageEntityList.add(productPackSnapshot);
                }
                // 旧产品中移除当前已处理产品（修改产品），剩余的产品为需要删除的
                oldPdMap.remove(oldPd.getId());
            }
        });
        //被删除产品的包装快照处理
        if (MapUtil.isNotEmpty(oldPdMap)) {
            oldPdMap.forEach((id, oldPd) -> {
                // 包装快照ID不为空，且是快照所属订单，则删除旧包装快照
                if (oldPd.getPackageSnapshotId() != null && oldPd.getIsSnapshotOrder()) {
                    deletePackageSnapshotIds.add(oldPd.getPackageSnapshotId());
                }
            });
        }
        if (CollUtil.isNotEmpty(deletePackageSnapshotIds)) {
            productPackSnapshotService.removeByIds(deletePackageSnapshotIds);
        }
        if (CollUtil.isNotEmpty(pdPackageSnapshots)) {
            productPackSnapshotService.addAndBuildPackageSnapshots(pdPackageSnapshots, orgId);
        }
        if (CollUtil.isNotEmpty(updatePackageEntityList)) {
            productPackSnapshotService.updatePackageSnapshots(updatePackageEntityList);
        }
    }

    /**
     * 根据采购订单id删除相关产品信息（物理删除）
     *
     * @param purchaseIds 采购订单id
     */
    public void deleteByPurchaseId(List<Long> purchaseIds, boolean deleteLabel) {
        LambdaQueryWrapper<BizPurchaseOrderProduct> queryWrapper = new LambdaQueryWrapper<BizPurchaseOrderProduct>()
                .in(BizPurchaseOrderProduct::getPurchaseId, purchaseIds);
        List<BizPurchaseOrderProduct> dbProductList = list(queryWrapper);
        if (CollUtil.isEmpty(dbProductList)) {
            return;
        }
        if (deleteLabel) {
            labelRelationService.deleteByObjIds(dbProductList.stream()
                    .map(BizPurchaseOrderProduct::getId).toList());
        }
        baseMapper.deleteByPurchaseIds(purchaseIds);
    }

    /**
     * 根据采购订单id获取相关产品信息列表
     *
     * @param id     采购订单id
     * @param pageVO 分页参数
     * @return 产品信息列表
     */
    public BaseResult<Page<BizPurchaseOrderProductRespVo>> findProductByOrderId(Long id, PageVO pageVO) {
        Page<BizPurchaseOrderProductRespVo> page = new Page<>(pageVO.getPageNum(), pageVO.getPageSize());
        Page<BizPurchaseOrderProductRespVo> iPage = baseMapper.findProductByOrderId(page, id);
        imgAlbumRelationService.setPdMainImgPathByPdIds(iPage.getRecords(),
                BizPurchaseOrderProductRespVo::getPdId, "pdMainPath");
        bizLabelService.setLabelByObjIds(iPage.getRecords(),
                BizPurchaseOrderProductRespVo::getId, BizLabelTypeEnum.PRODUCT_LABEL.getType(), "labels");
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 根据采购订单id获取相关产品信息列表
     *
     * @param id 采购订单id
     * @return 产品信息列表
     */
    public List<BizPurchaseOrderProductRespVo> findProductByOrderId(Long id) {
        List<BizPurchaseOrderProductRespVo> products = baseMapper.findProductByOrderId(id);
        imgAlbumRelationService.setPdMainImgPathByPdIds(products,
                BizPurchaseOrderProductRespVo::getPdId, "pdMainPath");
        return products;
    }

    /**
     * 历史价查询
     *
     * @param selVo 筛选条件
     * @return 产品历史价列表
     */
    public BaseResult<Page<BizPurchaseProductHistoryRespVo>> findHistoryPrice(BizPurchaseProductHistorySelVo selVo) {
        Page<BizPurchaseProductHistoryRespVo> page = new Page<>(selVo.getPageNum(), selVo.getPageSize());
        Page<BizPurchaseProductHistoryRespVo> iPage = baseMapper.findHistoryPrice(page, selVo);
        return BaseResult.ofSuccess(iPage);
    }

    /**
     * 根据采购订单id列表获取相关产品信息列表
     *
     * @param purchaseIdList 采购订单id列表
     * @return 产品信息列表
     */
    public List<BizPurchaseOrderProduct> findProductByOrderIds(List<Long> purchaseIdList) {
        if (CollUtil.isEmpty(purchaseIdList)) {
            return Collections.emptyList();
        }
        return baseMapper.getPurchaseOrderProducts(purchaseIdList);
    }

    public List<BizPurchaseOrderProduct> selectProductByOrderSkuPdId(List<Long> orderIds, List<Long> pdIds, List<Long> skuPdIds) {
        return baseMapper.selectProductByOrderSkuPdId(orderIds, pdIds, skuPdIds);
    }


    public List<BizPurchaseOrderProduct> listByPurchasePdIds(List<Long> purchasePdIds) {
        if (CollUtil.isEmpty(purchasePdIds)) {
            return new ArrayList<>();
        }
        return baseMapper.listByPurchasePdIds(purchasePdIds);
    }

    /**
     * 按供货计划单统计各 SKU 已入库数量
     *
     * @param supplyPlanId 供货计划单ID
     * @param skuIds       SKU ID集合
     * @return 各 SKU 已入库数量
     */
    public List<BizPurchaseOrderProduct> queryEntryInCountBySupplyPlanId(Long supplyPlanId, Set<Long> skuIds) {
        return baseMapper.queryEntryInCountBySupplyPlanId(supplyPlanId, skuIds);
    }
}
