package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizPurchaseOrderExpense;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-14
 */
@Mapper
public interface BizPurchaseOrderExpenseMapper extends BaseMapper<BizPurchaseOrderExpense> {
    /**
     * 根据采购订单id删除相关费用信息(物理删除)
     *
     * @param id 采购订单id
     */
    void deleteByPurchaseId(@Param("id") Long id);
}
