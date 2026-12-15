package com.huake.erp.wecom.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.huake.erp.base.mapper.JhBaseMapper;
import com.huake.erp.wecom.entity.WecomSyncTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;

/**
 * 企微同步任务数据访问层。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Mapper
public interface WecomSyncTaskMapper extends JhBaseMapper<WecomSyncTask> {

    /**
     * 线程池按服务端生成的任务ID和创建任务时携带的租户ID读取任务。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomSyncTask selectByIdForWorker(@Param("syncTaskId") Long syncTaskId,
                                      @Param("tenantId") Long tenantId);

    /**
     * 查询组织当前待执行或执行中的任务，防止重复提交。
     *
     * <p>taskType为空时查询全部目录同步任务，确保全量和增量任务不会并发执行。</p>
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomSyncTask selectPendingOrRunning(@Param("orgBindId") Long orgBindId,
                                         @Param("tenantId") Long tenantId,
                                         @Param("taskType") Integer taskType,
                                         @Param("pendingStatus") Integer pendingStatus,
                                         @Param("runningStatus") Integer runningStatus);

    /**
     * 查询指定组织最近创建的一次同步任务，供前端轮询任务状态。
     */
    @InterceptorIgnore(tenantLine = "true")
    WecomSyncTask selectLatestByOrgBind(@Param("orgBindId") Long orgBindId,
                                        @Param("tenantId") Long tenantId);

    /**
     * 在无登录上下文的回调链路中显式插入同步任务。
     */
    @InterceptorIgnore(tenantLine = "true")
    int insertSyncTask(@Param("task") WecomSyncTask task);

    /**
     * 将待执行任务原子更新为执行中。
     */
    @InterceptorIgnore(tenantLine = "true")
    int markRunning(@Param("syncTaskId") Long syncTaskId,
                    @Param("tenantId") Long tenantId,
                    @Param("pendingStatus") Integer pendingStatus,
                    @Param("runningStatus") Integer runningStatus,
                    @Param("startTime") Date startTime,
                    @Param("updateBy") Long updateBy);

    /**
     * 标记同步任务执行成功。
     */
    @InterceptorIgnore(tenantLine = "true")
    int markSuccess(@Param("syncTaskId") Long syncTaskId,
                    @Param("tenantId") Long tenantId,
                    @Param("successStatus") Integer successStatus,
                    @Param("successCount") Integer successCount,
                    @Param("finishTime") Date finishTime,
                    @Param("updateBy") Long updateBy);

    /**
     * 按实际处理结果完成任务，可表示成功、部分成功或全部失败。
     */
    @InterceptorIgnore(tenantLine = "true")
    int markCompleted(@Param("task") WecomSyncTask task);

    /**
     * 标记同步任务执行失败并保存详细错误。
     */
    @InterceptorIgnore(tenantLine = "true")
    int markFailed(@Param("syncTaskId") Long syncTaskId,
                   @Param("tenantId") Long tenantId,
                   @Param("failedStatus") Integer failedStatus,
                   @Param("errorCode") String errorCode,
                   @Param("errorMessage") String errorMessage,
                   @Param("finishTime") Date finishTime,
                   @Param("updateBy") Long updateBy);
}
