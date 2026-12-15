package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsInvoicingOrder;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 开票申请单关联订单 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-06-12
 */
@Mapper
public interface FmsInvoicingOrderMapper extends BaseMapper<FmsInvoicingOrder> {

    List<FmsInvoicingOrder> getFmsInvoicingOrdersByDomesticOrderId(@Param("orderId") Long orderId);
}
