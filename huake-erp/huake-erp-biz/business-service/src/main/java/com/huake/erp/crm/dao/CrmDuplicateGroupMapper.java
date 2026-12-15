package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmDuplicateGroup;
import com.huake.erp.crm.vo.req.CrmDuplicateGroupReqVo;
import com.huake.erp.crm.vo.resp.CrmDuplicateOverviewRespVo;
import com.huake.erp.model.base.vo.DownInfoListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 重复客户冲突组Mapper
 *
 * @author lwk
 * @since 2026-03-04
 */
@Mapper
public interface CrmDuplicateGroupMapper extends BaseMapper<CrmDuplicateGroup> {

    /**
     * 按组织ID查询所有未删除的冲突组（扫描预加载用，忽略租户）
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 冲突组列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmDuplicateGroup> selectGroupsByOrgId(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 插入冲突组（扫描用，忽略租户）
     *
     * @param group 冲突组
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertGroup(@Param("group") CrmDuplicateGroup group);

    /**
     * 批量插入冲突组（扫描用，忽略租户）
     *
     * @param groups 冲突组集合
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchInsertGroups(@Param("groups") List<CrmDuplicateGroup> groups);

    /**
     * 更新冲突组（扫描用，忽略租户）
     *
     * @param group 冲突组
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateGroup(@Param("group") CrmDuplicateGroup group);

    /**
     * 批量更新冲突组（扫描用，忽略租户）
     *
     * @param groups 冲突组集合
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchUpdateGroups(@Param("groups") List<CrmDuplicateGroup> groups);

    /**
     * 按组ID批量物理删除冲突组（扫描失效组清理用，忽略租户）
     *
     * @param groupIds 待删除的组ID集合
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteGroupsByIds(@Param("groupIds") Collection<Long> groupIds,
                          @Param("orgId") Long orgId,
                          @Param("tenantId") Long tenantId);

    /**
     * 根据冲突字段和冲突值反查客户ID列表
     *
     * @param fieldCode     冲突字段编码
     * @param conflictValue 冲突值
     * @param orgId         组织ID
     * @param tenantId      租户ID
     * @return 客户ID列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectCustomerIdsByFieldValue(@Param("fieldCode") String fieldCode,
                                             @Param("conflictValue") String conflictValue,
                                             @Param("orgId") Long orgId,
                                             @Param("tenantId") Long tenantId);

    /**
     * 分页查询待处理冲突组列表
     *
     * @param page  分页参数
     * @param reqVo 查询条件
     * @return 冲突组分页数据
     */
    Page<CrmDuplicateGroup> selectGroupPage(Page<CrmDuplicateGroup> page, @Param("record") CrmDuplicateGroupReqVo reqVo);

    /**
     * 查询概览统计
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 概览统计数据
     */
    CrmDuplicateOverviewRespVo selectOverview(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    /**
     * 查询高频重复项Top3
     *
     * @param orgId    组织ID
     * @param tenantId 租户ID
     * @return 高频重复项列表
     */
    List<CrmDuplicateOverviewRespVo.TopDuplicateItem> selectTopItems(@Param("orgId") Long orgId, @Param("tenantId") Long tenantId);

    Page<DownInfoListVo> funnelDuplicateField(Page<DownInfoListVo> page, @Param("record") CrmDuplicateGroupReqVo reqVo);
}
