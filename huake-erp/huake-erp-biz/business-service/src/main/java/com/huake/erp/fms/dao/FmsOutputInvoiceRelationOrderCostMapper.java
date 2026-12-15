package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsOutputInvoiceRelationOrderCost;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 销项发票关联单据费用信息(FmsOutputInvoiceRelationOrderCost)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-06-15
 */
@Mapper
public interface FmsOutputInvoiceRelationOrderCostMapper extends BaseMapper<FmsOutputInvoiceRelationOrderCost> {

    void physicalDelCosts(@Param("invoiceId") Long invoiceId,
                          @Param("invoiceType")Integer invoiceType);
}
