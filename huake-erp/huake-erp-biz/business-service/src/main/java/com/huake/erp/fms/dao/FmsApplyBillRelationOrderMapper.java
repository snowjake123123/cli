package com.huake.erp.fms.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.fms.entity.FmsApplyBillRelationOrder;
import com.huake.erp.model.base.vo.DownListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 付款申请单关联订单信息持久层
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-05-26
 */
@Mapper
public interface FmsApplyBillRelationOrderMapper extends BaseMapper<FmsApplyBillRelationOrder> {

    /**
     * 根据关联订单ids查询关联订单已付款的申请总金额
     *
     * @param relationIds 关联订单ids
     * @return 关联订单已付款的申请总金额
     */
    List<FmsApplyBillRelationOrder> listTotalApplyAmountByRelationIds(@Param("relationIds") List<Long> relationIds,
                                                                      @Param("relationBillType") Integer relationBillType);

    /**
     * 根据付款申请单id删除所有关联订单及费用信息
     *
     * @param ids 付款申请单id
     */
    void deleteByApplyBillIds(@Param("ids") List<Long> ids);

    /**
     * 根据付款申请单id查询所关联订单信息和费用信息
     *
     * @param id    付款申请单id
     * @param orgId 组织id
     * @return 关联订单信息集合
     */
    List<FmsApplyBillRelationOrder> listApplyRelationBillByBillId(@Param("id") Long id, @Param("orgId") Long orgId);
    List<FmsApplyBillRelationOrder> listApplyRelationBillByBillIds(@Param("ids") List<Long> ids, @Param("orgId") Long orgId);

    /**
     * 根据退款申请单id查询所关联订单信息和收款金额
     *
     * @param id    退款申请单id
     * @param orgId 组织id
     * @return 关联订单信息和收款金额
     */
    List<FmsApplyBillRelationOrder> listRefundApplyRelationBillByBillId(@Param("id") Long id,
                                                                        @Param("orgId") Long orgId);

    /**
     * 获取销售订单退款总额
     *
     * @param ids 销售订单id集合
     * @return 销售订单退款总额
     */
    List<DownListVo> getSalesOrderRefundAmount(@Param("ids") List<Long> ids);

    List<FmsApplyBillRelationOrder> getFmsApplyRelationBills(@Param("relationIds") List<Long> relationIds,
                                                             @Param("orderIds") List<Long> orderIds);

    void deleteByIds(@Param("ids") List<Long> ids);

    List<Integer> getSourceBillTypeByApplyBillId(@Param("billId") Long billId);


    List<FmsApplyBillRelationOrder> getCompletedFmsApplyRelationBills(@Param("relationIds") List<Long> relationIds,
                                                                      @Param("orderIds") List<Long> orderIds);

    @InterceptorIgnore(tenantLine = "true")
    List<FmsApplyBillRelationOrder> selectRelationOrderNoTenant();

    @InterceptorIgnore(tenantLine = "true")
    void updateBatchNoTenant(@Param("items") List<FmsApplyBillRelationOrder> items);
}
