package com.huake.erp.wms.migration.dao;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.huake.erp.wms.migration.entity.InventoryRepairTask;
import com.huake.erp.wms.vo.resp.InventoryRepairPendingTaskRespVo;
import com.huake.erp.wms.vo.resp.InventoryRepairTaskRespVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 库存补修任务审计访问，禁止租户插件拼接；任务查询和写入显式限定租户组织。
 *
 * @author kimi0614
 * @since 2026-10-15
 */
@Mapper
@InterceptorIgnore(tenantLine = "true")
public interface InventoryRepairTaskMapper extends BaseMapper<InventoryRepairTask> {
    /**
     * 有界读取可领取任务；新页遇同组织执行中或待核对任务时禁止发起业务。
     *
     * @param task 组织加锁后重读的原任务；为空时读取最多100个队列候选
     * @return 可执行或仅可核对的任务快照
     */
    List<InventoryRepairTask> selectRunnableTasks(@Param("task") InventoryRepairTask task);

    /**
     * 查询原根的持久停止屏障，损坏标记也停止领取，留待管理核验。
     *
     * @param taskId 已存在的原主任务或子任务ID
     * @return 原根或本任务是否存在停止屏障
     */
    boolean hasStopRequest(@Param("taskId") Long taskId);

    /**
     * 一次刷新各并发页心跳；必须匹配租户组织、执行状态及原阶段游标。
     *
     * @param tasks 本实例仍在处理的不可变页快照
     * @return 实际更新任务数
     */
    int refreshPageHeartbeats(@Param("tasks") List<InventoryRepairTask> tasks);

    /**
     * 主任务经公开接口认证后，批量读取其失败及待核对子任务的最小诊断信息。
     *
     * @param masterId 已确认的全库主任务ID
     * @return 原子任务诊断，不计作对象审计
     */
    List<InventoryRepairPendingTaskRespVo> selectPendingTasks(@Param("masterId") Long masterId);

    /**
     * 读取已认证全库主任务当前阶段的已提交子任务进度，保留预检和执行的独立计数。
     *
     * @param masterId 服务端查得的全库主任务ID
     * @param stage    主任务固化的阶段下标
     * @return 当前阶段子任务；不装载来源报文或对象审计
     */
    List<InventoryRepairTaskRespVo> selectStageProgress(@Param("masterId") Long masterId, @Param("stage") Integer stage);
}
