package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.purchase.BizPurInquiryProductSku;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 询价单相关产品持久层
 *
 * @author xiaokang
 * @since 2025-02-17
 */
@Mapper
public interface BizPurInquiryProductSkuMapper extends BaseMapper<BizPurInquiryProductSku> {

    void updateSyncStatus(@Param("purInquiryId") Long purInquiryId,
                          @Param("skuPdId") Long skuPdId,
                          @Param("sync") Boolean isSync);
}
