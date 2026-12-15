package com.huake.erp.workflow.service;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.RecordTimeUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.workflow.entity.PcsDeProcInst;
import com.huake.erp.model.workflow.entity.PcsDeTask;
import com.huake.erp.model.workflow.entity.PcsDeVariable;
import com.huake.erp.model.workflow.entity.PcsFlowParamSetting;
import com.huake.erp.model.workflow.entity.PcsHiAssignee;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.entity.PcsHiFormData;
import com.huake.erp.model.workflow.entity.PcsReModel;
import com.huake.erp.model.workflow.entity.PcsRuAssignee;
import com.huake.erp.model.workflow.entity.PcsRuRevoke;
import com.huake.erp.model.workflow.entity.PcsRuTask;
import com.huake.erp.model.workflow.enums.PcsAbnormalTypeEnum;
import com.huake.erp.model.workflow.enums.PcsApproveResultEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsGatewayTypeEnum;
import com.huake.erp.model.workflow.enums.PcsOperationEnum;
import com.huake.erp.model.workflow.enums.PcsTaskEventEnum;
import com.huake.erp.model.workflow.enums.PcsTaskStateEnum;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.entity.SysUserRole;
import com.huake.erp.user.enums.UserStatusEnum;
import com.huake.erp.user.service.SysOrganizationService;
import com.huake.erp.user.service.SysUserRoleService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.workflow.service.interceptor.PcsExecutionInterceptor;
import com.huake.erp.workflow.service.trigger.PcsExecutionTrigger;
import com.huake.erp.workflow.util.ProcessUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * @author wangkai
 * @since 2023-03-06
 */
@Service
@Slf4j
public class PcsProcessService {

    public static final String REMIND_MESSAGE = "您有新的审批任务抄送信息需要查看。";
    @Resource
    private PcsExecutionTrigger executionTrigger;
    @Resource
    private PcsExecutionInterceptor interceptor;
    @Resource
    private PcsDeProcInstService deProcInstService;
    @Resource
    private PcsHiExecutionService hiExecutionService;
    @Resource
    private PcsRuTaskService ruTaskService;
    @Resource
    private PcsRuAssigneeService ruAssigneeService;
    @Resource
    private PcsDeTaskService deTaskService;
    @Resource
    private PcsDeVariableService deVariableService;
    @Resource
    private PcsHiFormDataService hiFormDataService;
    @Resource
    private PcsRuRevokeService ruRevokeService;
    @Resource
    private PcsReModelService reModelService;
    @Resource
    private PcsHiEventService hiTriggerService;
    @Resource
    private PcsFlowParamSettingService flowParamSettingService;
    @Resource
    private SysOrganizationService organizationService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysUserService userService;
    @Resource
    private SysUserRoleService userRoleService;
    @Resource
    private PcsHiAssigneeService hiAssigneeService;

    /**
     * 发起流程
     *
     * @param param 流程参数
     * @return 流程状态
     */
    @Transactional(rollbackFor = Exception.class)
    public Integer start(PcsSubmitParam param) {
        SecurityUserInfo user = SecurityUtil.getUser();
        log.info("[PcsProcess.start] 开始流程 modelId={}, formId={}, orgId={}", param.getModelId(), param.getFormId(), user.getOrgId());
        //创建运行实例
        RecordTimeUtil.start("Process-start-executionAdd");
        PcsReModel model = reModelService.getBaseMapper().selectByPrimaryKey(param.getModelId(),
                user.getOrgId());
        log.info("[PcsProcess.start] 查询model结果={}", model == null ? "null" : ("id=" + model.getId() + ", billName=" + model.getBillName()));

        PcsHiExecution execution = getPcsHiExecution(param, model, user);
        log.info("[PcsProcess.start] 构建execution instId={}, formId={}", execution.getInstId(), execution.getFormId());
        execution = hiExecutionService.add(execution, param.getBizFormData());
        log.info("[PcsProcess.start] execution已落库 executionId={}, flowState={}", execution.getId(), execution.getFlowState());
        RecordTimeUtil.stop();
        // 保存内置事件
        RecordTimeUtil.start("Process-start-saveEvents");
        saveEvents(execution.getId(), param);
        RecordTimeUtil.stop();
        //添加开始节点
        RecordTimeUtil.start("Process-start-addTask");
        PcsRuTask startTask = ruTaskService.addTask(execution, deTaskService.getStartTask(execution.getInstId()));
        RecordTimeUtil.stop();
        //开始流转
        RecordTimeUtil.start("Process-start-transitions");
        transitions(execution, startTask);
        RecordTimeUtil.stop();
        return execution.getFlowState();
    }

    /**
     * 保存内置事件
     *
     * @param executionId 运行实例ID
     * @param param       流程参数
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveEvents(Long executionId, PcsSubmitParam param) {
        if (CollUtil.isEmpty(param.getEventList())) {
            return;
        }
        param.getEventList().forEach(t -> t.setExecutionId(executionId));
        hiTriggerService.saveBatch(param.getEventList());
    }

    /**
     * 查询流程实例ID
     *
     * @param modelId 模型ID
     * @return 流程实例ID
     */
    public Long getInstId(Long modelId, Long orgId) {
        //查询流程实例
        PcsDeProcInst inst = deProcInstService.getByModelId(modelId, orgId);
        if (inst == null) {
            throw new ServiceException(PcsErrorCode.E4203);
        }
        return inst.getId();
    }

    /**
     * 审核操作
     *
     * @param formId    业务表单ID
     * @param comment   审核意见
     * @param operation 审核方式
     */
    @Transactional(rollbackFor = Exception.class)
    public void approve(Long formId, String comment, Integer operation) {
        if (!PcsOperationEnum.checkCode(operation)) {
            throw new ServiceException(PcsErrorCode.E4204);
        }
        PcsHiExecution execution = hiExecutionService.getByFormId(formId);
        if (Objects.isNull(execution)) {
            throw new ServiceException(PcsErrorCode.E4205);
        }
        //审核操作
        PcsOperationEnum operationEnum = PcsOperationEnum.getByCode(operation);
        if (operationEnum == PcsOperationEnum.AGREE) {
            doAgree(execution, comment);
        } else if (operationEnum == PcsOperationEnum.RETURN) {
            doReturn(execution, comment);
        } else if (operationEnum == PcsOperationEnum.REJECT) {
            doReject(execution, comment);
        } else if (operationEnum == PcsOperationEnum.REVOKED) {
            doRevoke(execution);
        }
        //更新流程最新时间
        hiExecutionService.updateTime(execution.getId());
    }

    /**
     * 查询当前审核人审核意见
     *
     * @param formId            业务表单ID
     * @param approveResultEnum 审核结果枚举
     * @return 审核意见
     */
    public String getCurrentComment(Long formId, Long userId, PcsApproveResultEnum approveResultEnum) {
        PcsHiExecution execution = hiExecutionService.getByFormId(formId);
        if (Objects.isNull(execution)) {
            return "";
        }
        // 尝试从历史记录查询
        List<PcsHiAssignee> hiAssigneeList = hiAssigneeService.getAllForExecution(execution.getId());
        if (CollUtil.isNotEmpty(hiAssigneeList)) {
            return hiAssigneeList.stream()
                    .filter(a -> a.getUserId().equals(userId) && a.getApproveResult().equals(approveResultEnum.getCode()))
                    .max(java.util.Comparator.comparing(a -> a.getApproveTime() == null ? new Date(0) : a.getApproveTime()))
                    .map(PcsHiAssignee::getComment)
                    .orElse("");
        }
        return "";
    }

    /**
     * 查询审核待办任务
     *
     * @param execution 运行实力
     * @return 待办任务
     */
    private List<PcsRuAssignee> getAssigneeList(PcsHiExecution execution) {
        //流程已结束
        if (PcsFlowStateEnum.getByCode(execution.getFlowState()) != PcsFlowStateEnum.PENDING) {
            throw new ServiceException(PcsErrorCode.E4205);
        }
        //查询代办任务
        List<PcsRuAssignee> assigneeList = ruAssigneeService.getPendingForUser(
                execution.getId(), SecurityUtil.getUser().getUserId());
        if (CollUtil.isEmpty(assigneeList)) {
            throw new ServiceException(PcsErrorCode.E4206);
        }
        return assigneeList;
    }

    /**
     * 审核同意
     *
     * @param execution 流程执行实例
     * @param comment   审核意见
     */
    @Transactional(rollbackFor = Exception.class)
    public void doAgree(PcsHiExecution execution, String comment) {
        List<PcsRuAssignee> assigneeList = getAssigneeList(execution);
        PcsRuAssignee assignee = assigneeList.get(0);
        PcsDeTask deTask = deTaskService.getById(assignee.getTaskId());
        if (deTask == null) {
            throw new ServiceException(PcsErrorCode.E4207);
        }
        PcsRuTask task = ruTaskService.getById(assignee.getRTaskId());
        if (task == null) {
            throw new ServiceException(PcsErrorCode.E4208);
        }
        //拦截器
        interceptor.intercepted(execution);
        //前一级用户节点
        List<PcsDeTask> preUserTasks = deTaskService.getPreUserTasks(execution.getInstId(), deTask.getId());
        //移除反审核任务
        ruRevokeService.deleteForTasks(execution.getId(), preUserTasks.stream().map(PcsDeTask::getId)
                .toList());
        //完成代办任务
        assignee.setComment(comment);
        ruAssigneeService.finish(assignee, PcsApproveResultEnum.AGREED);
        //完成代办节点
        if (ruTaskService.finishTask(task, PcsApproveResultEnum.AGREED)) {
            //当前节点处理人是否被系统自动异常转交，如果是，结束流程，否，进入流转。
            SecurityUserInfo userInfo = SecurityUtil.getUser();
            PcsFlowParamSetting pcsFlowParamSetting = flowParamSettingService.getByOrgId(userInfo.getOrgId(), userInfo.getTenantId());

            //进入下一次流转之前，进行抄送，从PcsDeTask解析抄送人，并发送消息提醒
            parseApproverAndSendMessage(deTask.getCcUser(), execution);
            //判断任务为异常转交状态，则审核通过后自动结束流程开关打开情况下
            if (null != task.getIsAutoTransfer() && task.getIsAutoTransfer()
                    && pcsFlowParamSetting.getIsForwardAfterOver()) {
                hiExecutionService.finish(execution, PcsFlowStateEnum.AGREED);
                //流程通过触发器
                executionTrigger.executeAgree(execution);
                //弃用未审核的代办任务
                ruAssigneeService.disablePendingForTask(task.getExecutionId(), task.getId());
                // 查询结束节点
                PcsDeTask endTask = deTaskService.getEndTask(execution.getInstId());
                // 自动同意给结束节点抄送 2026/06/29与凯哥@wangkai沟通
                parseApproverAndSendMessage(endTask.getCcUser(), execution);
            } else {
                //进入流转
                transitions(execution, task);
            }
        }
    }

    private void sendMessage(List<Long> toIdList, String message, PcsHiExecution execution) {
        // 实现发送消息的逻辑
        log.info("Sending message to " + toIdList + ": " + message);

        // 添加提醒
        ProcessUtil.pushTodo(MessageKeyEnum.COPY_MSG, execution, toIdList);
    }

    private void parseApproverAndSendMessage(String json, PcsHiExecution execution) {
        if (StringUtils.isBlank(json)) {
            return;
        }
        try {
            JSONObject jsonObject = JSON.parseObject(json);
            if (Objects.isNull(jsonObject) || jsonObject.isEmpty()) {
                return;
            }
            String type = jsonObject.getString("type");
            if (StringUtils.isBlank(type)) {
                return;
            }
            JSONArray value = jsonObject.getJSONArray("value");

            switch (type) {
                case "author":
                    // 发起人自己
                    sendMessage(Collections.singletonList(execution.getUserId()), REMIND_MESSAGE, execution);
                    break;
                case "user":
                    if (CollUtil.isEmpty(value)) {
                        return;
                    }
                    List<Long> toIdList = new ArrayList<>();
                    // 指定人员，遍历用户ID集合并发送消息
                    for (int i = 0; i < value.size(); i++) {
                        long userId = Long.parseLong(value.getString(i));
                        toIdList.add(userId);
                    }
                    if (CollUtil.isNotEmpty(toIdList)) {
                        sendMessage(toIdList, REMIND_MESSAGE, execution);
                    }
                    break;
                case "role":
                    if (CollUtil.isEmpty(value)) {
                        return;
                    }
                    // 角色，遍历角色ID集合并发送消息
                    for (int i = 0; i < value.size(); i++) {
                        long roleId = Long.parseLong(value.getString(i));
                        List<Long> userIdsForRole = roleIdToUserIdList(roleId);
                        if (CollUtil.isNotEmpty(userIdsForRole)) {
                            sendMessage(userIdsForRole, REMIND_MESSAGE, execution);
                        }
                    }
                    break;
                case "direct_leader":
                    if (CollUtil.isEmpty(value)) {
                        return;
                    }
                    // 直属主管，遍历主管级别集合并发送消息
                    for (int i = 0; i < value.size(); i++) {
                        long level = value.getIntValue(i);
                        List<Long> userIdList = new ArrayList<>();
                        Long deptLeader = ProcessUtil.getDeptLeader(userService.getUserInfoByUserId(execution.getUserId()), execution.getOrgId(), level);
                        if (Objects.nonNull(deptLeader)) {
                            userIdList.add(deptLeader);
                        }
                        if (CollUtil.isNotEmpty(userIdList)) {
                            sendMessage(userIdList, REMIND_MESSAGE, execution);
                        }
                    }
                    break;
                case "branch_leader":
                    if (CollUtil.isEmpty(value)) {
                        return;
                    }
                    // 分管主管，遍历主管级别集合并发送消息
                    for (int i = 0; i < value.size(); i++) {
                        long level = value.getIntValue(i);
                        List<Long> userIdList = new ArrayList<>();
                        Long branchLeader = ProcessUtil.getBranchLeader(userService.getUserInfoByUserId(execution.getUserId()), execution.getOrgId(), level);
                        if (Objects.nonNull(branchLeader)) {
                            userIdList.add(branchLeader);
                        }
                        if (CollUtil.isNotEmpty(userIdList)) {
                            sendMessage(userIdList, REMIND_MESSAGE, execution);
                        }
                    }
                    break;
                default:
                    log.info("Invalid approver type: {}", type);
            }
        } catch (Exception e) {
            log.error("解析抄送配置失败, json={}", json, e);
        }
    }

    private List<Long> roleIdToUserIdList(long roleId) {
        // 将角色ID转换为用户ID列表的逻辑
        // 返回用户ID列表
        List<SysUserRole> generalManagerRoleUser =
                userRoleService.getListByRole(CollUtil.toList(roleId), null);
        return generalManagerRoleUser.stream()
                .map(SysUserRole::getUserId)
                .collect(Collectors.toList());
    }

    /**
     * 审批拒绝 终态
     *
     * @param execution 流程执行实例
     * @param comment   审核意见
     */
    @Transactional(rollbackFor = Exception.class)
    public void doReturn(PcsHiExecution execution, String comment) {
        List<PcsRuAssignee> assigneeList = getAssigneeList(execution);
        for (PcsRuAssignee assignee : assigneeList) {
            //移除反审核任务
            ruRevokeService.deleteAll(execution.getId());
            //完成代办任务
            assignee.setComment(comment);
            ruAssigneeService.finish(assignee, PcsApproveResultEnum.RETURNED);
            //完成代办节点
            PcsRuTask task = ruTaskService.getById(assignee.getRTaskId());
            if (ruTaskService.finishTask(task, PcsApproveResultEnum.RETURNED)) {
                //终止流程并标记为退回状态
                hiExecutionService.finish(execution, PcsFlowStateEnum.RETURNED);
                //流程拒绝触发器
                executionTrigger.executeReturn(execution, comment);
                return;
            }
        }
    }

    /**
     * 审批驳回（非终态）
     *
     * @param execution 流程执行实例
     * @param comment   审核意见
     */
    @Transactional(rollbackFor = Exception.class)
    public void doReject(PcsHiExecution execution, String comment) {
        List<PcsRuAssignee> assigneeList = getAssigneeList(execution);
        for (PcsRuAssignee assignee : assigneeList) {
            //移除反审核任务
            ruRevokeService.deleteAll(execution.getId());
            //完成代办任务
            assignee.setComment(comment);
            ruAssigneeService.finish(assignee, PcsApproveResultEnum.REJECTED);
            //完成代办节点
            PcsRuTask task = ruTaskService.getById(assignee.getRTaskId());
            if (ruTaskService.finishTask(task, PcsApproveResultEnum.REJECTED)) {
                //终止流程并标记为审批驳回状态（终态）
                hiExecutionService.finish(execution, PcsFlowStateEnum.REJECTED);
                //流程驳回触发器
                executionTrigger.executeReject(execution, comment);
                return;
            }
        }
    }


    /**
     * 反审核
     *
     * @param execution 流程执行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void doRevoke(PcsHiExecution execution) {
        //查询反审核任务
        PcsRuRevoke revoke = ruRevokeService.getForUser(execution.getId(), SecurityUtil.getUser().getUserId());

        //查询反审核节点以及之后所有节点
        List<PcsDeTask> allTaskList = deTaskService.getAllAfter(execution.getInstId(), revoke.getTaskId());
        //反审核
        ruTaskService.revokeTasks(execution, allTaskList);
        //删除所有反审核任务
        ruRevokeService.deleteForTask(execution.getId(), revoke.getTaskId());
        //重新流转到重置节点
        PcsDeTask target = deTaskService.getById(revoke.getTaskId());
        List<PcsDeTask> sources = deTaskService.getSourceTasks(execution.getInstId(), target.getId());
        //表单数据
        List<PcsHiFormData> formDataList = hiFormDataService.getByExecutionId(execution.getId());
        AtomicBoolean isAutoTransfer = new AtomicBoolean(false);
        AtomicBoolean hasExclusiveGateway = new AtomicBoolean(false);
        for (PcsDeTask source : sources) {
            transitionOne(execution, source, target, formDataList, isAutoTransfer, hasExclusiveGateway);
        }
    }

    /**
     * 流转控制
     *
     * @param execution 流程执行实例
     * @param ruTask    待办节点
     */
    @Transactional(rollbackFor = Exception.class)
    public void transitions(PcsHiExecution execution, PcsRuTask ruTask) {
        PcsDeTask sourceTask = deTaskService.getById(ruTask.getTaskId());
        //查询下节点
        List<PcsDeTask> targetTasks = deTaskService.getTargetTasks(ruTask.getInstId(), ruTask.getTaskId());
        // 排他网关下，按分支条件优先级排序（数值越大优先级越高）
        if (PcsTaskEventEnum.getByCode(sourceTask.getEvent()) == PcsTaskEventEnum.GATEWAY
                && PcsGatewayTypeEnum.getByCode(sourceTask.getGatewayType()) == PcsGatewayTypeEnum.EXCLUSIVE) {
            targetTasks = targetTasks.stream()
                    .sorted((t1, t2) -> {
                        List<PcsDeVariable> v1 = deVariableService.listForTransition(ruTask.getInstId(), sourceTask.getId(), t1.getId());
                        List<PcsDeVariable> v2 = deVariableService.listForTransition(ruTask.getInstId(), sourceTask.getId(), t2.getId());
                        int p1 = v1.stream().map(v -> v.getPriority() == null ? 0 : v.getPriority()).max(Integer::compareTo).orElse(0);
                        int p2 = v2.stream().map(v -> v.getPriority() == null ? 0 : v.getPriority()).max(Integer::compareTo).orElse(0);
                        int priorityCompare = Integer.compare(p2, p1);
                        // 优先级相等时，按目标任务ID升序，固定顺序
                        if (priorityCompare != 0) {
                            return priorityCompare;
                        }
                        return Long.compare(t1.getId(), t2.getId());
                    })
                    .toList();
        }
        //表单数据
        List<PcsHiFormData> formDataList = hiFormDataService.getByExecutionId(execution.getId());
        AtomicBoolean isAutoTransfer = new AtomicBoolean(false);
        AtomicBoolean hasExclusiveGateway = new AtomicBoolean(false);
        //流转至下个节点
        for (PcsDeTask targetTask : targetTasks) {
            if (transitionOne(execution, sourceTask, targetTask, formDataList, isAutoTransfer, hasExclusiveGateway)) {
                //结束流通
                return;
            }
        }
        if (hasExclusiveGateway.get() && !isAutoTransfer.get()) {
            throw new ServiceException(PcsErrorCode.E4209);
        }
    }

    /**
     * 将异常处理人标识转换为对应的真实用户ID。
     *
     * @param abnormalAssignee 异常处理人标识，可以是admin, gm或者指定用户ID
     * @return 对应的真实用户ID
     */
    public SysUser convertToUserId(String abnormalAssignee) {
        if (abnormalAssignee == null) {
            throw new IllegalArgumentException("Abnormal assignee cannot be null");
        }

        Long userId = -1L;
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        SysUser user = new SysUser();
        switch (abnormalAssignee) {
            case "admin":
                PcsFlowParamSetting pcsFlowParamSetting = flowParamSettingService.getByOrgId(userInfo.getOrgId(), userInfo.getTenantId());
                user.setUserId(pcsFlowParamSetting.getFlowAdmin());
                user.setRealName(pcsFlowParamSetting.getFlowAdminName());
                break;
            case "gm":
                user = organizationService.getOrgGeneralManager(userInfo.getOrgId(), userInfo.getTenantId());
                break;
            default:
                // 尝试将字符串转换为数字，看是否是用户ID
                try {
                    userId = Long.parseLong(abnormalAssignee);
                    user = userService.getUserInfoByUserId(userId);
                    //审批人为空，自动转交指定人员已被禁用或删除  自动转交给总经理
                    if (null == user || (null != user && user.getUserStatus() == UserStatusEnum.DISABLED.getValue())) {
                        user = organizationService.getOrgGeneralManager(userInfo.getOrgId(), userInfo.getTenantId());
                    }
                } catch (NumberFormatException e) {
                    log.error("Invalid abnormal assignee: " + abnormalAssignee);
                }
                break;
        }
        return user;
    }

    /**
     * 源节点流转到目标节点
     *
     * @param execution           流程执行实例
     * @param source              源节点
     * @param target              目标节点
     * @param isAutoTransfer
     * @param hasExclusiveGateway
     * @return false-继续流通， true-结束流通（流程已结束或分支已通过）
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean transitionOne(PcsHiExecution execution,
                                 PcsDeTask source,
                                 PcsDeTask target,
                                 List<PcsHiFormData> formDataList, AtomicBoolean isAutoTransfer, AtomicBoolean hasExclusiveGateway) {
        boolean rsState = false;
        if (PcsTaskEventEnum.getByCode(source.getEvent()) == PcsTaskEventEnum.GATEWAY
                &&
                PcsGatewayTypeEnum.getByCode(source.getGatewayType()) == PcsGatewayTypeEnum.EXCLUSIVE) {
            hasExclusiveGateway.set(true);
            //排他网关
            List<PcsDeVariable> variables = deVariableService.listForTransition(source.getInstId(),
                    source.getId(), target.getId());
            //条件校验通过
            if (!ProcessUtil.checkOut(formDataList, variables)) {
                //未通过,继续流通
                return false;
            }
            rsState = true;
            isAutoTransfer.set(true);
        }
        if (PcsTaskEventEnum.getByCode(target.getEvent()) == PcsTaskEventEnum.END) {
            parseApproverAndSendMessage(target.getCcUser(), execution);
            //结束流程
            log.info("transitionOne 到达结束节点，准备结束流程. executionId={}, formId={}", execution.getId(), execution.getFormId());
            hiExecutionService.finish(execution, PcsFlowStateEnum.AGREED);
            //流程通过触发器
            log.info("transitionOne 准备执行 executeAgree 触发器. executionId={}, formId={}", execution.getId(), execution.getFormId());
            executionTrigger.executeAgree(execution);
            log.info("transitionOne executeAgree 触发器执行完毕. executionId={}, formId={}", execution.getId(), execution.getFormId());

            //结束流通
            return true;
        }
        //添加代办节点
        PcsRuTask targetRuTask = ruTaskService.addTask(execution, target);
        //添加代办任务
        List<PcsRuAssignee> assigneeList = ruAssigneeService.add(targetRuTask);
        if (PcsTaskEventEnum.getByCode(source.getEvent()) == PcsTaskEventEnum.START) {
            //第一个用户节点，自动完成，继续流转
            if (CollUtil.isEmpty(assigneeList)) {
                throw new ServiceException(PcsErrorCode.E3101);
            }
            ruAssigneeService.finish(assigneeList.get(0), PcsApproveResultEnum.AGREED);
            ruTaskService.finishTask(targetRuTask, PcsApproveResultEnum.AGREED);
            transitions(execution, targetRuTask);
            return rsState;
        }
        if (PcsTaskEventEnum.getByCode(target.getEvent()) == PcsTaskEventEnum.GATEWAY
                &&
                PcsTaskStateEnum.getByCode(targetRuTask.getTaskState()) == PcsTaskStateEnum.DONE) {
            //目标为网关节点，且已自动完成，则继续流转
            transitions(execution, targetRuTask);
            return rsState;
        }
        //判断目标节点的审批人是否为空逻辑，如果有且代办任务的审批人为空，则自动处理
        if (CollUtil.isEmpty(assigneeList) && Objects.equals(target.getAbnormalType(), PcsAbnormalTypeEnum.AGREE.getCode())) {
            //未设置审批人，自动同意，继续流转
            return autoAgree(execution, target, targetRuTask, rsState);
        }
        if (CollUtil.isEmpty(assigneeList) && Objects.equals(target.getAbnormalType(), PcsAbnormalTypeEnum.REJECT.getCode())) {
            //未设置审批人，自动拒绝，继续流转
            return autoReject(execution, target, targetRuTask, rsState);
        }
        if (CollUtil.isEmpty(assigneeList) && Objects.equals(target.getAbnormalType(), PcsAbnormalTypeEnum.FORWARD.getCode())) {
            //未设置审批人，自动转交，继续流转
            return autoTranmit(execution, target, targetRuTask, rsState);
        }
        // 审批人为空且未配置异常处理类型(abnormalType)，直接抛出异常避免流程卡死
        // 否则排他网关条件下 rsState=true 会 break 循环，导致单据停留在"审核中"且无待办审核人
        if (CollUtil.isEmpty(assigneeList)) {
            throw new ServiceException(PcsErrorCode.E3101);
        }
        //遍历待办任务集合
        //待办任务处理人如果在本流程实例中已经有过审核通过行为，待办任务直接完成
        //遍历结束后，如果集合不存在未完成的待办任务，执行待办节点完成逻辑（抄送、提醒...继续下次流转）
        boolean isAutoAgreeAll = taskAutoAgree(execution, target, assigneeList, targetRuTask);
        //添加反审核任务
        addRevoke(execution, source);
        // 添加提醒（如果未全部自动同意，则发送待办消息）
        if (!isAutoAgreeAll) {
            List<Long> toIdList = assigneeList.stream()
                    .map(PcsRuAssignee::getUserId)
                    .toList();
            ProcessUtil.pushTodo(MessageKeyEnum.APPROVE_MSG, execution, toIdList);
        }
        return rsState;
    }

    private boolean autoTranmit(PcsHiExecution execution, PcsDeTask target, PcsRuTask targetRuTask, boolean rsState) {
        SysUser user = convertToUserId(target.getAbnormalAssignee());
        PcsRuAssignee assignee = getSystemAssignee(execution, target, targetRuTask);
        assignee.setIsAutoTransfer(true);
        targetRuTask.setIsAutoTransfer(true);
        ruTaskService.updateById(targetRuTask);
        ruAssigneeService.save(assignee);
        this.doTransmit(execution.getFormId(), user.getUserId(), user.getRealName(), assignee, execution, true);
        return rsState;
    }

    private boolean autoReject(PcsHiExecution execution, PcsDeTask target, PcsRuTask targetRuTask, boolean rsState) {
        String comment = "自动拒绝";
        PcsRuAssignee assignee = getSystemAssignee(execution, target, targetRuTask);
        assignee.setApproveResult(PcsApproveResultEnum.REJECTED.getCode());
        assignee.setIsAutoTransfer(true);
        targetRuTask.setIsAutoTransfer(true);
        ruTaskService.updateById(targetRuTask);
        assignee.setComment(comment);
        ruAssigneeService.save(assignee);
        ruAssigneeService.finish(assignee, PcsApproveResultEnum.REJECTED);
        //自动拒绝单签 直接结束流程
        if (ruTaskService.finishTask(targetRuTask, PcsApproveResultEnum.REJECTED)) { //终止流程
            hiExecutionService.finish(execution, PcsFlowStateEnum.REJECTED);
            //流程驳回触发器
            executionTrigger.executeReject(execution, comment);
            //弃用未审核的代办任务
            ruAssigneeService.disablePendingForTask(targetRuTask.getExecutionId(), targetRuTask.getId());
        }
        return rsState;
    }

    private boolean autoAgree(PcsHiExecution execution, PcsDeTask target, PcsRuTask targetRuTask, boolean rsState) {
        String comment = "自动同意";
        PcsRuAssignee assignee = getSystemAssignee(execution, target, targetRuTask);
        assignee.setApproveResult(PcsApproveResultEnum.AGREED.getCode());
        assignee.setIsAutoTransfer(true);
        targetRuTask.setIsAutoTransfer(true);
        ruTaskService.updateById(targetRuTask);
        assignee.setComment(comment);
        ruAssigneeService.save(assignee);
        ruAssigneeService.finish(assignee, PcsApproveResultEnum.AGREED);
        //自动同意单签 记录流转
        ruTaskService.finishTask(targetRuTask, PcsApproveResultEnum.AGREED);
        transitions(execution, targetRuTask);
        return rsState;
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean taskAutoAgree(PcsHiExecution execution, PcsDeTask target, List<PcsRuAssignee> assigneeList, PcsRuTask targetRuTask) {
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        PcsFlowParamSetting pcsFlowParamSetting = flowParamSettingService.getByOrgId(userInfo.getOrgId(), userInfo.getTenantId());
        if (pcsFlowParamSetting.getIsAgreeSameAutoPasses()) {
            for (PcsRuAssignee assignee : assigneeList) {
                boolean isApproved = isApproved(assignee, execution, assignee);
                if (isApproved) {
                    //判断之前是否已手动审核通过（发起人首次出现作为审批节点时不自动通过）
                    //已审核通过，直接完成
                    ruAssigneeService.autoFinish(assignee, PcsApproveResultEnum.AGREED);
                    if (ruTaskService.finishTask(targetRuTask, PcsApproveResultEnum.AGREED)) {
                        transitions(execution, targetRuTask);
                        return true; // 全部自动同意并完成流转
                    }
                }
            }
        }
        return false; // 未全部自动同意
    }

    private PcsRuAssignee getSystemAssignee(PcsHiExecution execution, PcsDeTask target, PcsRuTask targetRuTask) {
        PcsRuAssignee assignee = new PcsRuAssignee();
        assignee.setFormId(execution.getFormId());
        assignee.setInstId(execution.getInstId());
        assignee.setTaskId(target.getId());
        assignee.setExecutionId(execution.getId());
        assignee.setRTaskId(targetRuTask.getId());
        assignee.setUserId(-1L);
        assignee.setUserName("系统");
        assignee.setIsEnabled(true);
        // 延后1秒，避免系统自动审批的操作时间早于发起时间
        Date autoTime = new Date(System.currentTimeMillis() + 1000L);
        assignee.setCreateTime(autoTime);
        return assignee;
    }

    /**
     * 添加反审核任务
     *
     * @param execution 流程执行实例
     * @param source    源节点
     */
    @Transactional(rollbackFor = Exception.class)
    public void addRevoke(PcsHiExecution execution, PcsDeTask source) {
        PcsDeTask startUserTask = deTaskService.getFirstUserTask(execution.getInstId());
        if (source.getId().equals(startUserTask.getId())) {
            return;
        }
        if (PcsTaskEventEnum.getByCode(source.getEvent()) == PcsTaskEventEnum.GATEWAY) {
            //判断是否存在已待节点
            List<PcsDeTask> nextUserTasks = deTaskService.getNextUserTasks(source.getInstId(), source.getId());
            List<PcsRuTask> nextRuTasks = ruTaskService.getListByDeTasks(execution.getId(),
                    nextUserTasks.stream().map(PcsDeTask::getId).toList());
            if (nextRuTasks.stream().noneMatch(nrt ->
                    PcsTaskStateEnum.getByCode(nrt.getTaskState()) == PcsTaskStateEnum.DONE)) {
                List<PcsDeTask> preUserTasks = deTaskService.getPreUserTasks(source.getInstId(), source.getId());
                for (PcsDeTask preUserTask : preUserTasks) {
                    if (!preUserTask.getId().equals(startUserTask.getId())) {
                        ruRevokeService.add(execution, preUserTask);
                    }
                }
            }
        } else {
            ruRevokeService.add(execution, source);
        }
    }

    public void transmit(Long formId, Long transferUserId, String transferUser, Integer code) {
        PcsHiExecution execution = hiExecutionService.getByFormId(formId);
        if (Objects.isNull(execution)) {
            throw new ServiceException(PcsErrorCode.E4205);
        }
        //查询审核待办任务为我自己的
        List<PcsRuAssignee> assigneeList = getAssigneeList(execution);
        //获取我自己的第一个代办任务
        PcsRuAssignee assignee = assigneeList.get(0);
        doTransmit(formId, transferUserId, transferUser, assignee, execution, false);
    }

    @Transactional(rollbackFor = Exception.class)
    public void doTransmit(Long formId, Long transferUserId, String transferUser, PcsRuAssignee assignee, PcsHiExecution execution, boolean isAuto) {
        //1、设置转交状态
        assignee.setTransferUser(transferUser);
        assignee.setTransferUserId(transferUserId);
        assignee.setApproveResult(PcsApproveResultEnum.FORWARD.getCode());
        assignee.setApproveTime(new Date());
        PcsDeTask deTask = deTaskService.getById(assignee.getTaskId());
        PcsRuTask ruTask = ruTaskService.getById(assignee.getRTaskId());

        //2、判断转交人逻辑
        if (!isAuto) {
            //判断转交人是否自己
            if (transferUserId.equals(assignee.getUserId())) {
                throw new ServiceException(PcsErrorCode.E4210);
            }
            SecurityUserInfo userInfo = SecurityUtil.getUser();
            SysUser adminUser = organizationService.getOrgGeneralManager(userInfo.getOrgId(), userInfo.getTenantId());
            //判断转交人是否发起人  如果发起人是总经理则允许转交
            if (!adminUser.getUserId().equals(transferUserId)) {
                if (transferUserId.equals(execution.getUserId())) {
                    throw new ServiceException(PcsErrorCode.E4211);
                }
            }
        }
        //判断转交人是否已经在待办任务中
        //如果转交人在当前节点还有代办任务，则不转交，如果转交人在当前节点处理过代办任务，则自动按之前的结果审批
        List<PcsRuAssignee> pendingAssigneeList = ruAssigneeService.list(new LambdaQueryWrapper<PcsRuAssignee>()
                .eq(PcsRuAssignee::getExecutionId, execution.getId())
                .eq(PcsRuAssignee::getUserId, transferUserId)
                .eq(PcsRuAssignee::getRTaskId, assignee.getRTaskId())
                .eq(PcsRuAssignee::getIsEnabled, true)
                .eq(PcsRuAssignee::getApproveResult, PcsApproveResultEnum.PENDING.getCode()));
        if (CollUtil.isNotEmpty(pendingAssigneeList)) {
            ruAssigneeService.updateById(assignee);
            return;
        }

        //3、添加新代办
        PcsRuAssignee newAssignee = addNewTodo(transferUserId, transferUser, execution, deTask, ruTask);
        //4.判断新代办是否需要自动同意
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        PcsFlowParamSetting pcsFlowParamSetting = flowParamSettingService.getByOrgId(userInfo.getOrgId(), userInfo.getTenantId());
        //5、先持久化旧待办转交状态，避免 transitions 结束后 saveHistory 删除 ru 记录导致更新丢失
        // 系统自动转交时保留系统操作人信息，不覆盖
        if (!isAuto) {
            setAssigneeUser(assignee);
        }
        ruAssigneeService.updateById(assignee);

        if (pcsFlowParamSetting.getIsAgreeSameAutoPasses()) {
            boolean isApproved = isApproved(assignee, execution, newAssignee);
            if (isApproved) {
                //判断之前是否已手动审核通过（发起人首次出现作为审批节点时不自动通过）
                //已审核通过，直接完成
                //使用 autoFinish 避免 setAssigneeUser 覆盖被转交人信息
                ruAssigneeService.autoFinish(newAssignee, PcsApproveResultEnum.AGREED);
                PcsRuTask targetRuTask = ruTaskService.getById(newAssignee.getRTaskId());
                if (ruTaskService.finishTask(targetRuTask, PcsApproveResultEnum.AGREED)) {
                    log.info("doTransmit 自动同意且节点完成，准备执行 transitions. formId={}, executionId={}, taskId={}",
                            formId, execution.getId(), targetRuTask.getId());
                    transitions(execution, targetRuTask);
                    log.info("doTransmit transitions 执行完毕. formId={}, executionId={}, flowState={}",
                            formId, execution.getId(), execution.getFlowState());
                    ProcessUtil.pushTodo(MessageKeyEnum.APPROVE_MSG, execution, Collections.singletonList(transferUserId));
                    return;
                }
            }
        }

        ProcessUtil.pushTodo(MessageKeyEnum.APPROVE_MSG, execution, Collections.singletonList(transferUserId));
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

    private boolean isApproved(PcsRuAssignee assignee, PcsHiExecution execution, PcsRuAssignee newAssignee) {
        LambdaQueryWrapper<PcsRuAssignee> wrapper = new LambdaQueryWrapper<PcsRuAssignee>()
                .eq(PcsRuAssignee::getExecutionId, newAssignee.getExecutionId())
                .ne(PcsRuAssignee::getTaskId, newAssignee.getTaskId())
                .eq(PcsRuAssignee::getUserId, newAssignee.getUserId())
                .eq(PcsRuAssignee::getIsEnabled, true)
                .orderByDesc(PcsRuAssignee::getId);
        // 发起人特殊处理：开始节点后自动完成的首个用户节点不属于发起人的手动审批，
        // 需排除该节点记录，确保发起人首次作为审批节点时（无论直接指定或转交）
        // 不触发自动通过，必须手动审批；发起人完成至少一次手动审批后，后续再次出现才自动通过。
        if (Objects.equals(newAssignee.getUserId(), execution.getUserId())) {
            PcsDeTask firstUserTask = deTaskService.getFirstUserTask(execution.getInstId());
            if (Objects.nonNull(firstUserTask)) {
                wrapper.ne(PcsRuAssignee::getTaskId, firstUserTask.getId());
            }
        }
        List<PcsRuAssignee> ruAssigneeList = ruAssigneeService.list(wrapper);
        return ruAssigneeList.stream()
                .anyMatch(r -> r.getApproveResult().equals(PcsApproveResultEnum.AGREED.getCode()));
    }

    private PcsRuAssignee addNewTodo(Long transferUserId, String transferUser, PcsHiExecution execution, PcsDeTask deTask, PcsRuTask ruTask) {
        PcsRuAssignee newAssignee = new PcsRuAssignee();
        newAssignee.setFormId(execution.getFormId());
        newAssignee.setInstId(execution.getInstId());
        newAssignee.setTaskId(deTask.getId());
        newAssignee.setExecutionId(execution.getId());
        newAssignee.setRTaskId(ruTask.getId());
        newAssignee.setUserId(transferUserId);
        newAssignee.setUserName(transferUser);
        newAssignee.setApproveResult(PcsApproveResultEnum.PENDING.getCode());
        newAssignee.setIsEnabled(true);
        newAssignee.setCreateTime(new Date());
        ruAssigneeService.save(newAssignee);
        return newAssignee;
    }

    /**
     * 获取运行实例ID
     *
     * @param param 参数
     * @param model 模型
     * @param user  当前用户
     * @return 运行实例ID
     */
    private PcsHiExecution getPcsHiExecution(PcsSubmitParam param, PcsReModel model, SecurityUserInfo user) {
        PcsHiExecution execution = new PcsHiExecution();
        execution.setInstId(getInstId(param.getModelId(), user.getOrgId()));
        execution.setUserId(param.getUserId());
        execution.setFormId(param.getFormId());
        execution.setFormCode(param.getFormCode());
        execution.setBillName(StringUtils.defaultIfBlank(param.getBillName(), model.getBillName()));
        execution.setBillType(param.getBillType());
        execution.setSourceBillType(param.getSourceBillType());
        execution.setCreateBy(param.getPreparedBy());
        execution.setCreateName(param.getPreparedName());
        if (Objects.isNull(param.getPreparedBy())) {
            execution.setCreateBy(user.getUserId());
            execution.setCreateName(user.getRealName());
        }
        // 制单人名称为空 设置制单人信息
        if (Objects.nonNull(execution.getCreateBy()) && Objects.isNull(execution.getCreateName())) {
            SysUser us1 = sysUserService.getById(execution.getCreateBy());
            if (Objects.nonNull(us1)) {
                execution.setCreateName(us1.getRealName());
            }
        }
        execution.setDeptId(param.getDeptId());
        execution.setDeptName(param.getDeptName());
        execution.setBillDate(param.getBillDate());
        return execution;
    }
}
