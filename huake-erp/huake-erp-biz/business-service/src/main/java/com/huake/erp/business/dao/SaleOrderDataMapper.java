package com.huake.erp.business.dao;

import com.huake.erp.business.vo.resp.SaleQuotaInternalVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

@Mapper
public interface SaleOrderDataMapper {
    List<SaleQuotaInternalVo.DeptSaleAmount> querySaleAmountGroupByDept(@Param("orgId") Long orgId,
                                                                        @Param("year") Integer year,
                                                                        @Param("deptIds") List<Long> deptIds);

    List<SaleQuotaInternalVo.DeptSaleAmount> querySaleCloseAmountGroupByDept(@Param("orgId") Long orgId,
                                                                             @Param("year") Integer year,
                                                                             @Param("deptIds") List<Long> deptIds);
    List<SaleQuotaInternalVo.DeptMonthSaleAmount> querySaleAmountGroupByDeptMonth(@Param("orgId") Long orgId,
                                                                        @Param("year") Integer year,
                                                                        @Param("deptIds") List<Long> deptIds);

    List<SaleQuotaInternalVo.DeptMonthSaleAmount> querySaleCloseAmountGroupByDeptMonth(@Param("orgId") Long orgId,
                                                                             @Param("year") Integer year,
                                                                             @Param("deptIds") List<Long> deptIds);

    List<SaleQuotaInternalVo.UserMonthSaleAmount> querySaleAmountGroupByUserMonth(@Param("orgId") Long orgId,
                                                                                  @Param("year") Integer year,
                                                                                  @Param("userIds") List<Long> userIds,
                                                                                  @Param("deptIds") List<Long> deptIds,
                                                                                  @Param("startTime") Date startTime,
                                                                                  @Param("endTime") Date endTime);

    List<SaleQuotaInternalVo.UserMonthSaleAmount> querySaleCloseAmountGroupByUserMonth(@Param("orgId") Long orgId,
                                                                                       @Param("year") Integer year,
                                                                                       @Param("userIds") List<Long> userIds,
                                                                                       @Param("deptIds") List<Long> deptIds,
                                                                                       @Param("startTime") Date startTime,
                                                                                       @Param("endTime") Date endTime);
    List<SaleQuotaInternalVo.SaleUnitPrice> querySaleUnitPrice(@Param("orderIds") List<Long> orderIds);

    List<SaleQuotaInternalVo.SaleCount> querySaleCount(@Param("orderIds") List<Long> orderIds);


}
