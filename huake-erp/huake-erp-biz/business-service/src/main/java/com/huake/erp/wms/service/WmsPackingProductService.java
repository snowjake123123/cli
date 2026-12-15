package com.huake.erp.wms.service;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.wms.dao.WmsPackingProductMapper;
import com.huake.erp.wms.entity.WmsPackingProduct;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


/**
 * 拣配包装单和产品的关联表(WmsPackingProduct)表服务实现类
 *
 * @author jiangzc
 * @since 2023-04-26
 */

@Service
public class WmsPackingProductService extends ServiceImpl<WmsPackingProductMapper, WmsPackingProduct> {

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    @Resource
    private WmsPackingProductSkuService packingProductSkuService;
    @Resource
    private WmsPackingParcelGroupService packingParcelGroupService;

    /**
     * 通过拣配包装单id获取产品信息
     *
     * @param packingId 拣配包装单id
     * @return 产品信息列表
     */
    public List<WmsPackingProduct> getPackingProductInfosWithPdMainPath(Long packingId) {
        List<WmsPackingProduct> products = baseMapper.selectPackingProductsByPackingId(packingId);
        List<Long> pdIds = products.stream().map(WmsPackingProduct::getPdId).distinct().toList();
        if (CollUtil.isNotEmpty(pdIds)) {
            Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
            for (WmsPackingProduct r : products) {
                r.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(r.getPdId(), StringUtils.EMPTY));
            }
        }
        return products;
    }

    public List<WmsPackingProduct> getPackingProductInfos(Long packingId) {
        return baseMapper.selectPackingProductsByPackingId(packingId);
    }


    public WmsPackingProduct getPackingProductsByProductId(Long productId) {
        return baseMapper.selectPackingProductsByProductId(productId);
    }

    public void deleteProductsByPackingIds(List<Long> removePackingIds) {
        List<WmsPackingProduct> wmsPackingProducts = baseMapper.selectPackingProductsByPackingIds(removePackingIds);

        if (CollUtil.isNotEmpty(wmsPackingProducts)) {
            // 删除包裹组信息(包裹信息、关联关系)
            packingParcelGroupService.deleteParcelsByGroups(wmsPackingProducts);

            List<Long> ids = wmsPackingProducts.stream().map(WmsPackingProduct::getPackingProductId).collect(Collectors.toList());
            if (CollUtil.isNotEmpty(ids)) {
                // 删除产品sku信息
                packingProductSkuService.deleteSkuInfoByPackingProductIds(ids);

                // 删除产品信息
                baseMapper.deleteByIds(ids);
            }
        }
    }

    public List<WmsPackingProduct> getPackingProductWithSaleOrderId(Long saleId, Integer saleType) {
        return baseMapper.getPackingProductWithSaleOrderId(saleId, saleType);
    }
}

