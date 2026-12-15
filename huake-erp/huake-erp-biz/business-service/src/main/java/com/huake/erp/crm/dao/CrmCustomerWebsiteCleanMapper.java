package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.crm.entity.CrmCustomerWebsiteClean;
import com.huake.erp.crm.vo.resp.CrmCustomerWebsiteSourceVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 客户网站归一化辅助表 Mapper
 *
 * @author lwk
 * @since 2026-05-14
 */
@Mapper
public interface CrmCustomerWebsiteCleanMapper extends BaseMapper<CrmCustomerWebsiteClean> {

    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectAllOrgIds();

    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerWebsiteSourceVo> selectSourceByOrgIds(@Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<CrmCustomerWebsiteSourceVo> selectSourceByCustomerIds(@Param("customerIds") List<Long> customerIds);

    @InterceptorIgnore(tenantLine = "true")
    int deleteByOrgIds(@Param("orgIds") List<Long> orgIds);

    @InterceptorIgnore(tenantLine = "true")
    int deleteByCustomerIds(@Param("customerIds") List<Long> customerIds);

    @InterceptorIgnore(tenantLine = "true")
    int insertBatch(@Param("records") List<CrmCustomerWebsiteClean> records);
}
