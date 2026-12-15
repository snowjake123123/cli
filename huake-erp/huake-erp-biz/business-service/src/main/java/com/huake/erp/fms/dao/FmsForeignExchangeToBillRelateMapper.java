package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsForeignExchangeToBillRelate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * 外汇到账表基础信息表(FmsCollectionClaim)表数据库访问层
 *
 * @author kimi
 * @since 2023-06-01
 */
@Mapper
public interface FmsForeignExchangeToBillRelateMapper extends BaseMapper<FmsForeignExchangeToBillRelate> {

    List<FmsForeignExchangeToBillRelate> listByOrderIds(@Param("orderSet") Set<Long> orderSet);

    List<FmsForeignExchangeToBillRelate> selectAllByIds(@Param("orderIds") List<Long> orderIds);
}
