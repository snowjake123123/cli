package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.entity.WecomOrgConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 企微组织功能配置数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomOrgConfigMapper extends JhBaseMapper<WecomOrgConfig> {

    /**
     * 按组织绑定和租户读取唯一配置。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomOrgConfig selectByOrgBind(@Param("orgBindId") Long orgBindId,
                                   @Param("tenantId") Long tenantId);

    /**
     * 在显式租户边界内新增配置。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertOrgConfig(@Param("config") WecomOrgConfig config);

    /**
     * 在显式租户边界内更新两个功能开关。
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateOrgConfig(@Param("config") WecomOrgConfig config);
}
