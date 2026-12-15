package com.huake.erp.business.service;


import cn.hutool.core.collection.CollUtil;
import com.alibaba.excel.util.StringUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.huake.erp.business.dao.BizFactoryInvoiceProductMapper;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import com.huake.erp.business.enums.BizOrderStatusEnum;
import com.huake.erp.product.service.PdImgAlbumRelationService;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.Map;

/**
 * 工厂发货单产品
 *
 * @author kimi
 * @since 2024-07-02
 **/

@Service
public class BizFactoryInvoiceProductService extends ServiceImpl<BizFactoryInvoiceProductMapper, BizFactoryInvoiceProduct> {


    @Resource
    private PdImgAlbumRelationService pdImgAlbumRelationService;

    public List<BizFactoryInvoiceProduct> getProductByFactoryInvoiceId(Long noticeId) {
        return selectFactoryInvoiceProduct(Lists.newArrayList(noticeId), null);
    }

    public List<BizFactoryInvoiceProduct> getProductByFactoryInvoiceIdWithImgPath(Long noticeId) {
        List<BizFactoryInvoiceProduct> invoiceProducts = getProductByFactoryInvoiceId(noticeId);
        if (CollUtil.isEmpty(invoiceProducts)) {
            return invoiceProducts;
        }
        List<Long> pdIds = invoiceProducts.stream().map(BizFactoryInvoiceProduct::getPdId).toList();
        Map<Long, String> pdImgAlbumRelationMap = pdImgAlbumRelationService.selectPdMainImgPathMap(pdIds);
        for (BizFactoryInvoiceProduct product : invoiceProducts) {
            product.setPdMainPath(pdImgAlbumRelationMap.getOrDefault(product.getPdId(), StringUtils.EMPTY));
        }
        return invoiceProducts;
    }

    public List<BizFactoryInvoiceProduct> selectCompleteFactoryInvoiceProduct(List<Long> noticeIds) {
        return selectFactoryInvoiceProduct(noticeIds, BizOrderStatusEnum.COMPLETED.getValue());
    }


    /**
     * 工厂发货单产品信息
     *
     * @param noticeIds 工厂发货单id列表
     * @param status    订单状态
     * @return 工厂发货单产品信息列表
     */
    public List<BizFactoryInvoiceProduct> selectFactoryInvoiceProduct(List<Long> noticeIds, Integer status) {
        return baseMapper.selectFactoryInvoiceProduct(noticeIds, status);
    }

}
