package com.huake.erp.business.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.business.entity.BizPurchaseOrderPayment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-03-14
 */
@Mapper
public interface BizPurchaseOrderPaymentMapper extends BaseMapper<BizPurchaseOrderPayment> {

    /**
     * 根据采购订单id删除相关付款信息
     *
     * @param purchaseIdList 采购订单id
     * @return 影响行数
     */
    int deleteByPurchaseId(@Param("purchaseIdList") List<Long> purchaseIdList);

}
