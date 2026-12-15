package com.huake.erp.edm.dao.umail;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.model.edm.entity.umail.EdmUmailCustomerGroupStat;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Set;

/**
 * UMail客群统计 Mapper接口
 *
 * @author lwk
 * @since 2025-03-16
 */
@Mapper
public interface EdmUmailCustomerGroupStatMapper extends BaseMapper<EdmUmailCustomerGroupStat> {

    /**
     * 根据ID查询（忽略租户）
     * 供xxl-job定时任务调用
     *
     * @param id 主键ID
     * @return 实体
     */
    @InterceptorIgnore(tenantLine = "true")
    EdmUmailCustomerGroupStat getByIdWithoutTenant(@Param("id") Long id);

    /**
     * 根据ID集合批量查询（忽略租户）
     *
     * @param ids 主键ID集合
     * @return 实体列表
     */
    @InterceptorIgnore(tenantLine = "true")
    List<EdmUmailCustomerGroupStat> selectByIdsWithoutTenant(@Param("ids") Set<Long> ids);

    /**
     * 批量插入或更新（忽略租户）
     *
     * @param list 实体列表
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int batchInsertOrUpdateWithoutTenant(@Param("list") List<EdmUmailCustomerGroupStat> list);

    /**
     * 插入或更新（忽略租户）
     * 供xxl-job定时任务调用
     *
     * @param entity 实体
     * @return 影响行数
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertOrUpdateWithoutTenant(EdmUmailCustomerGroupStat entity);
}
