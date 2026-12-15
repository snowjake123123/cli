package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.entity.WecomResignationHandoverTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;


/**
 * 企微离职客户继承任务数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomResignationHandoverTaskMapper
        extends JhBaseMapper<WecomResignationHandoverTask> {

    /**
     * 按任务、组织绑定和租户读取任务。
     */
    WecomResignationHandoverTask selectByIdAndTenant(
            @Param("handoverTaskId") Long handoverTaskId,
            @Param("orgBindId") Long orgBindId,
            @Param("tenantId") Long tenantId);

    /**
     * 异步执行场景按任务主键和租户读取任务。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomResignationHandoverTask selectByIdForWorker(
            @Param("handoverTaskId") Long handoverTaskId,
            @Param("tenantId") Long tenantId);

    /**
     * 按组织绑定分页读取离职继承任务。
     */
    Page<WecomResignationHandoverTask> selectPageByOrgBind(
            Page<WecomResignationHandoverTask> page,
            @Param("orgBindId") Long orgBindId,
            @Param("tenantId") Long tenantId);

    /**
     * 按租户和幂等键读取已创建任务。
     */
    WecomResignationHandoverTask selectByIdempotencyKey(
            @Param("tenantId") Long tenantId,
            @Param("idempotencyKey") String idempotencyKey);

    /**
     * 异步执行场景显式写入任务。
     */
    int insertTask(@Param("task") WecomResignationHandoverTask task);

    /**
     * 原子将待执行任务更新为执行中。
     */
    @InterceptorIgnore(tenantLine = "true")
    int markRunning(@Param("handoverTaskId") Long handoverTaskId,
                    @Param("tenantId") Long tenantId,
                    @Param("pendingStatus") Integer pendingStatus,
                    @Param("runningStatus") Integer runningStatus,
                    @Param("startTime") Date startTime,
                    @Param("updateBy") Long updateBy);

    /**
     * 更新任务统计和最终状态。
     */
    @InterceptorIgnore(tenantLine = "true")
    int updateTask(@Param("task") WecomResignationHandoverTask task);

    /**
     * 服务重启时读取尚未完成的任务，恢复异步执行或轮询。
     */
    @InterceptorIgnore(tenantLine = "true")
    List<WecomResignationHandoverTask> selectRecoverableTasks();
}
