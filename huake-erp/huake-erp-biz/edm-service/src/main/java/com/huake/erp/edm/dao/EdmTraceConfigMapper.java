package com.huake.erp.edm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.model.edm.entity.EdmTraceConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 邮件追踪开关
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Mapper
public interface EdmTraceConfigMapper extends JhBaseMapper<EdmTraceConfig> {


    /**
     * 根据组织id查询开关
     *
     * @param orgId 组织id
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    EdmTraceConfig querySwitch(@Param("orgId") Long orgId);

}

