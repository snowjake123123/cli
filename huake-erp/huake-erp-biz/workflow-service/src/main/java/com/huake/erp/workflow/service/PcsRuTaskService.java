package com.huake.erp.workflow.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.model.workflow.entity.PcsDeTask;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.entity.PcsRuTask;
import com.huake.erp.model.workflow.enums.PcsApproveResultEnum;
import com.huake.erp.model.workflow.enums.PcsAssigneeTypeEnum;
import com.huake.erp.model.workflow.enums.PcsGatewayTypeEnum;
import com.huake.erp.model.workflow.enums.PcsTaskEventEnum;
import com.huake.erp.model.workflow.enums.PcsTaskStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsTaskVo;
import com.huake.erp.workflow.dao.PcsRuTaskMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 运行-流程节点执行实例 服务实现类
 *
 * @author wangkai
 * @since 2023-02-23
 */
@Service("pcsRuTaskService")
public class PcsRuTaskService extends ServiceImpl<PcsRuTaskMapper, PcsRuTask> {

    @Resource
    private PcsHiTaskService hiTaskService;
    @Resource
    private PcsDeTaskService deTaskService;
    @Resource
    private PcsRuAssigneeService ruAssigneeService;

    /**
     * 添加节点
     *
     * @param execution 流程执行实例
     * @param task      节点
     * @return 待办节点
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsRuTask addTask(PcsHiExecution execution, PcsDeTask task) {
        PcsTaskEventEnum taskEventEnum = PcsTaskEventEnum.getByCode(task.getEvent());
        if (taskEventEnum == PcsTaskEventEnum.START) {
            return addStartTask(execution, task);
        } else if (taskEventEnum == PcsTaskEventEnum.END) {
            return addEndTask(execution, task);
        } else if (taskEventEnum == PcsTaskEventEnum.USER) {
            return addUserTask(execution, task);
        } else if (taskEventEnum == PcsTaskEventEnum.GATEWAY) {
            return addGatewayTask(execution, task);
        }
        return null;
    }

    /**
     * 添加开始节点
     *
     * @param execution 流程执行实例
     * @param task      节点
     * @return 待办节点
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsRuTask addStartTask(PcsHiExecution execution, PcsDeTask task) {
        PcsRuTask startTask = createTask(execution, task);
        //自动完成
        finishTask(startTask, PcsApproveResultEnum.AGREED);
        return startTask;
    }

    /**
     * 添加结束节点
     *
     * @param execution 流程执行实例
     * @param task      节点
     * @return 待办节点
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsRuTask addEndTask(PcsHiExecution execution, PcsDeTask task) {
        PcsRuTask endTask = createTask(execution, task);
        //自动完成
        finishTask(endTask, PcsApproveResultEnum.AGREED);
        return endTask;
    }

    /**
     * 添加用户节点
     *
     * @param execution 流程执行实例
     * @param task      节点
     * @return 待办节点
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsRuTask addUserTask(PcsHiExecution execution, PcsDeTask task) {
        return createTask(execution, task);
    }

    /**
     * 添加网关节点
     *
     * @param execution 流程执行实例
     * @param task      节点
     * @return 待办节点
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsRuTask addGatewayTask(PcsHiExecution execution, PcsDeTask task) {
        PcsRuTask gatewayTask = baseMapper.selectOne(
                new LambdaQueryWrapper<PcsRuTask>()
                        .eq(PcsRuTask::getExecutionId, execution.getId())
                        .eq(PcsRuTask::getTaskId, task.getId())
                        .eq(PcsRuTask::getIsEnabled, true));
        if (gatewayTask == null) {
            gatewayTask = createTask(execution, task);
        }
        //非并行网关，自动完成
        if (PcsGatewayTypeEnum.getByCode(task.getGatewayType()) != PcsGatewayTypeEnum.PARALLEL) {
            finishTask(gatewayTask, PcsApproveResultEnum.AGREED);
        } else {
            //并行网关，判断输入流是否全部执行完成
            List<PcsRuTask> sourceTasks = getSourceTasks(gatewayTask);
            if (sourceTasks.stream().noneMatch(st -> st.getIsEnabled()
                    && PcsTaskStateEnum.getByCode(st.getTaskState()) == PcsTaskStateEnum.NONE)) {
                //全部执行完成
                finishTask(gatewayTask, PcsApproveResultEnum.AGREED);
            }
        }
        return gatewayTask;
    }

    /**
     * 完成节点
     *
     * @param task          待办节点
     * @param approveResult 完成方式
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean finishTask(PcsRuTask task, PcsApproveResultEnum approveResult) {
        PcsDeTask deTask = deTaskService.getById(task.getTaskId());
        if (PcsAssigneeTypeEnum.getByCode(deTask.getAssigneeType()) == PcsAssigneeTypeEnum.COUNTERSIGN
                && approveResult == PcsApproveResultEnum.AGREED
                && ruAssigneeService.countResultForTask(
                task.getExecutionId(),
                task.getId(),
                PcsApproveResultEnum.PENDING) > 0) {
            //会签同意
            return false;
        }
        // 或签驳回：一人拒绝即结束流程（不再等待其他人审批）
        // 原逻辑：或签驳回时，若无人同意且还有人待审则不结束节点，需等全部人审完才结束
        // 改为：或签驳回与串签一致，直接结束节点
        task.setTaskState(PcsTaskStateEnum.DONE.getCode());
        task.setApproveResult(approveResult.getCode());
        task.setApproveTime(new Date());
        baseMapper.updateById(task);

        //弃用未审核的代办任务
        ruAssigneeService.disablePendingForTask(task.getExecutionId(), task.getId());
        return true;
    }

    /**
     * 生成节点
     *
     * @param execution 流程执行实例
     * @param task      节点
     * @return 待办节点
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsRuTask createTask(PcsHiExecution execution, PcsDeTask task) {
        PcsRuTask ruTask = new PcsRuTask();
        ruTask.setFormId(execution.getFormId());
        ruTask.setInstId(execution.getInstId());
        ruTask.setTaskId(task.getId());
        ruTask.setDisplayName(task.getDisplayName());
        ruTask.setExecutionId(execution.getId());
        ruTask.setTaskState(PcsTaskStateEnum.NONE.getCode());
        ruTask.setApproveResult(PcsApproveResultEnum.PENDING.getCode());
        ruTask.setIsEnabled(true);
        ruTask.setCreateTime(new Date());
        baseMapper.insert(ruTask);
        return ruTask;
    }

    /**
     * 查询当前所有节点
     *
     * @param executionId 流程执行实例ID
     * @return 待办节点
     */
    public List<PcsRuTask> getAllTasks(Long executionId, Boolean isEnabled) {
        QueryWrapper<PcsRuTask> queryWrapper = new QueryWrapper<PcsRuTask>().eq("execution_id", executionId);
        if (Objects.nonNull(isEnabled)) {
            queryWrapper.eq("is_enabled", isEnabled);
        }
        queryWrapper.orderByAsc("task_id");
        return this.baseMapper.selectList(queryWrapper);
    }

    /**
     * 查询当前流程所有节点-含bpmnId
     *
     * @param executionId 流程执行实例ID
     * @return 节点
     */
    public List<PcsTaskVo> getAllTasksWithBpmnId(Long executionId) {
        return baseMapper.getAllTasksWithBpmnId(executionId);
    }

    /**
     * 查询目标节点的所有源节点
     *
     * @param targetTask 目标节点
     * @return 节点集合
     */
    public List<PcsRuTask> getSourceTasks(PcsRuTask targetTask) {
        return baseMapper.getSourceTasks(targetTask.getExecutionId(), targetTask.getInstId(), targetTask.getTaskId());
    }

    /**
     * 转存历史
     *
     * @param executionId 流程执行实例ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveHistory(Long executionId) {
        List<PcsRuTask> taskList = getAllTasks(executionId, null);
        hiTaskService.insert(taskList);
        deleteByExecutionId(executionId);
    }

    /**
     * 删除所有节点
     *
     * @param executionId 流程执行实例ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByExecutionId(Long executionId) {
        this.baseMapper.delete(
                new LambdaQueryWrapper<PcsRuTask>()
                        .eq(PcsRuTask::getExecutionId, executionId));
    }

    /**
     * 根据节点实例查询待办节点
     *
     * @param executionId  运行实例ID
     * @param deTaskIdList 节点实例ID集合
     * @return 待办节点
     */
    public List<PcsRuTask> getListByDeTasks(Long executionId, List<Long> deTaskIdList) {
        if (CollUtil.isEmpty(deTaskIdList)) {
            return new ArrayList<>();
        }
        return this.baseMapper.selectList(
                new LambdaQueryWrapper<PcsRuTask>().
                        eq(PcsRuTask::getExecutionId, executionId)
                        .in(PcsRuTask::getTaskId, deTaskIdList)
                        .eq(PcsRuTask::getIsEnabled, true));
    }

    /**
     * 反审核待办节点
     *
     * @param execution   运行实例
     * @param allTaskList 节点实例集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void revokeTasks(PcsHiExecution execution, List<PcsDeTask> allTaskList) {
        List<PcsRuTask> ruTaskList = getListByDeTasks(execution.getId(),
                allTaskList.stream().map(PcsDeTask::getId).toList());

        //启用所有待办
        ruAssigneeService.disableForTasks(execution.getId(), ruTaskList.stream().map(PcsRuTask::getId)
                .toList());

        //批量修改待办节点
        for (PcsRuTask ruTask : ruTaskList) {
            PcsDeTask deTask = allTaskList.stream().filter(dt -> dt.getId().equals(ruTask.getTaskId()))
                    .findFirst().orElse(null);
            if (deTask != null
                    && PcsTaskEventEnum.getByCode(deTask.getEvent()) == PcsTaskEventEnum.GATEWAY
                    && PcsGatewayTypeEnum.getByCode(deTask.getGatewayType()) == PcsGatewayTypeEnum.PARALLEL) {
                //并行网关
                //查询并行网关的输入节点
                List<PcsRuTask> doneTasks = getSourceTasks(ruTask);
                if (doneTasks.stream().filter(dt -> dt.getIsEnabled()
                                && PcsTaskStateEnum.getByCode(dt.getTaskState()) == PcsTaskStateEnum.DONE)
                        .count() > 1) {
                    //并行join, 且存在已完成的前置节点，改并行节点状态为未完成
                    ruTask.setTaskState(PcsTaskStateEnum.NONE.getCode());
                    ruTask.setApproveResult(PcsApproveResultEnum.PENDING.getCode());
                    continue;
                }
            }
            //非并行Join网关，直接弃用
            ruTask.setIsEnabled(false);
        }
        this.updateBatchById(ruTaskList);
    }
}

