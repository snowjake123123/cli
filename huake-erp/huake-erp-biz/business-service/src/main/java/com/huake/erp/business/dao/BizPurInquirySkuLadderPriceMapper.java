package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.purchase.BizPurInquirySkuLadderPrice;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface BizPurInquirySkuLadderPriceMapper extends BaseMapper<BizPurInquirySkuLadderPrice> {
    void deleteOldLadderPrice(@Param("purInquiryId") Long purInquiryId, @Param("skuPdIds") List<Long> skuPdIds);
}
