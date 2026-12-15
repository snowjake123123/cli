package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsPaymentCancelBill;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 已确认发票信息(FmsConfirmedInvoiceInfo)数据库访问层
 *
 * @author jiangzc
 * @since 2023-12-09
 */
@Mapper
public interface FmsPaymentCancelBillMapper extends BaseMapper<FmsPaymentCancelBill> {

    void insertBatch(@Param("cancelBills") List<FmsPaymentCancelBill> cancelBills);
}
