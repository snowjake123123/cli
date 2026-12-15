package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.model.edm.entity.EdmCustomerGroup;
import com.huake.erp.model.edm.vo.EdmCustomerGroupPageVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface EdmCustomerGroupMapper extends BaseMapper<EdmCustomerGroup> {
    Page<EdmCustomerGroup> getPage(Page<EdmCustomerGroup> page, @Param("condition") EdmCustomerGroupPageVo edmCustomerGroupPageVo);

    int updateEdmCustomerGroupById(@Param("edmCustomerGroupVo") EdmCustomerGroup edmCustomerGroupVo);

    int updateEdmGroupEmailNum(@Param("edmCustomerGroup") EdmCustomerGroup edmCustomerGroup);

    @InterceptorIgnore(tenantLine = "true")
    List<EdmCustomerGroup> selectGroupByIds(@Param("ids") List<Long> ids);
}
