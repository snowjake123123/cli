package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysDingTalkUserBinding;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 钉钉用户绑定表 Mapper
 *
 * @author lwk
 * @since 2026-07-22
 */
@Mapper
public interface SysDingTalkUserBindingMapper extends BaseMapper<SysDingTalkUserBinding> {

    @InterceptorIgnore(tenantLine = "true")
    int deleteByMemberIdsInScope(@Param("tenantId") Long tenantId,
                                 @Param("orgId") Long orgId,
                                 @Param("dingOrgId") Long dingOrgId,
                                 @Param("memberIds") List<Long> memberIds);

    @InterceptorIgnore(tenantLine = "true")
    int batchInsert(@Param("items") List<SysDingTalkUserBinding> items);

    @InterceptorIgnore(tenantLine = "true")
    Long selectActiveAccountId(@Param("tenantId") Long tenantId,
                               @Param("orgId") Long orgId,
                               @Param("userId") Long userId);

    @InterceptorIgnore(tenantLine = "true")
    Long countConflict(@Param("tenantId") Long tenantId,
                       @Param("orgId") Long orgId,
                       @Param("dingOrgId") Long dingOrgId,
                       @Param("memberId") Long memberId,
                       @Param("userId") Long userId);

    @InterceptorIgnore(tenantLine = "true")
    List<SysDingTalkUserBinding> selectByIdsInScope(@Param("tenantId") Long tenantId,
                                                    @Param("orgId") Long orgId,
                                                    @Param("dingOrgId") Long dingOrgId,
                                                    @Param("ids") List<Long> ids);

    @InterceptorIgnore(tenantLine = "true")
    int deleteByIdsInScope(@Param("tenantId") Long tenantId,
                           @Param("orgId") Long orgId,
                           @Param("dingOrgId") Long dingOrgId,
                           @Param("ids") List<Long> ids);

    @InterceptorIgnore(tenantLine = "true")
    int deleteAllByOrg(@Param("tenantId") Long tenantId,
                       @Param("orgId") Long orgId,
                       @Param("dingOrgId") Long dingOrgId);
}
