package com.huake.erp.business.service;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizFactoryInvoiceParcelRelationMapper;
import com.huake.erp.business.entity.BizFactoryInvoiceParcelGroupRelation;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 工厂发货单包裹信息关联
 *
 * @author kimi
 * @since 2024-07-02
 **/

@Service
public class BizFactoryInvoiceParcelGroupRelationService
        extends ServiceImpl<BizFactoryInvoiceParcelRelationMapper, BizFactoryInvoiceParcelGroupRelation> {
    /**
     * 更新商品与包裹的关联关系
     *
     * @param relationMap 关联关系Map
     * @param products    产品信息列表
     */
    public void resetRelations(
            Map<Long, List<BizFactoryInvoiceParcelGroupRelation>> relationMap,
            List<BizFactoryInvoiceProduct> products) {
        List<BizFactoryInvoiceParcelGroupRelation> relationList = new ArrayList<>();

        //删除商品历史关联信息
        List<Long> receiptProductIds = products.stream()
                .map(BizFactoryInvoiceProduct::getReceiptProductId).toList();
        if (CollUtil.isNotEmpty(receiptProductIds)) {
            baseMapper.delete(new LambdaQueryWrapper<BizFactoryInvoiceParcelGroupRelation>()
                    .in(BizFactoryInvoiceParcelGroupRelation::getReceiptProductId, receiptProductIds));
        }

        //新增数据
        Set<Long> parcelGroupIds = relationMap.keySet();
        for (Long parcelGroupId : parcelGroupIds) {
            List<BizFactoryInvoiceParcelGroupRelation> productParcelRelations = relationMap.get(parcelGroupId);
            for (BizFactoryInvoiceParcelGroupRelation productParcelRelation : productParcelRelations) {
                BizFactoryInvoiceParcelGroupRelation entity = new BizFactoryInvoiceParcelGroupRelation();
                entity.setReceiptProductId(productParcelRelation.getReceiptProductId());
                entity.setParcelGroupId(parcelGroupId);
                entity.setPackingNum(productParcelRelation.getPackingNum());
                relationList.add(entity);
            }
        }
        saveBatch(relationList);
    }
}
