package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.vo.req.EdmInnerCustomerAdvancePageVo;
import com.huake.erp.crm.vo.resp.CrmBanCustomerListVo;
import com.huake.erp.crm.vo.resp.CrmCustomerListVo;
import com.huake.erp.model.edm.entity.EdmInnerCustomer;
import com.huake.erp.model.edm.vo.EdmInnerCustomerPageVo;
import com.huake.erp.user.annotation.DataScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface EdmInnerCustomerMapper extends BaseMapper<EdmInnerCustomer> {

    List<EdmInnerCustomer> getEdmInnerCustomersByGroupIds(@Param("groupIds") List<Long> groupIds);

    List<EdmInnerCustomer> getAvailableCustomersByGroupIds(@Param("groupIds") List<Long> groupIds, @Param("orgId") Long orgId);

    int updateEdmInnerCustomerById(EdmInnerCustomer edmOuterCustomerVo);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    @InterceptorIgnore(tenantLine = "true")
    Page<CrmCustomerListVo> selectPageAllCustomers(Page<CrmCustomerListVo> page,
                                                   @Param("record") EdmInnerCustomerAdvancePageVo reqVo);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    @InterceptorIgnore(tenantLine = "true")
    Page<CrmCustomerListVo> updatePage(Page<CrmCustomerListVo> page, @Param("record") EdmInnerCustomerAdvancePageVo reqVo);

    Page<EdmInnerCustomer> pageByGroupId(Page<EdmInnerCustomer> page, @Param("record") EdmInnerCustomerPageVo reqVo);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    @InterceptorIgnore(tenantLine = "true")
    Page<CrmBanCustomerListVo> selectPageCustomerEmail(Page<CrmCustomerListVo> page, @Param("record") EdmInnerCustomerAdvancePageVo edmInnerCustomerAdvancePageVo);

    List<EdmInnerCustomer> getCustomerByCustomerIds(@Param("customerIds") List<Long> customerIds, @Param("orgId") Long orgId);

    int batchInsert(@Param("innerCustomers") List<EdmInnerCustomer> innerCustomers);

    int deleteByGroupIds(@Param("groupIds") List<Long> groupIds);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    List<CrmCustomerListVo> listByAdvancePage(@Param("record") EdmInnerCustomerAdvancePageVo reqVo,
                                              @Param("pageNum") Long pageNum, @Param("pageSize") Long pageSize);

    @DataScope(tableAlias = "us", tableColumn = "user_id")
    int countByAdvancePage(@Param("record") EdmInnerCustomerAdvancePageVo reqVo);
}
