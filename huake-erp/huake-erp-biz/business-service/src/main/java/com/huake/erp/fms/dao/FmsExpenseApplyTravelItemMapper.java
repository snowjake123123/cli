package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsExpenseApplyTravelItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 差旅费用报销申请单明细表(FmsExpenseApplyTravelItem)表数据库访问层
 *
 * @author sunxk
 * @since 2023-06-10
 */
@Mapper
public interface FmsExpenseApplyTravelItemMapper extends BaseMapper<FmsExpenseApplyTravelItem> {

    /**
     * 通过ID查询单条数据
     *
     * @param itemId 主键
     * @return 实例对象
     */
    FmsExpenseApplyTravelItem queryById(Long itemId);


    /**
     * 查询分页数据
     *
     * @param fmsExpenseApplyTravelItem 查询条件
     * @return 对象列表
     */
    List<FmsExpenseApplyTravelItem> getList(FmsExpenseApplyTravelItem fmsExpenseApplyTravelItem);

    /**
     * 根据行程ID批量查询费用明细
     *
     * @param travelIds 行程ID列表
     * @return 费用明细列表
     */
    List<FmsExpenseApplyTravelItem> queryItemsByTravelId(@Param("list") List<Long> travelIds);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsExpenseApplyTravelItem> selectAllExpenseItemNoTenant(@Param("applyIds") List<Long> applyIds);

    List<FmsExpenseApplyTravelItem> queryItemsByApplyId(@Param("applyId")  Long applyId);
    List<FmsExpenseApplyTravelItem> queryItemsByApplyIds(@Param("applyIds")  List<Long> applyIds);
}

