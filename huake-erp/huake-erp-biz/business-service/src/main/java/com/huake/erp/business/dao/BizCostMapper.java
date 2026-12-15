package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizCost;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 费用信息关联表(BizCost)表数据库访问层
 *
 * @author sunxk
 * @since 2023-05-04
 */
@Mapper
public interface BizCostMapper extends BaseMapper<BizCost> {


    /**
     * 查询单据费用列表信息
     *
     * @param billId   单据id
     * @param billType 单据类型
     * @return 对象列表
     */
    List<BizCost> getList(@Param("billId") Long billId, @Param("billType") Integer billType);

    /**
     * 批量更新费用本位币金额
     *
     * @param costList 费用列表
     */
    void updateBaseCurrencyCostAmountBatch(@Param("costList") List<BizCost> costList);

}

