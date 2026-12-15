package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysUserClient;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @author jiangzc
 * @since 2025-08-11
 */
@Mapper
public interface SysUserClientMapper extends BaseMapper<SysUserClient> {

    @InterceptorIgnore(tenantLine = "true")
    void deleteHisClientUsed(@Param("userId") Long userId,
                             @Param("clientId") String trimClientId,
                             @Param("tenantId") Long tenantId);

    @InterceptorIgnore(tenantLine = "true")
    List<SysUserClient> selectExistsByUserIdAndClientId(@Param("userId") Long userId,
                                                        @Param("clientId") String finalTrimClientId,
                                                        @Param("tenantId") Long tenantId);
}
