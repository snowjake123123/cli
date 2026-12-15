package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsPackingParcelGroupRelation;
import org.apache.ibatis.annotations.Mapper;

/**
 * 拣配包装单产品与包裹关联表(WmsPackingParcelRelation)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-05-05
 */
@Mapper
public interface WmsPackingParcelGroupRelationMapper extends BaseMapper<WmsPackingParcelGroupRelation> {

}
