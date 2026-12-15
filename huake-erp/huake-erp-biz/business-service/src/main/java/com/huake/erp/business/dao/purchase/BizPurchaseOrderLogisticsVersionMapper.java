package com.huake.erp.business.dao.purchase;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.purchase.version.BizPurchaseOrderLogisticsVersion;
import org.apache.ibatis.annotations.Mapper;

/**
 * 历史版本-采购订单相关物流信息 Mapper 接口
 *
 * @author xiaokang
 * @since 2026-02-27
 */
@Mapper
public interface BizPurchaseOrderLogisticsVersionMapper extends BaseMapper<BizPurchaseOrderLogisticsVersion> {

}
