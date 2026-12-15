package com.huake.erp.user.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.user.entity.SysBuildInDept;
import com.huake.erp.user.entity.SysBuildInPost;
import com.huake.erp.user.entity.SysBuildInPostDept;
import com.huake.erp.user.entity.SysOrganization;
import com.huake.erp.user.vo.req.SysOrganizationReqVo;
import com.huake.erp.user.vo.resp.SysOrganizationListVo;
import com.huake.erp.user.vo.resp.SysOrganizationPageVo;
import com.huake.erp.user.vo.resp.SysOrganizationVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 组织信息表(SysOrganization)表数据库访问层
 *
 * @author sunxk
 * @since 2022-12-20
 */
@Mapper
public interface SysOrganizationMapper extends JhBaseMapper<SysOrganization> {

    /**
     * 通过ID查询单条数据
     *
     * @param orgId 主键
     * @return 实例对象
     */
    SysOrganizationVo queryById(@Param(value = "orgId") Long orgId);


    /**
     * 查询公司分页
     *
     * @param tenantId 租户id
     * @param reqVo    关键词
     * @param page     分页对象
     * @return 查询结果
     */
    Page<SysOrganizationPageVo> getOrgPage(@Param("tenantId") Long tenantId,
                                           @Param("reqVo") SysOrganizationReqVo reqVo,
                                           Page<SysOrganizationPageVo> page);


    /**
     * 通过组织id查询部门
     *
     * @param orgId 公司id
     * @return count
     */
    Long getDeptCountByOrgId(@Param("orgId") Long orgId);

    /**
     * 查询跟据字段名查询公司（校验判重）
     *
     * @param orgId     orgId
     * @param keyName   字段值
     * @param fieldName 字段名称
     * @return 匹配的行数
     */
    Long selectOrgCount(@Param("keyName") String keyName,
                        @Param("fieldName") String fieldName,
                        @Param("orgId") Long orgId);

    /**
     * 查询租户的公司列表
     *
     * @param tenantId 租户id
     * @param orgIds   公司id
     * @return 查询结果
     */
    List<SysOrganizationListVo> getTenantOrgList(@Param("tenantId") Long tenantId,
                                                 @Param("orgIds") List<Long> orgIds);

    /**
     * 查询租户默认组织数量
     *
     * @param tenantId 租户id
     * @return 租户
     */
    int selectTenantOrgCountById(@Param("tenantId") Long tenantId);

    /**
     * 根据租户id获取租户对应的所有组织信息
     *
     * @param tenantId 租户id
     * @return 租户对应的组织信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysOrganization> selectAllOrganizationByTenantId(@Param("tenantId") Long tenantId);

    /**
     * 根据租户id获取租户对应的所有组织信息
     *
     * @param tenantIds 租户id集合
     * @return 租户对应的组织信息
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysOrganization> selectAllOrganizationByTenantIds(@Param("tenantIds") List<Long> tenantIds);

    /** 查询全部有效组织（跨租户，忽略租户拦截），供历史修正与组织级批量任务使用。 */
    @InterceptorIgnore(tenantLine = "true")
    List<SysOrganization> selectAllOrganization();
    /**
     * 初始化默认生产厂家
     *
     * @param id
     * @param sysOrganization
     */
    void insertSupplier(@Param("id") Long id, @Param("supplier") SysOrganization sysOrganization);

    Long getManufacturer(@Param("orgId") Long orgId, @Param("orgCode") String orgCode);

    /**
     * 获取统一社会信用代码
     *
     * @param orgId 组织id
     * @return 统一社会信用代码
     */
    String getBusinessLicense(@Param("orgId") Long orgId);

    /**
     * 获取租户下所有组织
     *
     * @param tenantId
     * @return
     */
    List<Long> getAllOrgIdByTenantId(@Param("tenantId") Long tenantId);

    /**
     * 获取系统预置部门
     *
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysBuildInDept> selectTemplateDeptData();

    /**
     * 获取系统预置岗位
     *
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysBuildInPost> selectTemplatePostData();

    /**
     * 获取系统预置部门岗位关联数据
     *
     * @param deptIds 部门id集合
     * @return
     */
    @InterceptorIgnore(tenantLine = "true")
    List<SysBuildInPostDept> selectTemplatePostDeptDataByDeptIds(@Param("deptIds") List<Long> deptIds);

    @InterceptorIgnore(tenantLine = "true")
    String getOrgNameById(@Param("orgId") Long orgId);

    @InterceptorIgnore(tenantLine = "true")
    List<SysOrganization> queryOrgNameMap();
}

