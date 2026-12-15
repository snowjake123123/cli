package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsExpenseApplyTravel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 差旅报销行程表(FmsExpenseApplyTravel)表数据库访问层
 *
 * @author sunxk
 * @since 2026-05-26
 */
@Mapper
public interface FmsExpenseApplyTravelMapper extends BaseMapper<FmsExpenseApplyTravel> {

    /**
     * 通过ID查询单条数据
     *
     * @param travelId 主键
     * @return 实例对象
     */
    FmsExpenseApplyTravel queryById(Long travelId);

    /**
     * 查询指定行数据
     *
     * @param applyId 查询条件
     * @return 对象列表
     */
    List<FmsExpenseApplyTravel> queryTravelsByApplyId(@Param("applyId") Long applyId);

    /**
     * 批量删除指定行数据
     *
     * @param applyId 删除条件
     */
    void removeBatchByApplyId(@Param("applyId") Long applyId);
}
