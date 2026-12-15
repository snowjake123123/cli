package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsInvoiceStubDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 发票存根内容明细表(FmsInvoiceStubDetail)数据库访问层
 *
 * @author kimi
 * @since 2026-06-11
 */
@Mapper
public interface FmsInvoiceStubDetailMapper extends BaseMapper<FmsInvoiceStubDetail> {

    /**
     * 根据存根ID查询明细列表
     *
     * @param invoiceStubId 存根ID
     * @return 明细列表
     */
    List<FmsInvoiceStubDetail> listByStubId(@Param("invoiceStubId") Long invoiceStubId);

    /**
     * 根据存根ID批量删除明细
     *
     * @param invoiceStubIds 存根ID列表
     * @return 影响行数
     */
    int deleteByStubIds(@Param("invoiceStubIds") List<Long> invoiceStubIds);

}
