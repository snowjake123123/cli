package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.user.entity.SysDingTalkMemberDeptRel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 钉钉成员部门关系表 Mapper
 *
 * @author lwk
 * @since 2026-07-22
 */
@Mapper
public interface SysDingTalkMemberDeptRelMapper extends BaseMapper<SysDingTalkMemberDeptRel> {

    @InterceptorIgnore(tenantLine = "true")
    int deleteAllByOrg(@Param("tenantId") Long tenantId,
                       @Param("orgId") Long orgId,
                       @Param("dingOrgId") Long dingOrgId);

    @InterceptorIgnore(tenantLine = "true")
    int batchInsert(@Param("items") List<SysDingTalkMemberDeptRel> items);
}
