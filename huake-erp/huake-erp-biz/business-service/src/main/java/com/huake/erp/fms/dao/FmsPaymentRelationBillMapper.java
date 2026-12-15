package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsPaymentRelationBill;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 付款单关联订单持久层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-30
 */
@Mapper
public interface FmsPaymentRelationBillMapper extends BaseMapper<FmsPaymentRelationBill> {
    void insertBatch(@Param("relationBills") List<FmsPaymentRelationBill> relationBills);

    /**
     * 获取关联订单（不是红单的）
     *
     * @param parentOrderIds 关联订单id集合
     * @return {@link List }<{@link FmsPaymentRelationBill }>
     */
    List<FmsPaymentRelationBill> getPaymentRelationBillsByParentId(@Param("parentOrderIds") List<Long> parentOrderIds,
                                                                   @Param("billStatusList") List<Integer> billStatusList);
}
