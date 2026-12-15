package com.huake.erp.business.service.purchase;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizPurInquiryProductSkuMapper;
import com.huake.erp.business.dao.BizPurInquiryProductSpuMapper;
import com.huake.erp.business.entity.BizSaleInquiryProduct;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSku;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSpu;
import com.huake.erp.business.entity.purchase.BizPurInquirySheet;
import com.huake.erp.business.entity.purchase.BizPurInquirySkuLadderPrice;
import com.huake.erp.business.entity.sale.VerifySameProduct;
import com.huake.erp.business.service.BizSaleInquiryProductService;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.file.service.SysFileService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.system.vo.req.BizFileReq;
import com.huake.erp.model.system.vo.resp.BizFileResp;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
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
 * 询价单相关产品业务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-13
 */
@Service
public class BizPurInquiryProductService extends ServiceImpl<BizPurInquiryProductSpuMapper, BizPurInquiryProductSpu> {

    @Resource
    private BizPurInquiryProductService purInquiryProductService;
    @Resource
    private BizPurInquirySheetService purInquirySheetService;
    @Resource
    private BizPurInquiryProductSkuMapper purInquiryProductSkuMapper;
    @Resource
    private BizPurInquirySkuLadderPriceService purInquirySkuLadderPriceService;
    @Resource
    private SysFileService sysFileService;
    @Resource
    private PdImgAlbumRelationService imgAlbumRelationService;
    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;
    @Resource
    private BizSaleInquiryProductService bizSaleInquiryProductService;
    @Resource
    private IFileRelatedSearchService iFileRelatedSearchService;


    /**
     * 批量添加询价单产品信息
     *
     * @param productList 产品id集合
     */
    @Transactional(rollbackFor = Exception.class)
    public List<BizPurInquiryProductSku> insertInquiryProductBatch(BizPurInquirySheet purInquirySheet,
                                                                   List<BizPurInquiryProductSpu> productList,
                                                                   Boolean isNewAdd) {
        if (CollUtil.isEmpty(productList)) {
            return new ArrayList<>();
        }

        List<BizPurInquirySkuLadderPrice> addLadderPriceList = new ArrayList<>();
        List<BizPurInquiryProductSku> saveSkus = new ArrayList<>();
        List<BizPurInquiryProductSku> updateSkus = new ArrayList<>();
        List<BizFileReq> fileReqList = new ArrayList<>();
        List<BizSaleInquiryProduct> updateTempFile = new ArrayList<>();

        Long inquiryId = purInquirySheet.getInquiryId();

        for (BizPurInquiryProductSpu product : productList) {
            long productId = IdWorker.getId();
            if (Objects.isNull(product.getId())) {
                product.setId(productId);
            } else {
                productId = product.getId();
            }
            product.setInquiryId(inquiryId);
            product.setTenantId(purInquirySheet.getTenantId());
            if (CollUtil.isNotEmpty(product.getPdSkuList())) {
                for (BizPurInquiryProductSku productSku : product.getPdSkuList()) {
                    if (Objects.isNull(productSku.getId())) {
                        productSku.setId(IdWorker.getId());
                        productSku.setInquiryId(inquiryId);
                        productSku.setSpuId(productId);
                        productSku.setTenantId(product.getTenantId());
                        saveSkus.add(productSku);
                    } else {
                        updateSkus.add(productSku);
                    }

                    if (Boolean.TRUE.equals(isNewAdd) && CollUtil.isNotEmpty(productSku.getLadderPriceList())) {
                        List<BizPurInquirySkuLadderPrice> ladderPriceList = productSku.getLadderPriceList();
                        for (BizPurInquirySkuLadderPrice price : ladderPriceList) {
                            price.setPurInquiryId(inquiryId);
                            price.setSkuPdId(productSku.getSkuPdId());
                            price.setTenantId(productSku.getTenantId());
                            addLadderPriceList.add(price);
                        }
                    }
                }
            }
            if (Objects.isNull(product.getPdId()) && Objects.nonNull(product.getFileReq())) {
                BizFileReq fileReq = product.getFileReq();
                long tempFileObjId = IdWorker.getId();
                if (Objects.isNull(product.getSaleInquiryProductId())) {
                    // 新增的采购询价单产品
                    fileReq.setObjId(tempFileObjId);
                    product.setTempFileObjId(tempFileObjId);
                } else {
                    // 生成过来的采购询价单产品
                    if (Objects.isNull(product.getTempFileObjId())) {
                        fileReq.setObjId(tempFileObjId);
                        product.setTempFileObjId(tempFileObjId);
                        BizSaleInquiryProduct saleInquiryProduct = new BizSaleInquiryProduct();
                        saleInquiryProduct.setId(product.getSaleInquiryProductId());
                        saleInquiryProduct.setTempFileObjId(tempFileObjId);
                        updateTempFile.add(saleInquiryProduct);
                    } else {
                        fileReq.setObjId(product.getTempFileObjId());
                    }
                }
                fileReqList.add(fileReq);
            }
        }
        purInquiryProductService.saveOrUpdateBatch(productList);
        if (CollUtil.isNotEmpty(saveSkus)) {
            baseMapper.saveSkuBatch(saveSkus);
        }
        if (CollUtil.isNotEmpty(updateSkus)) {
            baseMapper.updateSkuBatch(updateSkus);
        }
        if (CollUtil.isNotEmpty(addLadderPriceList)) {
            purInquirySkuLadderPriceService.saveBatch(addLadderPriceList);
        }
        if (CollUtil.isNotEmpty(fileReqList)) {
            sysFileService.updateFileRelated(fileReqList);
        }
        if (CollUtil.isNotEmpty(updateTempFile)) {
            bizSaleInquiryProductService.updateTempFileObjId(updateTempFile);
        }
        saveSkus.addAll(updateSkus);
        return saveSkus;
    }

    /**
     * 根据询价单id删除相关产品信息
     *
     * @param spuIds 产品spuids
     * @param skuIds 产品skuid集合
     */
    public void deleteBySpuIds(List<Long> spuIds, List<Long> skuIds) {
        if (CollUtil.isNotEmpty(spuIds)) {
            baseMapper.deleteProductSpuByIds(spuIds);
        }
        if (CollUtil.isNotEmpty(skuIds)) {
            baseMapper.deleteProductSkuBySkuIds(skuIds);
        }
    }

    public void deleteBySheetIds(List<Long> ids) {
        if (CollUtil.isEmpty(ids)) {
            return;
        }
        baseMapper.delete(new LambdaQueryWrapper<BizPurInquiryProductSpu>().in(BizPurInquiryProductSpu::getInquiryId, ids));
        purInquiryProductSkuMapper.delete(new LambdaQueryWrapper<BizPurInquiryProductSku>().in(BizPurInquiryProductSku::getInquiryId, ids));
    }


    /**
     * 获取询价产品信息
     *
     * @param inquiryId 询价单ID
     * @return #{@link BizPurInquiryProductSpu}
     */
    public List<BizPurInquiryProductSpu> getInquiryProductList(Long inquiryId) {
        List<BizPurInquiryProductSpu> inquiryProductSpus = baseMapper.selectList(new LambdaQueryWrapper<BizPurInquiryProductSpu>()
                .eq(BizPurInquiryProductSpu::getInquiryId, inquiryId));
        if (CollUtil.isEmpty(inquiryProductSpus)) {
            return new ArrayList<>();
        }

        // 获取产品缩略图
        List<Long> pdIds = inquiryProductSpus.stream().map(BizPurInquiryProductSpu::getPdId).filter(Objects::nonNull).toList();
        Map<Long, String> longStringMap = imgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        // 获取未建档的产品图片
        List<Long> tempFileObjIds = inquiryProductSpus.stream().map(BizPurInquiryProductSpu::getTempFileObjId).filter(Objects::nonNull).toList();
        BizPurInquirySheet purInquirySheet = purInquirySheetService.getById(inquiryId);
        List<BizFileResp> bizFileResps;
        if (BizSourceBillTypeEnum.NONE.getValue().equals(purInquirySheet.getSource())) {
            // 新增的采购询价单
            bizFileResps = fileRelatedSearchService.queryFileRespByObj(tempFileObjIds,
                    FileObjTypeEnum.PURCHASE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType());
        } else {
            bizFileResps = fileRelatedSearchService.queryFileRespByObj(tempFileObjIds,
                    FileObjTypeEnum.SALE_INQUIRY_ORDER_NOT_FILED_PRODUCT_IMAGE.getObjType());
        }

        Map<Long, BizFileResp> fileRespMap = bizFileResps.stream()
                .collect(Collectors.toMap(BizFileResp::getObjId, Function.identity(), (v1, v2) -> v1));
        // 产品sku信息
        List<Long> spuIds = inquiryProductSpus.stream().map(BizPurInquiryProductSpu::getId).collect(Collectors.toList());
        List<BizPurInquiryProductSku> productSkus = baseMapper.selectPdList(spuIds, inquiryId);
        Map<Long, List<BizPurInquiryProductSku>> listMap = productSkus.stream().collect(Collectors.groupingBy(BizPurInquiryProductSku::getSpuId));

        // 查询sku附件信息
        List<Long> supplierIds = productSkus.stream().filter(i -> Objects.nonNull(i.getSupplierId()))
                .map(i -> Long.valueOf(i.getSupplierId())).toList();
        List<BizFileResp> skuFiles = iFileRelatedSearchService.queryFileRespByObj(supplierIds, 3);
        Map<Long, List<BizFileResp>> skuFileMap = skuFiles.stream().collect(Collectors.groupingBy(BizFileResp::getObjId));

        // 以采购询价单ID为key分组询价产品的阶梯报价信息
        List<Long> skuPdIds = productSkus.stream().map(BizPurInquiryProductSku::getSkuPdId).filter(Objects::nonNull).toList();
        Map<String, List<BizPurInquirySkuLadderPrice>> skuLadderPricesMap = new HashMap<>();
        if (CollUtil.isNotEmpty(skuPdIds)) {
            List<BizPurInquirySkuLadderPrice> skuLadderPrices = purInquirySkuLadderPriceService.getLadderPrices(Collections.singletonList(inquiryId), skuPdIds);
            skuLadderPricesMap = skuLadderPrices.stream()
                    .collect(Collectors.groupingBy(s -> s.getPurInquiryId() + ":" + s.getSkuPdId()));
        }

        for (BizPurInquiryProductSpu productSpu : inquiryProductSpus) {
            List<BizPurInquiryProductSku> skus = listMap.get(productSpu.getId());
            if (CollUtil.isNotEmpty(skus)) {
                for (BizPurInquiryProductSku i : skus) {
                    if (Objects.nonNull(i.getSupplierId()) && skuFileMap.containsKey(Long.valueOf(i.getSupplierId()))) {
                        i.setIsExistFile(Boolean.TRUE);
                    }
                    String ladderPriceKey = i.getInquiryId() + ":" + i.getSkuPdId();
                    if (Objects.nonNull(i.getSkuPdId()) && skuLadderPricesMap.containsKey(ladderPriceKey)) {
                        List<BizPurInquirySkuLadderPrice> bizPurInquirySkuLadderPrices = skuLadderPricesMap.get(ladderPriceKey);
                        i.setLadderPriceList(bizPurInquirySkuLadderPrices);
                    }
                }
                productSpu.setPdSkuList(skus);
            }
            if (Objects.nonNull(productSpu.getPdId()) && longStringMap.containsKey(productSpu.getPdId())) {
                productSpu.setFilePath(longStringMap.get(productSpu.getPdId()));
            }
            if (Objects.nonNull(productSpu.getTempFileObjId()) && fileRespMap.containsKey(productSpu.getTempFileObjId())) {
                productSpu.setFilePath(fileRespMap.get(productSpu.getTempFileObjId()).getFilePath());
            }
        }

        return inquiryProductSpus;
    }

    /**
     * 根据采购询价单ID获取需要同步的sku产品信息
     *
     * @param purInquiryIds 采购询价单ID
     * @return #{@link BizPurInquiryProductSku}
     */
    public List<BizPurInquiryProductSku> getInquiryProductSkuList(Set<Long> purInquiryIds) {
        return purInquiryProductSkuMapper.selectList(new LambdaQueryWrapper<BizPurInquiryProductSku>()
                .in(BizPurInquiryProductSku::getInquiryId, purInquiryIds)
                .eq(BizPurInquiryProductSku::getIsSync, true));
    }

    public void updateSyncStatus(Long purInquiryId, Long skuPdId, Boolean isSync) {
        purInquiryProductSkuMapper.updateSyncStatus(purInquiryId, skuPdId, isSync);
    }

    public List<BizPurInquiryProductSpu> listByPurInquiryIds(List<Long> ids) {
        return list(new LambdaQueryWrapper<BizPurInquiryProductSpu>().in(BizPurInquiryProductSpu::getInquiryId, ids));
    }

    /**
     * 销售询价单的询价产品删除之后，将对应采购询价单的产品中销售询价单产品主键字段置空
     *
     * @param saleInquiryId    销售询价单ID
     * @param deleteProductIds 删除的询价产品ID
     */
    public void updateDeleteSaleInquiryProductIds(Long saleInquiryId, List<Long> deleteProductIds) {
        update(new LambdaUpdateWrapper<BizPurInquiryProductSpu>()
                .set(BizPurInquiryProductSpu::getSaleInquiryProductId, null)
                .eq(BizPurInquiryProductSpu::getSaleInquiryId, saleInquiryId)
                .in(BizPurInquiryProductSpu::getSaleInquiryProductId, deleteProductIds));
    }

    /**
     * 根据销售询价单ID和产品信息获取在采购询价单中的相似产品信息
     *
     * @param saleInquiryId 销售询价单ID
     * @param sameProducts  相似产品信息
     * @return 产品信息
     */
    public List<BizPurInquiryProductSpu> queryAllBySameProductAndSaleInquiryId(Long saleInquiryId,
                                                                               List<VerifySameProduct> sameProducts) {
        return baseMapper.queryAllBySameProductAndSaleInquiryId(saleInquiryId, sameProducts);
    }

    public List<BizPurInquiryProductSpu> queryAllBySamePdIdsAndSaleInquiryId(Long id, List<Long> samePdIds) {
        return baseMapper.queryAllBySamePdIdsAndSaleInquiryId(id, samePdIds);
    }

    public List<BizPurInquiryProductSpu> queryAllBySaleInquiryId(Long id) {
        return baseMapper.queryAllBySaleInquiryId(id);
    }

    public List<BizPurInquiryProductSpu> queryAllBySaleInquiryPdIdsAndSaleInquiryId(List<Long> saleInquiryProductIds, Long id) {
        return baseMapper.queryAllBySaleInquiryPdIdsAndSaleInquiryId(saleInquiryProductIds, id);
    }

    public List<BizPurInquiryProductSpu> listByPurInquiryProductSpuIds(List<Long> purInquiryProductIds) {
        return baseMapper.listByPurInquiryProductSpuIds(purInquiryProductIds);
    }

    public List<BizPurInquiryProductSku> listSkuBySpuIds(List<Long> purInquiryProductSpuIds) {
        return baseMapper.listSkuBySpuIds(purInquiryProductSpuIds);
    }

    public void deleteInquiryProductSkuBatch(List<Long> deleteSkuIds) {
        baseMapper.deleteInquiryProductSkuBatch(deleteSkuIds);
    }

    public List<BizPurInquiryProductSku> selectInquiryProductSkuInfo(List<Long> deletePurInquiryProductSkuIds) {
        return baseMapper.selectInquiryProductSkuInfo(deletePurInquiryProductSkuIds);
    }
}
