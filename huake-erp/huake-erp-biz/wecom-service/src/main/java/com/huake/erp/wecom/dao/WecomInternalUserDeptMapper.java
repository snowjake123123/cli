package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.entity.WecomInternalUserDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 企微内部员工部门关系数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomInternalUserDeptMapper extends JhBaseMapper<WecomInternalUserDept> {

    /**
     * 查询员工与部门的镜像关系。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomInternalUserDept selectRelation(@Param("internalUserId") Long internalUserId,
                                         @Param("wecomDeptId") Long wecomDeptId,
                                         @Param("tenantId") Long tenantId);

    /**
     * 显式插入员工部门关系。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertRelation(@Param("relation") WecomInternalUserDept relation);

    /**
     * 显式更新员工部门关系。
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateRelation(@Param("relation") WecomInternalUserDept relation);
}
