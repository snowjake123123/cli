package com.huake.erp.business.service;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizSaleInquiryProductPricingMapper;
import com.huake.erp.business.entity.BizSaleInquiryProductPricing;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @author jiangzc
 * @since 2024-08-07
 */

@Service
public class BizSaleInquiryProductPricingService extends ServiceImpl<BizSaleInquiryProductPricingMapper, BizSaleInquiryProductPricing> {

    @Transactional(rollbackFor = Exception.class)
    public void insertInquiryProductPricingBatch(Long inquiryId, List<BizSaleInquiryProductPricing> productPricingList) {
        for (BizSaleInquiryProductPricing bizSaleInquiryProductPricing : productPricingList) {
            bizSaleInquiryProductPricing.setInquiryId(inquiryId);
        }
        saveBatch(productPricingList);
    }

    public void batchDeleteBySheetIds(List<Long> ids) {
        baseMapper.delete(new LambdaQueryWrapper<BizSaleInquiryProductPricing>()
                .in(BizSaleInquiryProductPricing::getInquiryId, ids));
    }
}
