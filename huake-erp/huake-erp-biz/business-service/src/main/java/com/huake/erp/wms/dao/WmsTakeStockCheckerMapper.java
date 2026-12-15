package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsInventoryCheckerRelation;
import org.apache.ibatis.annotations.Mapper;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-04
 */
@Mapper
public interface WmsTakeStockCheckerMapper extends BaseMapper<WmsInventoryCheckerRelation> {
}
