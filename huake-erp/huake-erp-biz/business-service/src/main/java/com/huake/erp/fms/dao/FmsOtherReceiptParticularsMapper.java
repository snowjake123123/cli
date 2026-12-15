package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsOtherReceiptParticulars;
import com.huake.erp.fms.vo.resp.FmsOtherReceiptParticularsRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-12-25
 */
@Mapper
public interface FmsOtherReceiptParticularsMapper extends BaseMapper<FmsOtherReceiptParticulars> {
    List<FmsOtherReceiptParticularsRespVo> getParticularsForListByReceiptId(@Param("id") Long id);
}
