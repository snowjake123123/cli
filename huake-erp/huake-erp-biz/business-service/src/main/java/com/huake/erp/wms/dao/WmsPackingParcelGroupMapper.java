package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsPackingParcelGroup;
import org.apache.ibatis.annotations.Mapper;

/**
 * 拣配包装单包裹信息表(BizFactoryInvoicePackingParcel)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-05-05
 */
@Mapper
public interface WmsPackingParcelGroupMapper extends BaseMapper<WmsPackingParcelGroup> {

}
