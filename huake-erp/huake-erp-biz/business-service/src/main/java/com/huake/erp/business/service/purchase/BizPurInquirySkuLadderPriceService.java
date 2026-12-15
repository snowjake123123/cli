package com.huake.erp.business.service.purchase;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.business.dao.BizPurInquirySkuLadderPriceMapper;
import com.huake.erp.business.entity.purchase.BizPurInquirySkuLadderPrice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 采购询价单阶梯报价信息服务层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-07-15
 */
@Service
public class BizPurInquirySkuLadderPriceService extends ServiceImpl<BizPurInquirySkuLadderPriceMapper, BizPurInquirySkuLadderPrice> {

    @Transactional(rollbackFor = Exception.class)
    public void deleteOldLadderPrice(Long purInquiryId, List<Long> skuPdIds) {
        baseMapper.deleteOldLadderPrice(purInquiryId, skuPdIds);
    }

    public List<BizPurInquirySkuLadderPrice> getLadderPrices(List<Long> purInquiryIds, List<Long> skuPdIds) {
        return baseMapper.selectList(new LambdaQueryWrapper<BizPurInquirySkuLadderPrice>()
                .in(BizPurInquirySkuLadderPrice::getPurInquiryId, purInquiryIds)
                .in(BizPurInquirySkuLadderPrice::getSkuPdId, skuPdIds));
    }
}
