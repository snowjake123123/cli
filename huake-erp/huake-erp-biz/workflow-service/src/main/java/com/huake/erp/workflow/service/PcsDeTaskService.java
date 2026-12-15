package com.huake.erp.workflow.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.workflow.entity.PcsDeTask;
import com.huake.erp.model.workflow.enums.PcsTaskEventEnum;
import com.huake.erp.workflow.dao.PcsDeTaskMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * @author wangkai
 * @since 2023-02-23
 */
@Slf4j
@Service("pcsDeTaskService")
public class PcsDeTaskService extends ServiceImpl<PcsDeTaskMapper, PcsDeTask> {

    /**
     * 查询开始节点
     *
     * @param instId 流程实例ID
     * @return 开始节点
     */
    public PcsDeTask getStartTask(Long instId) {
        List<PcsDeTask> startTaskList = baseMapper.selectList(
                new LambdaQueryWrapper<PcsDeTask>()
                        .eq(PcsDeTask::getInstId, instId)
                        .eq(PcsDeTask::getEvent, PcsTaskEventEnum.START.getCode()));
        // 部署数据异常（历史空部署）：节点表无数据时直接取首元素会抛 IndexOutOfBoundsException，转为明确业务提示
        if (CollUtil.isEmpty(startTaskList)) {
            log.warn("审批流程部署数据缺失，开始节点为空，instId：{}", instId);
            throw new ServiceException(PcsErrorCode.E4226);
        }
        return startTaskList.get(0);
    }


    /**
     * 查询目标节点的所有源节点
     *
     * @param instId       流程实例ID
     * @param targetTaskId 目标节点ID
     * @return 节点集合
     */
    public List<PcsDeTask> getSourceTasks(Long instId, Long targetTaskId) {
        return baseMapper.getSourceTasks(instId, targetTaskId);
    }


    /**
     * 查询源节点的所有目标节点
     *
     * @param instId       流程实例ID
     * @param sourceTaskId 源节点ID
     * @return 节点集合
     */
    public List<PcsDeTask> getTargetTasks(Long instId, Long sourceTaskId) {
        return baseMapper.getTargetTasks(instId, sourceTaskId);
    }


    /**
     * 删除实例下所有
     *
     * @param instIdList 流程实例ID集合
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteByInst(List<Long> instIdList) {
        if (CollUtil.isEmpty(instIdList)) {
            return;
        }
        this.remove(new LambdaQueryWrapper<PcsDeTask>().in(PcsDeTask::getInstId, instIdList));
    }

    /**
     * 查询指定节点之后的所有节点(包含指定节点)
     *
     * @param instId 流程实例ID
     * @param taskId 节点实例ID
     * @return 节点实例集合
     */
    public List<PcsDeTask> getAllAfter(Long instId, Long taskId) {
        return baseMapper.getAllAfter(instId, taskId);
    }


    /**
     * 查询指定节点的前一级用户节点
     *
     * @param instId 流程实例ID
     * @param taskId 节点实例ID
     * @return 节点实例集合
     */
    public List<PcsDeTask> getPreUserTasks(Long instId, Long taskId) {
        return baseMapper.getPreUserTasks(instId, taskId);
    }

    /**
     * 查询指定节点的后一级用户节点
     *
     * @param instId 流程实例ID
     * @param taskId 节点实例ID
     * @return 节点实例集合
     */
    public List<PcsDeTask> getNextUserTasks(Long instId, Long taskId) {
        return baseMapper.getNextUserTasks(instId, taskId);
    }


    /**
     * 查询流程实例的第一个用户节点
     *
     * @param instId 流程实例ID
     * @return 节点实例
     */
    public PcsDeTask getFirstUserTask(Long instId) {
        return baseMapper.getFirstUserTask(instId);
    }

    /**
     * 查询流程实例的结束节点
     *
     * @param instId 流程实例ID
     * @return 节点实例
     */
    public PcsDeTask getEndTask(Long instId) {
        return baseMapper.getEndTask(instId);
    }

}

