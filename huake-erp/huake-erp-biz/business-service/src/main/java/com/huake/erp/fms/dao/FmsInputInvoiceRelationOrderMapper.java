package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsInputInvoiceRelationOrder;
import com.huake.erp.fms.vo.resp.FmsInputInvoiceRelationOrderAmountResp;
import com.huake.erp.fms.vo.resp.FmsInvoiceStubWriteOffSourceOrderVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 进项发票关联单据(FmsInputInvoiceRelationOrder)表数据库访问层
 *
 * @author jiangzc
 * @since 2023-06-19
 */
@Mapper
public interface FmsInputInvoiceRelationOrderMapper extends BaseMapper<FmsInputInvoiceRelationOrder> {

    List<FmsInputInvoiceRelationOrderAmountResp> selectHistoryOrderAmount(@Param("relationIds") List<Long> relationIds,
                                                                          @Param("orgId") Long orgId);

    List<FmsInputInvoiceRelationOrder> getReceivedRelationOrder(@Param("relationOrderId") Long relationOrderId);

    /**
     * 查询所有进项发票关联订单（跨租户，不过滤tenant_id）
     *
     * @return 所有关联订单列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<FmsInputInvoiceRelationOrder> getRelatedOrdersNoTenant();

    @InterceptorIgnore(tenantLine = "true")
    List<FmsInvoiceStubWriteOffSourceOrderVo> querySourceOrderVo(@Param("ids") List<Long> ids);
}
