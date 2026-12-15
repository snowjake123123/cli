package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsOtherOutPositionSel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WmsOtherOutPositionSelMapper extends BaseMapper<WmsOtherOutPositionSel> {
    int insertAll(@Param("positions") List<WmsOtherOutPositionSel> positions);

    List<WmsOtherOutPositionSel> selectByProductIds(@Param("productIds") List<Long> productIds);

    int deleteByProductIds(@Param("productIds") List<Long> productIds);
}
