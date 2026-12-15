package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsSettlementRelateOrders;
import org.apache.ibatis.annotations.Mapper;

/**
 * 物流结算表-关联订单（出库单/快递运输单/入库单的运输方案）(WmsSettlementRelateOrders) 数据库访问层
 *
 * @author wangkai
 * @since 2023-05-25
 */
@Mapper
public interface WmsSettlementRelateOrdersMapper extends BaseMapper<WmsSettlementRelateOrders> {

}

