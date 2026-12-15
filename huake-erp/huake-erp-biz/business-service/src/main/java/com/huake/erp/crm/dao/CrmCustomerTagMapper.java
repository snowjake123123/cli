package com.huake.erp.crm.dao;

import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.crm.entity.CrmCustomerTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CrmCustomerTagMapper extends JhBaseMapper<CrmCustomerTag> {

    int saveAll(@Param("crmCustomerTags") List<CrmCustomerTag> crmCustomerTags);

    void deleteTagByCustomerIds(@Param("customerIds") List<Long> customerIds, @Param("orgId") Long orgId);
}
