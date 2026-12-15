package com.huake.erp.wms.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.wms.dao.WmsDeclarationDocumentsProductMapper;
import com.huake.erp.wms.entity.WmsDeclarationDocumentsProduct;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author jiangzc
 * @since 2024-12-23
 */
@Service
public class WmsDeclarationDocumentsProductService extends ServiceImpl<WmsDeclarationDocumentsProductMapper,
        WmsDeclarationDocumentsProduct> {


    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    public List<WmsDeclarationDocumentsProduct> getProductsByDocumentIds(List<Long> documentIds, Boolean productMergedStatus) {
        List<WmsDeclarationDocumentsProduct> products = baseMapper.getProductsByDocumentIds(documentIds, productMergedStatus);
        // 填充产品主图
        List<Long> pdIds = products.stream().map(WmsDeclarationDocumentsProduct::getPdId).filter(Objects::nonNull).distinct().toList();
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        for (WmsDeclarationDocumentsProduct product : products) {
            product.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
        }
        return products;
    }

    public void delMergeProducts(Long documentId) {
        remove(new LambdaQueryWrapper<WmsDeclarationDocumentsProduct>()
                .eq(WmsDeclarationDocumentsProduct::getDocumentId, documentId)
                .eq(WmsDeclarationDocumentsProduct::getProductMergedStatus, true));
    }

    public void delOldProducts(Long documentId) {
        remove(new LambdaQueryWrapper<WmsDeclarationDocumentsProduct>()
                .eq(WmsDeclarationDocumentsProduct::getDocumentId, documentId));
    }

    /**
     * 删除报关单证所属产品；调用方传报关单证主键，不能误按销售订单主键删除。
     *
     * @param idList 报关单证主键
     */
    public void delAllProductsWithOrderIds(List<Long> idList) {
        if (idList.isEmpty()) {
            return;
        }
        remove(new LambdaQueryWrapper<WmsDeclarationDocumentsProduct>()
                .in(WmsDeclarationDocumentsProduct::getDocumentId, idList));
    }

    public List<WmsDeclarationDocumentsProduct> getDocumentProductsWithSaleOrderId(Long exportSaleId) {
        return baseMapper.getDocumentProductsWithSaleOrderId(exportSaleId);
    }
}
