package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.entity.WecomDept;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 企微部门镜像数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomDeptMapper extends JhBaseMapper<WecomDept> {

    /**
     * 按企微应用和企微部门ID查询镜像记录。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomDept selectByWecomDeptId(@Param("corpAppId") Long corpAppId,
                                  @Param("wecomDeptId") Long wecomDeptId,
                                  @Param("tenantId") Long tenantId);

    /**
     * 查询员工所属的企微部门镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomDept> selectByWecomDeptIds(@Param("corpAppId") Long corpAppId,
                                         @Param("wecomDeptIds") List<Long> wecomDeptIds,
                                         @Param("tenantId") Long tenantId);

    /**
     * 显式插入企微部门镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertDept(@Param("dept") WecomDept dept);

    /**
     * 批量插入企微部门镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertDeptBatch(@Param("depts") List<WecomDept> depts);

    /**
     * 按主键、应用和租户更新企微部门镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateDept(@Param("dept") WecomDept dept);

    /**
     * 批量更新企微部门镜像。
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateDeptBatch(@Param("depts") List<WecomDept> depts);

    /**
     * 全量同步成功后，将本次未出现的部门标记为失效。
     */
    @InterceptorIgnore(tenantLine = "true")
    int markMissingInactive(@Param("corpAppId") Long corpAppId,
                            @Param("tenantId") Long tenantId,
                            @Param("syncTaskId") Long syncTaskId,
                            @Param("updateBy") Long updateBy,
                            @Param("updateTime") Date updateTime);
}
