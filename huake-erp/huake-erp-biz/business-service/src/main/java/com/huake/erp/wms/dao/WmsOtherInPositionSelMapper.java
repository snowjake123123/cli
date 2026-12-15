package com.huake.erp.wms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.entity.WmsOtherInPositionSel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface WmsOtherInPositionSelMapper extends BaseMapper<WmsOtherInPositionSel> {
    int insertAll(@Param("positions") List<WmsOtherInPositionSel> positions);

    List<WmsOtherInPositionSel> selectByProductIds(@Param("productIds") List<Long> productIds);

    int deleteByProductIds(@Param("productIds") List<Long> productIds);
}
