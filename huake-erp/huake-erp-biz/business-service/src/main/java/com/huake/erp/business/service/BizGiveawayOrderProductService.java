package com.huake.erp.business.service;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizGiveawayOrderProductMapper;
import com.huake.erp.business.entity.BizDomesticOrderProduct;
import com.huake.erp.business.entity.BizGiveawayOrderProduct;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import com.huake.erp.wms.service.inv.WmsInvRemoteQueryService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;


/**
 * 赠品订单产品信息服务实现类
 *
 * @author jiangzc
 * @since 2023-09-18
 */

@Service
public class BizGiveawayOrderProductService extends ServiceImpl<BizGiveawayOrderProductMapper, BizGiveawayOrderProduct> {

    @Resource
    private WmsInvRemoteQueryService wmsInvRemoteQueryService;

    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    public void addProductsWithOrder(List<BizGiveawayOrderProduct> orderProducts, long orderId) {
        if (CollUtil.isNotEmpty(orderProducts)) {
            for (BizGiveawayOrderProduct orderProduct : orderProducts) {
                orderProduct.setOrderId(orderId);
            }
            saveBatch(orderProducts);
        }
    }

    /**
     * 根据赠品订单查看产品信息
     *
     * @param orderId 赠品订单id
     * @param page    分页
     * @return 产品信息列表
     */
    public Page<BizGiveawayOrderProduct> findProducts(Long orderId, Page<BizDomesticOrderProduct> page) {
        Page<BizGiveawayOrderProduct> productPage = baseMapper.findProducts(orderId, page);
        List<BizGiveawayOrderProduct> records = productPage.getRecords();
        pdImgAlbumRelationService.setPdMainImgPathByPdIds(records, BizGiveawayOrderProduct::getPdId, "filePath");
        // TODO: 2024/9/9 干掉？
        setAvailableStock(records);
        productPage.setRecords(records);
        return productPage;
    }

    private void setAvailableStock(List<BizGiveawayOrderProduct> records) {
        if (CollUtil.isNotEmpty(records)) {
            pdImgAlbumRelationService.setPdMainImgPathByPdIds(records, BizGiveawayOrderProduct::getPdId, "filePath");
            List<Long> pdIds = records.stream().map(BizGiveawayOrderProduct::getPdId).toList();
            Map<Long, BigDecimal> longBigDecimalMap = wmsInvRemoteQueryService.queryPdInventoryMap(pdIds, null);
            for (BizGiveawayOrderProduct product : records) {
                product.setAvailableStock(longBigDecimalMap.getOrDefault(product.getPdId(), BigDecimal.ZERO));
            }
        }
    }

    public List<BizGiveawayOrderProduct> getProductsByOrderId(Long orderId) {
        List<BizGiveawayOrderProduct> products = baseMapper.selectList(new LambdaQueryWrapper<BizGiveawayOrderProduct>()
                .eq(BizGiveawayOrderProduct::getOrderId, orderId));
        // TODO: 2024/9/9 干掉？
        setAvailableStock(products);
        return products;
    }

    public void delProductsWithOrderIds(List<Long> ids) {
        baseMapper.delete(new LambdaQueryWrapper<BizGiveawayOrderProduct>()
                .in(BizGiveawayOrderProduct::getOrderId, ids));
    }
}
