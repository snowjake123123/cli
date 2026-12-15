package com.huake.erp.workflow.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.workflow.entity.PcsDeTask;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.entity.PcsRuRevoke;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.workflow.dao.PcsRuRevokeMapper;
import com.huake.erp.workflow.util.ProcessUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * @author wangkai
 * @since 2023-03-08
 */
@Service
public class PcsRuRevokeService extends ServiceImpl<PcsRuRevokeMapper, PcsRuRevoke> {

    @Resource
    private SysUserService sysUserService;

    /**
     * 查询用户反审核任务
     *
     * @param executionId 运行实例ID
     * @param userId      用户ID
     * @return 反审核任务
     */
    public PcsRuRevoke getForUser(Long executionId, Long userId) {
        PcsRuRevoke revoke = baseMapper.selectOne(new LambdaQueryWrapper<PcsRuRevoke>()
                .eq(PcsRuRevoke::getExecutionId, executionId)
                .eq(PcsRuRevoke::getUserId, userId));
        if (Objects.isNull(revoke)) {
            throw new ServiceException(PcsErrorCode.E1131);
        }
        return revoke;
    }


    /**
     * 查询节点的反审核任务
     *
     * @param executionId 运行实例ID
     * @param taskId      节点实例ID
     * @return 反审核任务
     */
    public List<PcsRuRevoke> getForTask(Long executionId, Long taskId) {
        return baseMapper.selectList(new LambdaQueryWrapper<PcsRuRevoke>()
                .eq(PcsRuRevoke::getExecutionId, executionId)
                .eq(PcsRuRevoke::getTaskId, taskId));
    }

    /**
     * 添加反审核任务
     *
     * @param execution 流程执行实例
     * @param task      反审核的源节点实例
     * @return 反审核任务
     */
    @Transactional(rollbackFor = Exception.class)
    public List<PcsRuRevoke> add(PcsHiExecution execution, PcsDeTask task) {
        Date time = new Date();
        //查询参与人
        List<Long> userIdList = ProcessUtil.getAssigneeIds(task.getAssignee(),
                sysUserService.getUserInfoByUserId(execution.getUserId()));
        List<SysUser> userList = sysUserService.getUserByIds(userIdList);
        List<PcsRuRevoke> existsList = baseMapper.selectList(
                new LambdaQueryWrapper<PcsRuRevoke>()
                        .eq(PcsRuRevoke::getExecutionId, execution.getId())
                        .eq(PcsRuRevoke::getTaskId, task.getId()));
        List<Long> existsUser = existsList.stream().map(PcsRuRevoke::getUserId).toList();
        List<PcsRuRevoke> revokeList = new ArrayList<>();
        CollUtil.emptyIfNull(userList).forEach(user -> {
            if (!existsUser.contains(user.getUserId())) {
                PcsRuRevoke revoke = new PcsRuRevoke();
                revoke.setInstId(execution.getInstId());
                revoke.setExecutionId(execution.getId());
                revoke.setTaskId(task.getId());
                revoke.setUserId(user.getUserId());
                revoke.setUserName(user.getRealName());
                revoke.setCreateTime(time);
                revokeList.add(revoke);
            }
        });
        this.saveBatch(revokeList);
        return revokeList;
    }

    /**
     * 删除所有反审核任务
     *
     * @param executionId 运行实例ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteAll(Long executionId) {
        baseMapper.delete(new LambdaQueryWrapper<PcsRuRevoke>()
                .eq(PcsRuRevoke::getExecutionId, executionId));
    }

    /**
     * 删除指定节点反审核任务
     *
     * @param executionId 运行实例ID
     * @param taskId      节点实例ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteForTask(Long executionId, Long taskId) {
        baseMapper.delete(new LambdaQueryWrapper<PcsRuRevoke>()
                .eq(PcsRuRevoke::getExecutionId, executionId)
                .eq(PcsRuRevoke::getTaskId, taskId));
    }

    /**
     * 删除指定节点反审核任务
     *
     * @param executionId 运行实例ID
     * @param taskIdList  节点实例ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteForTasks(Long executionId, List<Long> taskIdList) {
        if (CollUtil.isEmpty(taskIdList)) {
            return;
        }
        baseMapper.delete(new LambdaQueryWrapper<PcsRuRevoke>()
                .eq(PcsRuRevoke::getExecutionId, executionId)
                .in(PcsRuRevoke::getTaskId, taskIdList));
    }
}
