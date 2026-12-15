package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsExpenseApplyItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 费用报销申请单明细表(FmsExpenseApplyItem)表数据库访问层
 *
 * @author sunxk
 * @since 2023-06-10
 */
@Mapper
public interface FmsExpenseApplyItemMapper extends BaseMapper<FmsExpenseApplyItem> {

    /**
     * 通过ID查询单条数据
     *
     * @param itemId 主键
     * @return 实例对象
     */
    FmsExpenseApplyItem queryById(Long itemId);


    @InterceptorIgnore(tenantLine = "true")
    List<FmsExpenseApplyItem> selectItemsByApplyIdsNoTenant();

    @InterceptorIgnore(tenantLine = "true")
    void updateBatchNoTenant(@Param("items") List<FmsExpenseApplyItem> items);
}

