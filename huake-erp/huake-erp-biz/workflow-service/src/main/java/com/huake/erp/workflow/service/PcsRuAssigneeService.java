package com.huake.erp.workflow.service;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.workflow.entity.PcsDeTask;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.entity.PcsRuAssignee;
import com.huake.erp.model.workflow.entity.PcsRuTask;
import com.huake.erp.model.workflow.enums.PcsApproveResultEnum;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.workflow.dao.PcsRuAssigneeMapper;
import com.huake.erp.workflow.util.ProcessUtil;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 运行-待办任务：个人的待办任务(PcsRuTask)表服务实现类
 *
 * @author wangkai
 * @since 2023-02-23
 */
@Service("pcsRuAssigneeService")
public class PcsRuAssigneeService extends ServiceImpl<PcsRuAssigneeMapper, PcsRuAssignee> {

    @Resource
    private SysUserService userService;
    @Resource
    private PcsDeTaskService deTaskService;
    @Resource
    @Lazy
    private PcsHiExecutionService hiExecutionService;
    @Resource
    private PcsHiAssigneeService hiAssigneeService;

    /**
     * 添加代办任务
     *
     * @param ruTask 待办节点
     * @return 待办任务
     */
    @Transactional(rollbackFor = Exception.class)
    public List<PcsRuAssignee> add(PcsRuTask ruTask) {
        List<PcsRuAssignee> assigneeList = create(ruTask);
        this.saveBatch(assigneeList);
        return assigneeList;
    }

    /**
     * 完成待办任务
     *
     * @param assignee      待办任务
     * @param approveResult 审核方式
     */
    @Transactional(rollbackFor = Exception.class)
    public void finish(PcsRuAssignee assignee, PcsApproveResultEnum approveResult) {
        // 系统自动操作（审批人为空时的自动同意/自动拒绝）保留系统操作人信息，不覆盖
        if (!Boolean.TRUE.equals(assignee.getIsAutoTransfer()) || !CommonConstants.SYSTEM_BY.equals(assignee.getUserId())) {
            setAssigneeUser(assignee);
        }
        assignee.setApproveResult(approveResult.getCode());
        // 系统自动操作时，操作时间至少比创建时间晚1秒，避免早于发起时间
        if (Boolean.TRUE.equals(assignee.getIsAutoTransfer()) && CommonConstants.SYSTEM_BY.equals(assignee.getUserId())) {
            Date createTime = assignee.getCreateTime();
            Date now = new Date();
            if (Objects.nonNull(createTime) && now.getTime() <= createTime.getTime()) {
                assignee.setApproveTime(new Date(createTime.getTime() + 1000L));
            } else {
                assignee.setApproveTime(now);
            }
        } else {
            assignee.setApproveTime(new Date());
        }
        baseMapper.updateById(assignee);
    }

    /**
     * 自动完成待办任务
     *
     * @param assignee      待办任务
     * @param approveResult 审核方式
     */
    @Transactional(rollbackFor = Exception.class)
    public void autoFinish(PcsRuAssignee assignee, PcsApproveResultEnum approveResult) {
        assignee.setApproveResult(approveResult.getCode());
        assignee.setApproveTime(new Date());
        baseMapper.updateById(assignee);
    }

    private void setAssigneeUser(PcsRuAssignee assignee) {
        SecurityUserInfo user = SecurityUtil.getUser();
        if (Objects.nonNull(user.getOriginalUser())) {
            assignee.setUserName(user.getOriginalUser().getRealName());
            assignee.setUserId(user.getOriginalUser().getUserId());
        } else {
            assignee.setUserName(user.getRealName());
            assignee.setUserId(user.getUserId());
        }
    }

    /**
     * 生成代办任务
     *
     * @param ruTask 待办节点
     * @return 待办任务
     */
    private List<PcsRuAssignee> create(PcsRuTask ruTask) {
        PcsHiExecution execution = hiExecutionService.getById(ruTask.getExecutionId());
        PcsDeTask deTask = deTaskService.getById(ruTask.getTaskId());
        //查询参与人
        List<Long> userIdList = ProcessUtil.getAssigneeIds(deTask.getAssignee(),
                userService.getUserInfoByUserId(execution.getUserId()));
        List<SysUser> userList = userService.getEnabledUserByIds(userIdList);
        List<PcsRuAssignee> assigneeList = new ArrayList<>();
        CollUtil.emptyIfNull(userList).forEach(user -> {
            PcsRuAssignee assignee = new PcsRuAssignee();
            assignee.setFormId(execution.getFormId());
            assignee.setInstId(execution.getInstId());
            assignee.setTaskId(deTask.getId());
            assignee.setExecutionId(execution.getId());
            assignee.setRTaskId(ruTask.getId());
            assignee.setUserId(user.getUserId());
            assignee.setUserName(user.getRealName());
            assignee.setApproveResult(PcsApproveResultEnum.PENDING.getCode());
            assignee.setIsEnabled(true);
            assignee.setCreateTime(new Date());
            assigneeList.add(assignee);
        });
        return assigneeList;
    }

    /**
     * 查询当前用户待办任务
     *
     * @param executionId 流程运行实例
     * @param userId      用户id
     * @return true-可审核 false-不可审核
     */
    public List<PcsRuAssignee> getPendingForUser(Long executionId, Long userId) {
        return this.baseMapper.selectList(
                new LambdaQueryWrapper<PcsRuAssignee>()
                        .eq(PcsRuAssignee::getExecutionId, executionId)
                        .eq(PcsRuAssignee::getUserId, userId)
                        .eq(PcsRuAssignee::getApproveResult, PcsApproveResultEnum.PENDING.getCode())
                        .eq(PcsRuAssignee::getIsEnabled, true));
    }


    /**
     * 查询当前代办节点的指定状态待办任务数量
     *
     * @param executionId 流程运行实例
     * @param rTaskId     代办节点id
     * @return true-可审核 false-不可审核
     */
    public Long countResultForTask(Long executionId, Long rTaskId, PcsApproveResultEnum approveResult) {
        return this.baseMapper.selectCount(
                new LambdaQueryWrapper<PcsRuAssignee>()
                        .eq(PcsRuAssignee::getExecutionId, executionId)
                        .eq(PcsRuAssignee::getRTaskId, rTaskId)
                        .eq(PcsRuAssignee::getApproveResult, approveResult.getCode())
                        .eq(PcsRuAssignee::getIsEnabled, true));
    }


    /**
     * 查询流程运行实例的所有任务
     *
     * @param executionId 流程执行实例ID
     * @return 任务
     */
    public List<PcsRuAssignee> getAllForExecution(Long executionId) {
        return this.baseMapper.selectList(
                new QueryWrapper<PcsRuAssignee>()
                        .eq("execution_id", executionId)
                        .orderBy(true, true,
                                "IF(ISNULL(approve_time),1,0), approve_time, create_time "));
    }

    /**
     * 转存历史
     *
     * @param executionId 流程执行实例ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveHistory(Long executionId) {
        List<PcsRuAssignee> assigneeList = getAllForExecution(executionId);
        hiAssigneeService.insert(assigneeList);
        deleteByExecutionId(executionId);
    }

    public void saveCancelHistory(Long executionId) {
        List<PcsRuAssignee> assigneeList = getAllForExecution(executionId);

        // 遍历处理审核时间为空的数据
        if (assigneeList != null && !assigneeList.isEmpty()) {
            Date currentTime = new Date(); // 获取当前时间
            for (PcsRuAssignee assignee : assigneeList) {
                // 检查审核时间是否为空
                if (assignee.getApproveTime() == null) {
                    assignee.setApproveTime(currentTime); // 补充当前时间
                    assignee.setApproveResult(4); // 设置审核结果为撤销审核
                    setAssigneeUser(assignee);
                }
            }
        }

        hiAssigneeService.insert(assigneeList);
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
                new LambdaQueryWrapper<PcsRuAssignee>()
                        .eq(PcsRuAssignee::getExecutionId, executionId));
    }

    /**
     * 弃用节点的所有待处理任务
     *
     * @param executionId 流程执行实例ID
     * @param rTaskId     待办节点
     */
    @Transactional(rollbackFor = Exception.class)
    public void disablePendingForTask(Long executionId, Long rTaskId) {
        try {
            baseMapper.update(
                    new LambdaUpdateWrapper<PcsRuAssignee>()
                            .eq(PcsRuAssignee::getExecutionId, executionId)
                            .eq(PcsRuAssignee::getRTaskId, rTaskId)
                            .eq(PcsRuAssignee::getApproveResult, PcsApproveResultEnum.PENDING.getCode())
                            .eq(PcsRuAssignee::getIsEnabled, true)
                            .set(PcsRuAssignee::getIsEnabled, false));
        } catch (Exception e) {
            log.error("弃用节点的所有待处理任务", e);
        }
    }

    /**
     * 弃用节点的所有任务
     *
     * @param executionId 流程执行实例ID
     * @param rTaskIdList 待办节点
     */
    @Transactional(rollbackFor = Exception.class)
    public void disableForTasks(Long executionId, List<Long> rTaskIdList) {
        if (CollUtil.isEmpty(rTaskIdList)) {
            return;
        }
        baseMapper.update(
                new LambdaUpdateWrapper<PcsRuAssignee>()
                        .eq(PcsRuAssignee::getExecutionId, executionId)
                        .in(PcsRuAssignee::getRTaskId, rTaskIdList)
                        .eq(PcsRuAssignee::getIsEnabled, true)
                        .set(PcsRuAssignee::getIsEnabled, false));
    }

    /**
     * 查询业务单据中我的审批状态
     *
     * @param formIdList 业务单据ID
     * @param userId     当前用户id
     * @return 我的审批状态
     */
    public List<PcsRuAssignee> listPcsHiAssigneeByFormIdList(List<Long> formIdList, Long userId) {
        return baseMapper.selectEnabledListByFormIdList(formIdList, userId);
    }
}

