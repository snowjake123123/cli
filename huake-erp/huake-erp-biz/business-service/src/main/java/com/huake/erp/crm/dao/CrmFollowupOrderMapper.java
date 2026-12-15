package com.huake.erp.crm.dao;

import com.huake.erp.crm.entity.CrmFollowupAction;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 销售订单当前提交事实查询。
 *
 * @author 杨海生
 * @since 2026-10-29
 */
@Mapper
public interface CrmFollowupOrderMapper {

    /**
     * 查询当前订单身份及有效提交时间，不以异步执行时间作为提交时间。
     *
     * @param orderId 订单
     * @param sourceType 订单类型
     * @return 原订单事实；失效订单的生效时间为空
     */
    CrmFollowupAction selectOrder(@Param("orderId") Long orderId, @Param("sourceType") Integer sourceType);

    /**
     * 锁定客户并读取当前成交状态，以便在状态改变前捕获原期限。
     *
     * @param order 带有客户及组织归属的订单
     * @return 客户当前成交状态
     */
    String lockDealStatus(@Param("order") CrmFollowupAction order);
}
