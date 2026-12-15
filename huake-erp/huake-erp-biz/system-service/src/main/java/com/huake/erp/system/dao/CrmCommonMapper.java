package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.crm.entity.CrmBaseIndustry;
import com.huake.erp.crm.entity.CrmCustomerBase;
import com.huake.erp.crm.entity.CrmCustomerDetail;
import com.huake.erp.crm.entity.CrmCustomerTag;
import com.huake.erp.crm.vo.resp.CrmChargeUserVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 客户统一处理类
 *
 * @author heyangyang
 * @since 2023-10-17
 */
@Mapper
public interface CrmCommonMapper {
    /**
     * 根据客户id获取客户基础信息
     *
     * @param customerIds 客户id集合
     * @return 客户基础信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerBase> listByIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 根据客户id获取客户详细信息
     *
     * @param customerIds 客户id集合
     * @return 客户详细信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerDetail> getCustomerDetailByCustomerIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 根据客户id获取客户分管人信息
     *
     * @param customerIds 客户id集合
     * @return 客户分管人信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmChargeUserVo> getCrmChargeUserByCustomIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 根据客户id获取主营行业信息
     *
     * @param customerIds 客户id集合
     * @return 客户主营行业信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmBaseIndustry> getIndustryIdByCustomerIds(@Param("customerIds") List<Long> customerIds);

    /**
     * 更新客户完善率
     *
     * @param customerBase 客户信息
     * @return 客户更新的数据
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateByCustomerId(CrmCustomerBase customerBase);

    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerTag> getCustomerTagByCustomerIds(@Param("customerIds") List<Long> customerIds);
}
