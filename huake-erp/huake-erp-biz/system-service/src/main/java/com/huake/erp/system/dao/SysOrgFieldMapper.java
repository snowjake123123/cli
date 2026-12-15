package com.huake.erp.system.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.system.entity.SysOrgField;
import com.huake.erp.model.system.vo.resp.SysFieldModuleVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-07-26
 */
@Mapper
public interface SysOrgFieldMapper extends BaseMapper<SysOrgField> {

    /**
     * 查询全局字段
     *
     * @param billId   单据ID
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return list
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysFieldModuleVo> list(@Param("billId") Long billId,
                                @Param("orgId") Long orgId,
                                @Param("tenantId") Long tenantId);
}
