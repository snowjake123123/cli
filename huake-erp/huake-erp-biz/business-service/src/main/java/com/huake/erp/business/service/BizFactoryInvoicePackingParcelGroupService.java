package com.huake.erp.business.service;


import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizFactoryInvoicePackingParcelGroupMapper;
import com.huake.erp.business.entity.BizFactoryInvoicePackingParcel;
import com.huake.erp.business.entity.BizFactoryInvoicePackingParcelGroup;
import com.huake.erp.business.entity.BizFactoryInvoiceParcelGroupRelation;
import com.huake.erp.business.entity.BizFactoryInvoiceProduct;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 工厂发货单包裹组信息表(BizFactoryInvoicePackingParcelGroup)实体类
 *
 * @author kimi
 * @since 2024-07-02
 **/
@Service
public class BizFactoryInvoicePackingParcelGroupService
        extends ServiceImpl<BizFactoryInvoicePackingParcelGroupMapper, BizFactoryInvoicePackingParcelGroup> {

    @Resource
    private BizFactoryInvoiceParcelGroupRelationService receiptNoticeParcelGroupRelationService;

    @Resource
    private BizFactoryInvoicePackingParcelService factoryInvoicePackingParcelService;

    public void resetParcelGroupAndParcels(List<BizFactoryInvoiceProduct> products,
                                           List<BizFactoryInvoicePackingParcelGroup> packingParcelGroups,
                                           List<BizFactoryInvoicePackingParcel> packingParcels) {
        // 根据产品id列表删除历史包裹组
        List<Long> receiptProductIds = products.stream().map(BizFactoryInvoiceProduct::getReceiptProductId).toList();
        if (CollUtil.isNotEmpty(receiptProductIds)) {
            // 查询产品关联包裹组信息
            List<BizFactoryInvoiceParcelGroupRelation> parcelGroupRelations = receiptNoticeParcelGroupRelationService.getBaseMapper()
                    .selectList(new LambdaQueryWrapper<BizFactoryInvoiceParcelGroupRelation>()
                            .in(BizFactoryInvoiceParcelGroupRelation::getReceiptProductId, receiptProductIds));
            if (CollUtil.isNotEmpty(parcelGroupRelations)) {
                List<Long> delParcelGroupIds = parcelGroupRelations.stream().map(BizFactoryInvoiceParcelGroupRelation::getParcelGroupId).toList();

                // 删除关联信息
                factoryInvoicePackingParcelService.deleteParcelsByGroupIds(delParcelGroupIds);
                // 删除包裹组信息
                baseMapper.delete(new LambdaQueryWrapper<BizFactoryInvoicePackingParcelGroup>()
                        .in(BizFactoryInvoicePackingParcelGroup::getParcelGroupId, delParcelGroupIds));
            }
        }

        saveBatch(packingParcelGroups);
        factoryInvoicePackingParcelService.saveBatch(packingParcels);
    }
}
