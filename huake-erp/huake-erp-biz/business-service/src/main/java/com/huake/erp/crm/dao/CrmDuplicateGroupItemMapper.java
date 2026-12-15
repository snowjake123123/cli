package com.huake.erp.crm.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.crm.entity.CrmDuplicateGroupItem;
import com.huake.erp.crm.vo.resp.CrmDuplicateGroupDetailRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;
import java.util.List;

/**
 * 重复客户冲突组明细Mapper
 *
 * @author lwk
 * @since 2026-03-04
 */
@Mapper
public interface CrmDuplicateGroupItemMapper extends BaseMapper<CrmDuplicateGroupItem> {

    /**
     * 根据冲突组ID查询关联的客户ID列表
     *
     * @param groupId 冲突组ID
     * @return 客户ID列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<Long> selectCustomerIdsByGroupId(@Param("groupId") Long groupId);

    /**
     * 根据多个冲突组ID批量查询所有明细（扫描预加载用）
     *
     * @param groupIds 冲突组ID集合
     * @return 明细列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<CrmDuplicateGroupItem> selectItemsByGroupIds(@Param("groupIds") Collection<Long> groupIds);

    /**
     * 批量插入明细（扫描用）
     *
     * @param items 明细列表
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchInsertItems(@Param("items") List<CrmDuplicateGroupItem> items);

    /**
     * 批量唤醒：将指定组的已忽略标签(1)改为曾忽略(2)
     *
     * @param groupIds 需要唤醒的组ID集合
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int wakeUpIgnoreTag(@Param("groupIds") Collection<Long> groupIds);

    /**
     * 删除指定组下指定客户的明细
     *
     * @param groupId     冲突组ID
     * @param customerIds 客户ID集合
     * @return 影响行数
     */
    int deleteByGroupIdAndCustomerIds(@Param("groupId") Long groupId,
                                      @Param("customerIds") Collection<Long> customerIds);

    /**
     * 按组ID批量物理删除明细（扫描失效组清理用）
     *
     * @param groupIds 冲突组ID集合
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int deleteByGroupIds(@Param("groupIds") Collection<Long> groupIds);

    /**
     * 分页查询当前组的客户基础信息及忽略标记（按联系时间倒序）
     *
     * @param page    分页参数
     * @param groupId 冲突组ID
     * @return 分页客户数据
     */
    @InterceptorIgnore(tenantLine = "true")
    Page<CrmDuplicateGroupDetailRespVo.CustomerCard> selectCustomerPageByGroupId(
            Page<CrmDuplicateGroupDetailRespVo.CustomerCard> page,
            @Param("groupId") Long groupId);
}
