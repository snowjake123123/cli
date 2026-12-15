package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.wms.entity.WmsOtherInProduct;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WmsOtherInProductMapper extends BaseMapper<WmsOtherInProduct> {
    Integer insertBatch(@Param("products") List<WmsOtherInProduct> products);

    List<WmsOtherInProduct> selectByOrderId(@Param("orderId") Long orderId);

    Page<WmsOtherInProduct> pageByOrderId(Page<WmsOtherInProduct> page,
                                          @Param("orderId") Long orderId);

    WmsOtherInProduct selectProduct(@Param("id") Long id);

    int deleteByOrderId(@Param("orderId") Long orderId);
}
