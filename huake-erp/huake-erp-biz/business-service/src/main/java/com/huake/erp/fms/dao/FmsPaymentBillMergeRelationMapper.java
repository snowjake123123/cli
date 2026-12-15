package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsPaymentBillBase;
import com.huake.erp.fms.entity.FmsPaymentBillMergeRelation;
import com.huake.erp.fms.vo.redflush.FmsPaymentSubOrderVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-31
 */
@Mapper
public interface FmsPaymentBillMergeRelationMapper extends BaseMapper<FmsPaymentBillMergeRelation> {
    /**
     * 根据合并付款单ID查询子单列表
     *
     * @param paymentBillId 合并付款单ID
     * @return 子单列表
     */
    List<FmsPaymentSubOrderVO> getSubOrderListByPaymentId(@Param("paymentBillId") Long paymentBillId);

    FmsPaymentBillBase queryMasterOrder(@Param("subBillId") Long subBillId);
}
