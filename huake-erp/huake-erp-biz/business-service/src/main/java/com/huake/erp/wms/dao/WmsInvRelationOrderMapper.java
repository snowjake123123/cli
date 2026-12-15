package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsInvRelationOrder;
import org.apache.ibatis.annotations.Mapper;

/**
 * 库存-关联订单(WmsInvRelationOrder)表数据库访问层
 *
 * @author wangkai
 * @since 2023-09-14
 */
@Mapper
public interface WmsInvRelationOrderMapper extends BaseMapper<WmsInvRelationOrder> {
}

