package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsOtherOutProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WmsOtherOutProductMapper extends BaseMapper<WmsOtherOutProduct> {
    Integer insertBatch(@Param("products") List<WmsOtherOutProduct> products);

    List<WmsOtherOutProduct> selectByOrderId(@Param("orderId") Long orderId);

    WmsOtherOutProduct selectProduct(@Param("id") Long id);

    int deleteByOrderId(@Param("orderId") Long orderId);
}
