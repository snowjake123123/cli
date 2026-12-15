package com.huake.erp.user.dao;

import com.huake.erp.user.enums.SysDeptQuoteEnum;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 业务中心服务mapper
 *
 * @author admin
 * @since 2022-10-31
 */
@Mapper
public interface BusinessMapper {

    /**
     * 通用查询
     *
     * @param salesQuotation 枚举信息
     * @param deptIds        部门id集合
     * @return 被其他单据引用的次数
     */
    Integer countQuote(@Param("quotation") SysDeptQuoteEnum salesQuotation, @Param("deptIds") List<Long> deptIds);

    /**
     * 查询报销单引用部门的数量
     *
     * @param deptIds 部门集合
     * @return 查询报销单引用部门的数量
     */
    Integer countQuoteReimbursement(@Param("deptIds") List<Long> deptIds);

    /**
     * 付款单被引用的数量
     *
     * @param deptIds 部门id集合
     * @return 付款单被引用的数量
     */
    Integer countPaymentOrder(@Param("deptIds") List<Long> deptIds);
}
