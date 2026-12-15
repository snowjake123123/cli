package com.huake.erp.workflow.service;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsDeTask;
import com.huake.erp.model.workflow.entity.PcsDeTransition;
import com.huake.erp.model.workflow.entity.PcsDeVariable;
import com.huake.erp.model.workflow.entity.PcsHiAssignee;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.entity.PcsHiFormData;
import com.huake.erp.model.workflow.entity.PcsRuAssignee;
import com.huake.erp.model.workflow.enums.PcsApproveResultEnum;
import com.huake.erp.model.workflow.enums.PcsAssigneeTypeEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsGatewayTypeEnum;
import com.huake.erp.model.workflow.enums.PcsTaskEventEnum;
import com.huake.erp.model.workflow.vo.req.PcsLatestApprovalChainReq;
import com.huake.erp.model.workflow.vo.resp.PcsLatestApprovalChainNodeResp;
import com.huake.erp.model.workflow.vo.resp.PcsLatestApprovalChainRecordResp;
import com.huake.erp.model.workflow.vo.resp.PcsLatestApprovalChainResp;
import com.huake.erp.model.workflow.vo.resp.PcsLatestApprovalChainUserResp;
import com.huake.erp.model.workflow.vo.resp.PcsApprovalStageResp;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysAccountService;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.workflow.util.ProcessUtil;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 审批链路查询服务
 *
 * @author lwk
 * @since 2026-05-20
 */
@Service
public class PcsApprovalChainQueryService {

    private static final String NODE_TYPE_INITIATOR = "INITIATOR";
    private static final String NODE_TYPE_APPROVER = "APPROVER";
    private static final String NODE_TYPE_CC = "CC";
    private static final String DISPLAY_NAME_CC_SUFFIX = "-抄送";

    @Resource
    private PcsHiExecutionService hiExecutionService;
    @Resource
    private PcsDeTaskService deTaskService;
    @Resource
    private PcsDeTransitionService deTransitionService;
    @Resource
    private PcsDeVariableService deVariableService;
    @Resource
    private PcsHiFormDataService hiFormDataService;
    @Resource
    private PcsRuAssigneeService ruAssigneeService;
    @Resource
    private PcsHiAssigneeService hiAssigneeService;
    @Resource
    private SysUserService sysUserService;
    @Resource
    private SysAccountService sysAccountService;
    @Resource
    private MessageSource messageSource;
    @Resource
    private I18nConverter i18nConverter;

    public BaseResult<PcsLatestApprovalChainResp> getLatestApprovalChain(PcsLatestApprovalChainReq req) {
        validateReq(req);
        PcsHiExecution execution = hiExecutionService.getByFormId(req.getFormId());
        // 查不到实例流程时按产品约定返回空响应对象，而不是错误码。
        if (Objects.isNull(execution)) {
            return BaseResult.ofSuccess(new PcsLatestApprovalChainResp());
        }
        PcsLatestApprovalChainResp resp = buildApprovalChain(req, execution);
        return BaseResult.ofSuccess(resp);
    }

    /**
     * 查询考勤申请的提交、修改和取消全部审批阶段。
     *
     * @param req 申请主键和考勤申请单据类型
     * @return 按流程开始时间排序的所有阶段
     */
    public BaseResult<List<PcsApprovalStageResp>> getAttendanceApprovalStages(PcsLatestApprovalChainReq req) {
        validateReq(req);
        List<PcsHiExecution> executions = new ArrayList<>();
        // 新流程使用正数 formId；兼容历史取消流程曾以负数 formId 保存的实例。
        List<PcsHiExecution> positiveFormIdHistory = hiExecutionService.getListByFormId(req.getFormId());
        if (positiveFormIdHistory != null) {
            executions.addAll(positiveFormIdHistory);
        }
        Long negativeFormId = -Math.abs(req.getFormId());
        if (!Objects.equals(req.getFormId(), negativeFormId)) {
            List<PcsHiExecution> legacyCancelHistory = hiExecutionService.getListByFormId(negativeFormId);
            if (legacyCancelHistory != null) {
                executions.addAll(legacyCancelHistory);
            }
        }
        List<PcsApprovalStageResp> result = executions.stream()
                .sorted(Comparator.comparing(PcsHiExecution::getStartTime, Comparator.nullsLast(Comparator.naturalOrder())).reversed()
                        .thenComparing(PcsHiExecution::getId))
                .map(this::buildAttendanceStage)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        return BaseResult.ofSuccess(result);
    }

    private PcsApprovalStageResp buildAttendanceStage(PcsHiExecution execution) {
        String stageCode = attendanceStageCode(execution.getBillType(), execution.getFormId());
        if (stageCode == null) {
            return null;
        }
        PcsLatestApprovalChainReq stageReq = new PcsLatestApprovalChainReq();
        stageReq.setFormId(execution.getFormId());
        stageReq.setBillType(execution.getBillType());
        PcsApprovalStageResp stage = new PcsApprovalStageResp();
        stage.setStageCode(stageCode);
        String stageName;
        switch (stageCode) {
            case "EDIT" -> stageName = "修改阶段";
            case "CANCEL" -> stageName = "取消阶段";
            default -> stageName = "提交阶段";
        }
        stage.setStageName(stageName);
        stage.setApprovalChain(buildApprovalChain(stageReq, execution));
        return stage;
    }

    private String attendanceStageCode(Integer billType, Long formId) {
        if (billType == null) {
            return null;
        }
        // 单据编码区间对应五类考勤申请的修改、取消和提交场景。
        if (billType >= 206 && billType <= 210) {
            return "EDIT";
        }
        if ((billType >= 201 && billType <= 205) || (formId != null && formId < 0)) {
            return "CANCEL";
        }
        if (billType >= 193 && billType <= 197) {
            return "SUBMIT";
        }
        return null;
    }

    private void validateReq(PcsLatestApprovalChainReq req) {
        if (Objects.isNull(req)
                || Objects.isNull(req.getFormId())
                || Objects.isNull(req.getBillType())
                || !BizSourceBillTypeEnum.checkValue(req.getBillType())) {
            throw new ServiceException(CommonErrorCode.REQUEST_PARAM_ERROR);
        }
    }

    private PcsLatestApprovalChainResp buildApprovalChain(PcsLatestApprovalChainReq req, PcsHiExecution execution) {
        // 基于最新实例对应的部署链路组装线性审批路径。
        SysUser startUser = sysUserService.getUserInfoByUserId(execution.getUserId());
        Map<Long, PcsDeTask> taskMap = deTaskService.list(new LambdaQueryWrapper<PcsDeTask>()
                        .eq(PcsDeTask::getInstId, execution.getInstId()))
                .stream()
                .collect(Collectors.toMap(PcsDeTask::getId, Function.identity()));
        List<PcsDeTransition> transitions = deTransitionService.list(new LambdaQueryWrapper<PcsDeTransition>()
                .eq(PcsDeTransition::getInstId, execution.getInstId()));
        Map<Long, List<PcsDeTask>> targetTaskMap = buildTargetTaskMap(transitions, taskMap);
        Map<String, List<PcsDeVariable>> transitionVariableMap = buildTransitionVariableMap(execution.getInstId(), transitions, taskMap);
        // 网关判断直接复用实例快照数据
        List<PcsHiFormData> formDataList = hiFormDataService.getByExecutionId(execution.getId());
        PcsDeTask firstUserTask = deTaskService.getFirstUserTask(execution.getInstId());
        Long firstUserTaskId = Objects.nonNull(firstUserTask) ? firstUserTask.getId() : null;
        Map<Long, List<ApprovalRecordHolder>> recordMap = buildRecordContext(execution, firstUserTaskId);
        // 拼接节点
        List<PcsLatestApprovalChainNodeResp> nodeList = new ArrayList<>();
        if (Objects.nonNull(firstUserTask)) {
            nodeList.add(buildInitiatorNode(execution, firstUserTask));
            PcsDeTask currentTask = firstUserTask;
            Set<Long> visitedTaskIds = new HashSet<>();
            visitedTaskIds.add(firstUserTask.getId());
            while (Objects.nonNull(currentTask)) {
                PcsDeTask nextTask = resolveNextTask(currentTask, targetTaskMap, transitionVariableMap,
                        formDataList);
                if (Objects.isNull(nextTask)) {
                    break;
                }
                if (!visitedTaskIds.add(nextTask.getId())) {
                    break;
                }
                if (PcsTaskEventEnum.getByCode(nextTask.getEvent()) == PcsTaskEventEnum.END) {
                    appendCcNode(nodeList, execution, startUser, nextTask);
                    break;
                }
                if (PcsTaskEventEnum.getByCode(nextTask.getEvent()) == PcsTaskEventEnum.USER) {
                    appendUserTaskNodes(nodeList, execution, startUser, nextTask, recordMap);
                }
                currentTask = nextTask;
            }
        }
        // 终态流程裁剪无用节点
        pruneNodesIfTerminalState(nodeList, execution);
        // 先保留撤回时已到达的节点，再清空撤回操作人，避免误显示为审批人及其签名。
        clearWithdrawnApprovers(nodeList);
        // 填充头像
        fillAvatar(nodeList);
        // 只给已有审批记录的人补电子签名，抄送节点没有 latestRecord 不参与。
        fillElectronicSignature(nodeList);
        // 组装返回结果
        PcsLatestApprovalChainResp resp = new PcsLatestApprovalChainResp();
        resp.setExecutionId(execution.getId());
        resp.setInstId(execution.getInstId());
        resp.setFormId(execution.getFormId());
        resp.setBillType(req.getBillType());
        resp.setNodeList(nodeList);
        return resp;
    }

    private Map<Long, List<PcsDeTask>> buildTargetTaskMap(List<PcsDeTransition> transitions, Map<Long, PcsDeTask> taskMap) {
        Map<Long, List<PcsDeTask>> targetTaskMap = new HashMap<>();
        for (PcsDeTransition transition : CollUtil.emptyIfNull(transitions)) {
            PcsDeTask targetTask = taskMap.get(transition.getTargetTaskId());
            if (Objects.isNull(targetTask)) {
                continue;
            }
            targetTaskMap.computeIfAbsent(transition.getSourceTaskId(), key -> new ArrayList<>()).add(targetTask);
        }
        return targetTaskMap;
    }

    private Map<String, List<PcsDeVariable>> buildTransitionVariableMap(Long instId,
                                                                        List<PcsDeTransition> transitions,
                                                                        Map<Long, PcsDeTask> taskMap) {
        Map<String, List<PcsDeVariable>> variableMap = new HashMap<>();
        for (PcsDeTransition transition : CollUtil.emptyIfNull(transitions)) {
            if (!taskMap.containsKey(transition.getTargetTaskId())) {
                continue;
            }
            List<PcsDeVariable> variables = deVariableService.listForTransition(instId,
                    transition.getSourceTaskId(), transition.getTargetTaskId());
            variableMap.put(buildTransitionKey(transition.getSourceTaskId(), transition.getTargetTaskId()), variables);
        }
        return variableMap;
    }

    private Map<Long, List<ApprovalRecordHolder>> buildRecordContext(PcsHiExecution execution, Long firstUserTaskId) {
        // 只挂最新实例的审批记录，避免旧流程记录串入。
        List<PcsRuAssignee> ruAssignees = ruAssigneeService.getAllForExecution(execution.getId());
        List<PcsHiAssignee> hiAssignees = hiAssigneeService.getAllForExecution(execution.getId());
        List<ApprovalRecordHolder> allRecords = new ArrayList<>();
        Locale locale = UserLocaleContextHolder.getLocale();

        for (PcsRuAssignee assignee : CollUtil.emptyIfNull(ruAssignees)) {
            if (isEnabledAssignee(assignee.getIsEnabled(), assignee.getTaskId(), firstUserTaskId)) {
                allRecords.add(buildRecordHolder(assignee, locale));
            }
        }
        for (PcsHiAssignee assignee : CollUtil.emptyIfNull(hiAssignees)) {
            if (isEnabledAssignee(assignee.getIsEnabled(), assignee.getTaskId(), firstUserTaskId)) {
                allRecords.add(buildRecordHolder(assignee, locale));
            }
        }

        Map<Long, List<ApprovalRecordHolder>> listByTask = new HashMap<>();
        allRecords.sort(Comparator
                .comparing(ApprovalRecordHolder::getApproveTime, Comparator.nullsLast(Date::compareTo)));
        for (ApprovalRecordHolder holder : allRecords) {
            listByTask.computeIfAbsent(holder.getTaskId(), key -> new ArrayList<>()).add(holder);
        }
        return listByTask;
    }

    private boolean isEnabledAssignee(Boolean isEnabled, Long taskId, Long firstUserTaskId) {
        return Boolean.TRUE.equals(isEnabled)
                && (Objects.isNull(firstUserTaskId) || !Objects.equals(taskId, firstUserTaskId));
    }

    private boolean isValidApprovedRecord(Integer approveResult, Date approveTime) {
        if (Objects.isNull(approveResult) || Objects.isNull(approveTime)) {
            return false;
        }
        return PcsApproveResultEnum.getByCode(approveResult) != PcsApproveResultEnum.PENDING;
    }

    private ApprovalRecordHolder buildRecordHolder(PcsRuAssignee assignee, Locale locale) {
        AssigneeSnapshot snapshot = new AssigneeSnapshot();
        snapshot.setTaskId(assignee.getTaskId());
        snapshot.setUserId(assignee.getUserId());
        snapshot.setApproveTime(assignee.getApproveTime());
        snapshot.setCreateTime(assignee.getCreateTime());
        snapshot.setUserName(assignee.getUserName());
        snapshot.setApproveResult(assignee.getApproveResult());
        snapshot.setComment(assignee.getComment());
        snapshot.setTransferUserId(assignee.getTransferUserId());
        snapshot.setTransferUser(assignee.getTransferUser());
        snapshot.setIsAutoTransfer(assignee.getIsAutoTransfer());
        return buildRecordHolder(snapshot, locale);
    }

    private ApprovalRecordHolder buildRecordHolder(PcsHiAssignee assignee, Locale locale) {
        AssigneeSnapshot snapshot = new AssigneeSnapshot();
        snapshot.setTaskId(assignee.getTaskId());
        snapshot.setUserId(assignee.getUserId());
        snapshot.setApproveTime(assignee.getApproveTime());
        snapshot.setCreateTime(assignee.getCreateTime());
        snapshot.setUserName(assignee.getUserName());
        snapshot.setApproveResult(assignee.getApproveResult());
        snapshot.setComment(assignee.getComment());
        snapshot.setTransferUserId(assignee.getTransferUserId());
        snapshot.setTransferUser(assignee.getTransferUser());
        snapshot.setIsAutoTransfer(assignee.getIsAutoTransfer());
        return buildRecordHolder(snapshot, locale);
    }

    private ApprovalRecordHolder buildRecordHolder(AssigneeSnapshot snapshot, Locale locale) {
        ApprovalRecordHolder holder = new ApprovalRecordHolder();
        holder.setTaskId(snapshot.getTaskId());
        holder.setUserId(snapshot.getUserId());
        holder.setUserName(snapshot.getUserName());
        holder.setApproveTime(snapshot.getApproveTime());
        holder.setCreateTime(snapshot.getCreateTime());
        holder.setApproveResult(snapshot.getApproveResult());
        holder.setTransferUserId(snapshot.getTransferUserId());
        holder.setTransferUser(snapshot.getTransferUser());
        holder.setIsAutoTransfer(snapshot.getIsAutoTransfer());
        if (isValidApprovedRecord(snapshot.getApproveResult(), snapshot.getApproveTime())) {
            holder.setRecord(buildLatestRecord(snapshot.getUserName(), snapshot.getUserId(), snapshot.getApproveResult(),
                    snapshot.getApproveTime(), snapshot.getComment(), snapshot.getTransferUserId(),
                    snapshot.getTransferUser(), snapshot.getIsAutoTransfer(), locale));
        }
        return holder;
    }

    private PcsLatestApprovalChainRecordResp buildInitiatorRecord(PcsHiExecution execution) {
        Locale locale = UserLocaleContextHolder.getLocale();
        return buildLatestRecord(execution.getUserName(), execution.getUserId(), PcsApproveResultEnum.START.getCode(),
                execution.getStartTime(), null, null, null, null, locale);
    }

    private PcsLatestApprovalChainRecordResp buildLatestRecord(String appUser,
                                                               Long appUserId,
                                                               Integer approveResult,
                                                               Date appTime,
                                                               String comment,
                                                               Long transferUserId,
                                                               String transferUser,
                                                               Boolean isAutoTransfer,
                                                               Locale locale) {
        PcsApproveResultEnum approveResultEnum = PcsApproveResultEnum.getByCode(approveResult);
        PcsLatestApprovalChainRecordResp record = new PcsLatestApprovalChainRecordResp();
        // 系统自动操作时，操作人显示为"系统"
        if (Boolean.TRUE.equals(isAutoTransfer) && CommonConstants.SYSTEM_BY.equals(appUserId)) {
            record.setAppUser(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
        } else {
            record.setAppUser(appUser);
        }
        record.setAppUserId(appUserId);
        record.setAppTime(appTime);
        record.setComment(comment);
        record.setIsAutoTransfer(isAutoTransfer);
        if (Objects.nonNull(transferUserId) && transferUserId > 0) {
            record.setTransferUserInfo(buildUser(transferUserId, StrUtil.blankToDefault(transferUser, StrUtil.EMPTY)));
        } else if (StrUtil.isNotBlank(transferUser)) {
            record.setTransferUserInfo(buildUser(null, transferUser));
        }
        if (Objects.nonNull(approveResultEnum)) {
            record.setAppResultCode(approveResultEnum.getCode());
            record.setAppResult(messageSource.getMessage(approveResultEnum.getI18nKey(), null,
                    approveResultEnum.getDesc(), locale));
        }
        return record;
    }


    private PcsLatestApprovalChainNodeResp buildInitiatorNode(PcsHiExecution execution, PcsDeTask firstUserTask) {
        PcsLatestApprovalChainNodeResp node = new PcsLatestApprovalChainNodeResp();
        node.setNodeType(NODE_TYPE_INITIATOR);
        node.setTaskId(firstUserTask.getId());
        node.setDisplayName(StrUtil.blankToDefault(firstUserTask.getDisplayName(), "发起人"));
        node.setAssigneeType(firstUserTask.getAssigneeType());
        node.setAssigneeNames(execution.getUserName());
        node.setParticipants(Collections.singletonList(buildUser(execution.getUserId(), execution.getUserName())));
        node.setLatestRecord(buildInitiatorRecord(execution));
        return node;
    }

    private void appendUserTaskNodes(List<PcsLatestApprovalChainNodeResp> nodeList,
                                     PcsHiExecution execution,
                                     SysUser startUser,
                                     PcsDeTask task,
                                     Map<Long, List<ApprovalRecordHolder>> recordMap) {
        List<ApprovalRecordHolder> holders = recordMap.getOrDefault(task.getId(), Collections.emptyList());

        PcsAssigneeTypeEnum assigneeTypeEnum = PcsAssigneeTypeEnum.getByCode(task.getAssigneeType());

        if (CollUtil.isEmpty(holders)) {
            // 无审批记录，走原定义解析逻辑
            if (assigneeTypeEnum == PcsAssigneeTypeEnum.COUNTERSIGN) {
                for (PcsLatestApprovalChainUserResp user : resolveUsers(task.getAssignee(), execution, startUser)) {
                    nodeList.add(buildApproverSubNode(task, user, null));
                }
            } else {
                List<PcsLatestApprovalChainUserResp> approvers = resolveUsers(task.getAssignee(), execution, startUser);
                PcsLatestApprovalChainNodeResp node = new PcsLatestApprovalChainNodeResp();
                node.setNodeType(NODE_TYPE_APPROVER);
                node.setTaskId(task.getId());
                node.setDisplayName(task.getDisplayName());
                node.setAssigneeType(task.getAssigneeType());
                node.setAssigneeNames(joinUserNames(approvers));
                node.setPrompt(task.getPrompt());
                node.setParticipants(approvers);
                node.setLatestRecord(null);
                nodeList.add(node);
            }
        } else {
            // 有审批记录
            if (assigneeTypeEnum == PcsAssigneeTypeEnum.OR_SIGN) {
                // 或签：有效动作生成独立节点，待办状态聚合为一个节点
                List<ApprovalRecordHolder> effectiveRecords = new ArrayList<>();
                List<ApprovalRecordHolder> pendingRecords = new ArrayList<>();

                for (ApprovalRecordHolder holder : holders) {
                    if (hasApprovalActivity(holder)) {
                        effectiveRecords.add(holder);
                    } else if (isPendingHolder(holder)) {
                        pendingRecords.add(holder);
                    }
                }

                // 1. 生成所有有效操作节点（如转交、同意、驳回等）
                for (ApprovalRecordHolder holder : effectiveRecords) {
                    nodeList.add(buildApproverSubNode(task, buildUser(holder.getUserId(), holder.getUserName()), holder.getRecord()));
                }

                // 2. 如果还有待办记录，将它们聚合为一个单一节点
                if (CollUtil.isNotEmpty(pendingRecords)) {
                    List<PcsLatestApprovalChainUserResp> pendingParticipants = new ArrayList<>();
                    Set<Long> uniqueUserIds = new HashSet<>();
                    for (ApprovalRecordHolder holder : pendingRecords) {
                        if (Objects.nonNull(holder.getUserId()) && uniqueUserIds.add(holder.getUserId())) {
                            pendingParticipants.add(buildUser(holder.getUserId(), holder.getUserName()));
                        }
                    }

                    PcsLatestApprovalChainNodeResp pendingNode = new PcsLatestApprovalChainNodeResp();
                    pendingNode.setNodeType(NODE_TYPE_APPROVER);
                    pendingNode.setTaskId(task.getId());
                    pendingNode.setDisplayName(task.getDisplayName());
                    pendingNode.setAssigneeType(task.getAssigneeType());
                    pendingNode.setAssigneeNames(joinUserNames(pendingParticipants));
                    pendingNode.setPrompt(task.getPrompt());
                    pendingNode.setParticipants(pendingParticipants);
                    pendingNode.setLatestRecord(null); // 纯待办节点，不需要挂载动作记录
                    nodeList.add(pendingNode);
                }
            } else {
                // 普通和会签：每条记录生成一个独立节点
                for (ApprovalRecordHolder holder : holders) {
                    PcsLatestApprovalChainRecordResp record = holder.getRecord();
                    if (record == null && isPendingHolder(holder)) {
                        record = buildPendingRecord(holder.getUserId(), holder.getUserName());
                    }
                    nodeList.add(buildApproverSubNode(task, buildUser(holder.getUserId(), holder.getUserName()), record));
                }
            }
        }

        appendCcNode(nodeList, execution, startUser, task);
    }

    private void appendCcNode(List<PcsLatestApprovalChainNodeResp> nodeList,
                              PcsHiExecution execution,
                              SysUser startUser,
                              PcsDeTask task) {
        List<PcsLatestApprovalChainUserResp> ccUsers = resolveUsers(task.getCcUser(), execution, startUser);
        if (CollUtil.isEmpty(ccUsers)) {
            return;
        }
        PcsLatestApprovalChainNodeResp ccNode = new PcsLatestApprovalChainNodeResp();
        ccNode.setNodeType(NODE_TYPE_CC);
        ccNode.setTaskId(task.getId());
        ccNode.setDisplayName(StrUtil.blankToDefault(task.getDisplayName(), "审批节点") + DISPLAY_NAME_CC_SUFFIX);
        ccNode.setAssigneeNames(joinUserNames(ccUsers));
        ccNode.setParticipants(ccUsers);
        nodeList.add(ccNode);
    }

    private boolean hasApprovalActivity(ApprovalRecordHolder holder) {
        return isValidApprovedRecord(holder.getApproveResult(), holder.getApproveTime());
    }

    private boolean isPendingHolder(ApprovalRecordHolder holder) {
        return PcsApproveResultEnum.getByCode(holder.getApproveResult()) == PcsApproveResultEnum.PENDING
                || Objects.isNull(holder.getApproveTime());
    }


    private PcsLatestApprovalChainNodeResp buildApproverSubNode(PcsDeTask task,
                                                                PcsLatestApprovalChainUserResp user,
                                                                PcsLatestApprovalChainRecordResp record) {
        PcsLatestApprovalChainNodeResp node = new PcsLatestApprovalChainNodeResp();
        node.setNodeType(NODE_TYPE_APPROVER);
        node.setTaskId(task.getId());
        node.setDisplayName(task.getDisplayName());
        node.setAssigneeType(task.getAssigneeType());
        node.setAssigneeNames(user.getUserName());
        node.setPrompt(task.getPrompt());
        node.setParticipants(Collections.singletonList(user));
        node.setLatestRecord(record);
        return node;
    }

    private PcsLatestApprovalChainRecordResp buildPendingRecord(Long userId, String userName) {
        Locale locale = UserLocaleContextHolder.getLocale();
        return buildLatestRecord(userName, userId, PcsApproveResultEnum.PENDING.getCode(),
                null, null, null, null, null, locale);
    }


    private PcsDeTask resolveNextTask(PcsDeTask sourceTask,
                                      Map<Long, List<PcsDeTask>> targetTaskMap,
                                      Map<String, List<PcsDeVariable>> transitionVariableMap,
                                      List<PcsHiFormData> formDataList) {
        List<PcsDeTask> targetTasks = targetTaskMap.getOrDefault(sourceTask.getId(), Collections.emptyList());
        if (CollUtil.isEmpty(targetTasks)) {
            return null;
        }
        PcsTaskEventEnum sourceEvent = PcsTaskEventEnum.getByCode(sourceTask.getEvent());
        if (sourceEvent == PcsTaskEventEnum.GATEWAY) {
            // 网关只用于裁剪路径，不作为返回节点。
            // 并行网关本次不处理，遇到非排他网关直接停止后续链路。
            if (PcsGatewayTypeEnum.getByCode(sourceTask.getGatewayType()) != PcsGatewayTypeEnum.EXCLUSIVE) {
                return null;
            }
            List<PcsDeTask> matchedTasks = targetTasks.stream()
                    .sorted((left, right) -> {
                        int priorityCmp = Integer.compare(
                                getMaxPriority(transitionVariableMap.get(buildTransitionKey(sourceTask.getId(), right.getId()))),
                                getMaxPriority(transitionVariableMap.get(buildTransitionKey(sourceTask.getId(), left.getId()))));
                        if (priorityCmp != 0) {
                            return priorityCmp;
                        }
                        return Long.compare(left.getId(), right.getId());
                    })
                    .filter(targetTask -> ProcessUtil.checkOut(
                            CollUtil.emptyIfNull(formDataList),
                            CollUtil.emptyIfNull(transitionVariableMap.get(buildTransitionKey(sourceTask.getId(), targetTask.getId())))))
                    .toList();
            if (CollUtil.isEmpty(matchedTasks)) {
                return null;
            }
            return matchedTasks.get(0);
        }
        if (targetTasks.size() != 1) {
            return null;
        }
        return targetTasks.get(0);
    }

    private int getMaxPriority(List<PcsDeVariable> variables) {
        if (CollUtil.isEmpty(variables)) {
            return 0;
        }
        return variables.stream()
                .map(variable -> Objects.isNull(variable.getPriority()) ? 0 : variable.getPriority())
                .max(Integer::compareTo)
                .orElse(0);
    }

    private List<PcsLatestApprovalChainUserResp> resolveUsers(String assigneeJson, PcsHiExecution execution, SysUser startUser) {
        List<Long> userIds = ProcessUtil.getAssigneeIds(assigneeJson, Objects.nonNull(startUser) ? startUser : buildFallbackStartUser(execution));
        if (CollUtil.isEmpty(userIds)) {
            return new ArrayList<>();
        }
        List<SysUser> users = sysUserService.getEnabledUserByIds(userIds);
        if (CollUtil.isEmpty(users)) {
            return new ArrayList<>();
        }
        Map<Long, SysUser> userMap = users.stream().collect(Collectors.toMap(SysUser::getUserId, Function.identity()));
        List<PcsLatestApprovalChainUserResp> respList = new ArrayList<>();
        for (Long userId : userIds) {
            SysUser user = userMap.get(userId);
            if (Objects.isNull(user)) {
                continue;
            }
            respList.add(buildUser(user.getUserId(), user.getRealName()));
        }
        return respList;
    }

    private SysUser buildFallbackStartUser(PcsHiExecution execution) {
        SysUser user = new SysUser();
        user.setUserId(execution.getUserId());
        user.setRealName(execution.getUserName());
        return user;
    }

    private PcsLatestApprovalChainUserResp buildUser(Long userId, String userName) {
        PcsLatestApprovalChainUserResp user = new PcsLatestApprovalChainUserResp();
        user.setUserId(userId);
        user.setUserName(userName);
        return user;
    }

    private String joinUserNames(List<PcsLatestApprovalChainUserResp> users) {
        if (CollUtil.isEmpty(users)) {
            return StrUtil.EMPTY;
        }
        return users.stream()
                .map(PcsLatestApprovalChainUserResp::getUserName)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.joining(","));
    }

    private void fillAvatar(List<PcsLatestApprovalChainNodeResp> nodeList) {
        // 先汇总用户再批量查头像，减少重复调用。
        Set<Long> userIds = new HashSet<>();
        for (PcsLatestApprovalChainNodeResp node : CollUtil.emptyIfNull(nodeList)) {
            collectUserIds(userIds, node.getParticipants());
            PcsLatestApprovalChainRecordResp record = node.getLatestRecord();
            if (Objects.nonNull(record)) {
                if (Objects.nonNull(record.getAppUserId()) && record.getAppUserId() > 0) {
                    userIds.add(record.getAppUserId());
                }
                PcsLatestApprovalChainUserResp transferUser = record.getTransferUserInfo();
                if (Objects.nonNull(transferUser)
                        && Objects.nonNull(transferUser.getUserId())
                        && transferUser.getUserId() > 0) {
                    userIds.add(transferUser.getUserId());
                }
            }
        }
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        Map<Long, String> avatarMap = sysAccountService.getAvatarMapByUserIds(new ArrayList<>(userIds));
        for (PcsLatestApprovalChainNodeResp node : CollUtil.emptyIfNull(nodeList)) {
            for (PcsLatestApprovalChainUserResp user : CollUtil.emptyIfNull(node.getParticipants())) {
                user.setAvatarPath(avatarMap.getOrDefault(user.getUserId(), StrUtil.EMPTY));
            }
            PcsLatestApprovalChainRecordResp record = node.getLatestRecord();
            if (Objects.nonNull(record) && Objects.nonNull(record.getTransferUserInfo())
                    && Objects.nonNull(record.getTransferUserInfo().getUserId())) {
                record.getTransferUserInfo().setAvatarPath(
                        avatarMap.getOrDefault(record.getTransferUserInfo().getUserId(), StrUtil.EMPTY));
            }
        }
    }

    private void fillElectronicSignature(List<PcsLatestApprovalChainNodeResp> nodeList) {
        Set<Long> userIds = new HashSet<>();
        for (PcsLatestApprovalChainNodeResp node : CollUtil.emptyIfNull(nodeList)) {
            PcsLatestApprovalChainRecordResp record = node.getLatestRecord();
            if (Objects.nonNull(record)
                    && Objects.nonNull(record.getAppUserId())
                    && record.getAppUserId() > 0) {
                userIds.add(record.getAppUserId());
            }
        }
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        Map<Long, String> signatureMap = sysUserService.batchGetElectronicSignatureByUserIds(new ArrayList<>(userIds));
        for (PcsLatestApprovalChainNodeResp node : CollUtil.emptyIfNull(nodeList)) {
            PcsLatestApprovalChainRecordResp record = node.getLatestRecord();
            if (Objects.nonNull(record) && Objects.nonNull(record.getAppUserId())) {
                record.setElectronicSignaturePath(StrUtil.nullToDefault(signatureMap.get(record.getAppUserId()), StrUtil.EMPTY));
            }
        }
    }

    private void collectUserIds(Set<Long> userIds, List<PcsLatestApprovalChainUserResp> users) {
        for (PcsLatestApprovalChainUserResp user : CollUtil.emptyIfNull(users)) {
            if (Objects.nonNull(user)
                    && Objects.nonNull(user.getUserId())
                    && user.getUserId() > 0) {
                userIds.add(user.getUserId());
            }
        }
    }

    private void pruneNodesIfTerminalState(List<PcsLatestApprovalChainNodeResp> nodeList, PcsHiExecution execution) {
        if (CollUtil.isEmpty(nodeList) || Objects.isNull(execution) || Objects.isNull(execution.getFlowState())) {
            return;
        }
        Integer flowState = execution.getFlowState();
        if (PcsFlowStateEnum.TERMINAL_FLOW_STATES.contains(flowState)) {
            // 1. 收集所有“实际执行过”的任务 ID，并记录最后一个执行的任务 ID (即发生驳回/取消等终结动作的任务)
            Set<Long> executedTaskIds = new HashSet<>();
            Long lastExecutedTaskId = null;
            for (PcsLatestApprovalChainNodeResp node : nodeList) {
                if (node.getLatestRecord() != null
                        && node.getLatestRecord().getAppResultCode() != null
                        && !Objects.equals(node.getLatestRecord().getAppResultCode(), PcsApproveResultEnum.PENDING.getCode())) {
                    executedTaskIds.add(node.getTaskId());
                    lastExecutedTaskId = node.getTaskId();
                }
            }

            // 2. 如果是正常审核通过，获取最后一个“结束-抄送”节点的 taskId，它也需要保留
            Long endCcTaskId = null;
            if (Objects.equals(flowState, PcsFlowStateEnum.AGREED.getCode()) && !nodeList.isEmpty()) {
                PcsLatestApprovalChainNodeResp lastNode = nodeList.get(nodeList.size() - 1);
                if (Objects.equals(lastNode.getNodeType(), NODE_TYPE_CC)) {
                    endCcTaskId = lastNode.getTaskId();
                }
            }

            // 3. 过滤节点列表，只保留：已执行节点、及符合特定条件的抄送节点
            Long finalEndCcTaskId = endCcTaskId;
            Long finalLastExecutedTaskId = lastExecutedTaskId;
            List<PcsLatestApprovalChainNodeResp> prunedList = nodeList.stream()
                    .filter(node -> {
                        // 分支一：对于审批人/发起人节点，只有有实际审批记录（已执行）才保留
                        if (!Objects.equals(node.getNodeType(), NODE_TYPE_CC)) {
                            return node.getLatestRecord() != null
                                    && node.getLatestRecord().getAppResultCode() != null
                                    && !Objects.equals(node.getLatestRecord().getAppResultCode(), PcsApproveResultEnum.PENDING.getCode());
                        }

                        // 分支二：对于抄送（CC）节点，分流程结束状态进行保留判定：
                        // 1. 正常审核通过：保留已执行任务的抄送，或者最终的结束抄送
                        if (Objects.equals(flowState, PcsFlowStateEnum.AGREED.getCode())) {
                            return executedTaskIds.contains(node.getTaskId())
                                    || Objects.equals(node.getTaskId(), finalEndCcTaskId);
                        }
                        // 2. 异常/驳回终态：仅保留已执行的抄送，但排除掉最后一个终态发生驳回/拒绝任务的抄送
                        return executedTaskIds.contains(node.getTaskId())
                                && !Objects.equals(node.getTaskId(), finalLastExecutedTaskId);
                    })
                    .collect(Collectors.toList());

            nodeList.clear();
            nodeList.addAll(prunedList);
        }
    }

    /**
     * 撤回归档记录仅表示流程结束，不代表节点审批人已审批。
     */
    private void clearWithdrawnApprovers(List<PcsLatestApprovalChainNodeResp> nodeList) {
        for (PcsLatestApprovalChainNodeResp node : nodeList) {
            PcsLatestApprovalChainRecordResp record = node.getLatestRecord();
            if (Objects.equals(node.getNodeType(), NODE_TYPE_APPROVER)
                    && record != null
                    && Objects.equals(record.getAppResultCode(), PcsApproveResultEnum.BACKEND.getCode())) {
                node.setAssigneeNames(null);
                node.setParticipants(Collections.emptyList());
                node.setLatestRecord(null);
            }
        }
    }

    private String buildTransitionKey(Long sourceTaskId, Long targetTaskId) {
        return sourceTaskId + "_" + targetTaskId;
    }


    @lombok.Data
    private static class AssigneeSnapshot {
        private Long taskId;
        private Long userId;
        private String userName;
        private Date approveTime;
        private Date createTime;
        private Integer approveResult;
        private String comment;
        private Long transferUserId;
        private String transferUser;
        private Boolean isAutoTransfer;
    }

    @lombok.Data
    private static class ApprovalRecordHolder {
        private Long taskId;
        private Long userId;
        private String userName;
        private Date approveTime;
        private Date createTime;
        private Integer approveResult;
        private Long transferUserId;
        private String transferUser;
        private Boolean isAutoTransfer;
        private PcsLatestApprovalChainRecordResp record;
    }
}
