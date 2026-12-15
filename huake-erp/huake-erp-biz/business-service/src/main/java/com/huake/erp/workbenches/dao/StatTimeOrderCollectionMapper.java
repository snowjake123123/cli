package com.huake.erp.workbenches.dao;

import cn.hutool.core.date.DateTime;
import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.fms.vo.req.FmsCollectionClaimReqVo;
import com.huake.erp.model.base.vo.DeptIdName;
import com.huake.erp.user.annotation.DataScope;
import com.huake.erp.user.vo.resp.SysUserListVo;
import com.huake.erp.workbenches.entity.StatTimeOrderCollection;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.Date;
import java.util.List;

/**
 * 实时收款信息表 Mapper 接口
 *
 * @author heyangyang
 * @since 2023-07-13
 */
@Mapper
public interface StatTimeOrderCollectionMapper extends BaseMapper<StatTimeOrderCollection> {

    /**
     * list 条件查询
     * @param request
     * @return
     */
    @DataScope(tableAlias = "stat_time_order_collection", tableColumn = "user_id")
    List<StatTimeOrderCollection> list(@Param("condition") FmsCollectionClaimReqVo request);

    /**
     * 条件获取结汇总金额
     * @param request
     * @return
     */
    @DataScope(tableAlias = "stat_time_order_collection", tableColumn = "user_id")
    BigDecimal totalArrivalAmount(@Param("condition") FmsCollectionClaimReqVo request);

    /**
     * 条件获取收款认领单id列表
     * @param request
     * @return
     */
    @DataScope(tableAlias = "stat_time_order_collection", tableColumn = "user_id")
    List<Long> listCollectionClaimOrderId(@Param("condition") FmsCollectionClaimReqVo request);

    /**
     * 收款认领统计-漏斗【认领人】
     * @param request
     * @return
     */
    @DataScope(tableAlias = "stat_time_order_collection", tableColumn = "user_id")
    List<SysUserListVo> listClaimantIdName(@Param("condition") FmsCollectionClaimReqVo request);

    /**
     * 收款认领统计-漏斗【所属部门】
     * @param request
     * @return
     */
    @DataScope(tableAlias = "stat_time_order_collection", tableColumn = "user_id")
    List<DeptIdName> listDept(@Param("condition") FmsCollectionClaimReqVo request);

    /**
     * 收款认领统计-漏斗【国家】
     * @param request
     * @return
     */
    @DataScope(tableAlias = "stat_time_order_collection", tableColumn = "user_id")
    List<String> listCountryName(@Param("condition") FmsCollectionClaimReqVo request);

    /**
     * 收款认领统计-漏斗【客户名称】
     * @param request
     * @return
     */
    @DataScope(tableAlias = "stat_time_order_collection", tableColumn = "user_id")
    List<String> listSaleOrderCustomerName(@Param("condition") FmsCollectionClaimReqVo request);

    /**
     * 获取时间段内满足条件的数据
     *
     * @param date            结束时间
     * @param dateTime        开始时间
     * @param screenTenantIds 租户id列表
     * @return 满足条件的数据列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<StatTimeOrderCollection> selectDailyOrderCollection(@Param("endDate") Date date,
                                                             @Param("startDate") DateTime dateTime,
                                                             @Param("tenantIds") List<Long> screenTenantIds);

    /**
     * @param request
     * @param objectPage
     * @return
     */
    @DataScope(tableAlias = "stat_time_order_collection", tableColumn = "user_id")
    Page<StatTimeOrderCollection> collectionClaim(@Param("condition") FmsCollectionClaimReqVo request, Page<Object> objectPage);

    @DataScope(tableAlias = "stat_time_order_collection", tableColumn = "user_id")
    List<SysUserListVo> createUser(@Param("condition") FmsCollectionClaimReqVo request);

    List<StatTimeOrderCollection> getDeptBySaleOrder(@Param("orgId") Long orgId,
                                                     @Param("end") Date end,
                                                     @Param("start") Date start);
}
