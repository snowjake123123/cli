package com.huake.erp.workflow.service;

import cn.hutool.core.codec.Base64Decoder;
import cn.hutool.core.codec.Base64Encoder;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.ListUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ReqParamUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.i18n.convert.I18nConverter;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.MessageKeyEnum;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsDeTask;
import com.huake.erp.model.workflow.entity.PcsHiAssignee;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.entity.PcsRuAssignee;
import com.huake.erp.model.workflow.entity.PcsRuRevoke;
import com.huake.erp.model.workflow.entity.PcsRuTask;
import com.huake.erp.model.workflow.enums.PcsApproveResultEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsGatewayTypeEnum;
import com.huake.erp.model.workflow.enums.PcsTaskEventEnum;
import com.huake.erp.model.workflow.vo.dto.PcsDeProcInstVo;
import com.huake.erp.model.workflow.vo.dto.PcsFormStateVo;
import com.huake.erp.model.workflow.vo.dto.PcsTaskVo;
import com.huake.erp.model.workflow.vo.dto.bpmn.BpmnProcess;
import com.huake.erp.model.workflow.vo.req.PcsDoneListReq;
import com.huake.erp.model.workflow.vo.req.PcsMyApplyListReq;
import com.huake.erp.model.workflow.vo.req.PcsTodoListReq;
import com.huake.erp.model.workflow.vo.resp.PcsAppRecordDetailResp;
import com.huake.erp.model.workflow.vo.resp.PcsAppRecordResp;
import com.huake.erp.model.workflow.vo.resp.PcsDoneListResp;
import com.huake.erp.model.workflow.vo.resp.PcsMyApplyListResp;
import com.huake.erp.model.workflow.vo.resp.PcsOperationVo;
import com.huake.erp.model.workflow.vo.resp.PcsTodoListResp;
import com.huake.erp.model.workflow.vo.resp.PcsTodoTaskAssigneeResp;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.user.entity.SysUser;
import com.huake.erp.user.service.SysUserService;
import com.huake.erp.workflow.dao.PcsHiExecutionMapper;
import com.huake.erp.workflow.util.BpmnBuildUtil;
import com.huake.erp.workflow.util.BpmnParseUtil;
import com.huake.erp.workflow.util.ProcessUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 历史-流程详细信息(PcsHiDetail)表服务实现类
 *
 * @author wangkai
 * @since 2023-02-23
 */
@Slf4j
@Service("pcsHiExecutionService")
public class PcsHiExecutionService extends ServiceImpl<PcsHiExecutionMapper, PcsHiExecution> {

    @Resource
    private SysUserService userService;
    @Resource
    private PcsHiFormDataService hiFormDataService;
    @Resource
    private PcsDeTaskService deTaskService;
    @Resource
    private PcsRuRevokeService ruRevokeService;
    @Resource
    private PcsRuTaskService ruTaskService;
    @Resource
    private PcsHiTaskService hiTaskService;
    @Resource
    private PcsRuAssigneeService ruAssigneeService;
    @Resource
    private PcsHiAssigneeService hiAssigneeService;
    @Resource
    private PcsDeProcInstService procInstService;
    @Resource
    private MessageSource messageSource;
    @Resource
    private I18nConverter i18nConverter;

    /**
     * 添加流程运行实例
     *
     * @param req         流程运行实例
     * @param bizFormData 业务单据对象
     * @return 运行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public <T> PcsHiExecution add(PcsHiExecution req, T bizFormData) {
        PcsHiExecution execution = add(req);
        hiFormDataService.insert(execution.getInstId(), execution.getId(), bizFormData);
        return execution;
    }

    /**
     * 添加流程运行实例
     *
     * @param execution 流程运行实例
     * @return 运行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsHiExecution add(PcsHiExecution execution) {
        if (exists(execution.getFormId())) {
            throw new ServiceException(PcsErrorCode.E1003);
        }
        baseMapper.update(new LambdaUpdateWrapper<PcsHiExecution>()
                .eq(PcsHiExecution::getFormId, execution.getFormId())
                .set(PcsHiExecution::getIsEnabled, false));
        SecurityUserInfo userInfo = SecurityUtil.getUser();
        Date time = new Date();
        execution.setStartTime(time);
        execution.setUpdateTime(time);
        if (Objects.isNull(execution.getUserId())) {
            if (Objects.nonNull(userInfo.getOriginalUser())) {
                execution.setUserId(userInfo.getOriginalUser().getUserId());
                execution.setUserName(userInfo.getOriginalUser().getRealName());
            } else {
                execution.setUserId(userInfo.getUserId());
                execution.setUserName(userInfo.getRealName());
            }
        } else {
            SysUser user = userService.getUserInfoByUserId(execution.getUserId());
            if (Objects.isNull(user)) {
                throw new ServiceException(PcsErrorCode.E1002);
            }
            execution.setUserName(user.getRealName());
        }
        execution.setIsEnabled(true);
        execution.setFlowState(PcsFlowStateEnum.PENDING.getCode());
        execution.setOrgId(userInfo.getOrgId());
        try {
            this.baseMapper.insert(execution);
        } catch (Exception e) {
            log.error("save execution error", e);
            throw new ServiceException(PcsErrorCode.E1001);
        }
        return execution;
    }

    /**
     * 完成流程
     *
     * @param execution 流程执行实例
     * @param flowState 流程状态
     */
    @Transactional(rollbackFor = Exception.class)
    public void finish(PcsHiExecution execution, PcsFlowStateEnum flowState) {
        Date time = new Date();
        execution.setUpdateTime(time);
        execution.setEndTime(time);
        execution.setFlowState(flowState.getCode());
        if (flowState == PcsFlowStateEnum.CANCELED) {
            execution.setIsEnabled(false);
        }
        baseMapper.updateById(execution);
        //转存历史
        saveHistory(execution);
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancel(PcsHiExecution execution, PcsFlowStateEnum flowState) {
        Date time = new Date();
        execution.setUpdateTime(time);
        execution.setEndTime(time);
        execution.setFlowState(flowState.getCode());
        if (flowState == PcsFlowStateEnum.CANCELED) {
            execution.setIsEnabled(false);
        }
        baseMapper.updateById(execution);
        //转存取消历史
        saveCancelHistory(execution);
    }

    /**
     * 弃用流程：将审核驳回的流程改为未提交
     *
     * @param execution 流程执行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void disable(PcsHiExecution execution) {
        execution.setIsEnabled(false);
        baseMapper.updateById(execution);
    }

    /**
     * 撤回流程：写入撤销审核记录
     * <p>历史/迁移数据可能没有流程执行实例（无 pcs_hi_execution 记录），此时无流程可撤，
     * 跳过记录直接返回，由业务侧自行完成单据状态回退。</p>
     *
     * @param formId 业务表单ID
     */
    public void insertBackend(Long formId) {
        PcsHiExecution execution = getByFormId(formId);
        if (Objects.isNull(execution)) {
            log.warn("insertBackend skip: no workflow execution for formId = {}（历史/迁移数据无流程实例）", formId);
            return;
        }
        Date currentTime = new Date(); // 获取当前时间
        PcsRuAssignee assignee = new PcsRuAssignee();
        assignee.setExecutionId(execution.getId());
        assignee.setFormId(execution.getFormId());
        assignee.setInstId(execution.getInstId());
        assignee.setIsEnabled(true);
        assignee.setCreateTime(currentTime);
        assignee.setApproveTime(currentTime); // 补充当前时间
        assignee.setApproveResult(4); // 设置审核结果为撤销审核
        setAssigneeUser(assignee);
        hiAssigneeService.insert(assignee);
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
     * 弃用流程
     *
     * @param formId 表单ID
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> disable(Long formId) {
        PcsHiExecution execution = getByFormId(formId);
        if (Objects.isNull(execution)) {
            return BaseResult.ofFail(AdminErrorCode.PROCESS_DOES_NOT_EXIST_AND_CANNOT_DEPRECATED);
        }
        // 检查流程是否已完成（审核通过、审批拒绝为终态；审批驳回可重新提交，不算终态）
        Integer flowState = execution.getFlowState();
        if (!PcsFlowStateEnum.AGREED.getCode().equals(flowState)
                && !PcsFlowStateEnum.RETURNED.getCode().equals(flowState)
                && !PcsFlowStateEnum.REJECTED.getCode().equals(flowState)) {
            return BaseResult.ofFail(AdminErrorCode.PROCESS_IS_NOT_COMPLETED_AND_CANNOT_DEPRECATED);
        }
        disable(execution);
        return BaseResult.ofSuccess();
    }

    /**
     * 取消流程
     *
     * @param formId 表单ID
     * @return 结果
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Object> cancel(Long formId) {
        PcsHiExecution execution = getByFormId(formId);
        if (Objects.isNull(execution)) {
            return BaseResult.ofFail(AdminErrorCode.PROCESS_DOES_NOT_EXIST_AND_CANNOT_CANCELLED);
        }
        if (PcsFlowStateEnum.getByCode(execution.getFlowState()) != PcsFlowStateEnum.PENDING) {
            return BaseResult.ofFail(AdminErrorCode.PROCESS_HAS_ENDED_AND_CANNOT_CANCELLED);
        }
//        if (isStartApprove(execution)) {
//            return BaseResult.ofFail("流程已在审核中，无法取消");
//        }
        cancel(execution, PcsFlowStateEnum.CANCELED);
        return BaseResult.ofSuccess();
    }

    /**
     * 判断表单流程是否已开始审核
     * 判断依据：第一个节点之后
     *
     * @param execution 执行实例
     * @return true-已开始 false-未开始
     */
    public boolean isStartApprove(PcsHiExecution execution) {
        PcsDeTask deTask = deTaskService.getFirstUserTask(execution.getInstId());
        List<PcsDeTask> deTaskList = deTaskService.getNextUserTasks(deTask.getInstId(), deTask.getId());
        List<PcsRuTask> taskList = ruTaskService.getListByDeTasks(execution.getId(),
                deTaskList.stream().map(PcsDeTask::getId).toList());
        return taskList.stream().anyMatch(a ->
                PcsApproveResultEnum.getByCode(a.getApproveResult()) == PcsApproveResultEnum.AGREED
                        || PcsApproveResultEnum.getByCode(a.getApproveResult()) == PcsApproveResultEnum.REJECTED);
    }

    /**
     * 转存历史
     *
     * @param execution 流程执行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void saveHistory(PcsHiExecution execution) {
        ruTaskService.saveHistory(execution.getId());
        ruAssigneeService.saveHistory(execution.getId());
    }

    @Transactional(rollbackFor = Exception.class)
    public void saveCancelHistory(PcsHiExecution execution) {
        ruTaskService.saveHistory(execution.getId());
        ruAssigneeService.saveCancelHistory(execution.getId());
    }

    /**
     * 根据业务表单ID查询运行实例
     *
     * @param formId 业务表单ID
     * @return 运行实例
     */
    public PcsHiExecution getByFormId(Long formId) {
        List<PcsHiExecution> list = this.baseMapper.selectList(
                new LambdaQueryWrapper<PcsHiExecution>()
                        .eq(PcsHiExecution::getFormId, formId)
                        .eq(PcsHiExecution::getIsEnabled, true));
        if (list.size() > 1) {
            throw new ServiceException(PcsErrorCode.E4212);
        } else if (list.isEmpty()) {
            log.info("get execution empty formId = {}", formId);
            return null;
        }
        return list.get(0);
    }

    public List<PcsHiExecution> getListByFormId(Long formId) {
        List<PcsHiExecution> list = this.baseMapper.selectList(
                new LambdaQueryWrapper<PcsHiExecution>()
                        .eq(PcsHiExecution::getFormId, formId));
        if (list.isEmpty()) {
            log.info("get execution empty formId = {}", formId);
            return null;
        }
        return list;
    }

    /**
     * 更新流程时间
     *
     * @param id 流程执行实例ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void updateTime(Long id) {
        this.update(new LambdaUpdateWrapper<PcsHiExecution>()
                .set(PcsHiExecution::getUpdateTime, new Date())
                .eq(PcsHiExecution::getId, id));
    }

    /**
     * 判断业务表单是否存在有效的历史流程
     * 审核中、审核通过、审批拒绝才算；审批驳回的可以重新发起
     *
     * @param formId 业务表单ID
     * @return 实例数
     */
    public boolean exists(Long formId) {
        List<Integer> flowStates = new ArrayList<>();
        flowStates.add(PcsFlowStateEnum.AGREED.getCode());
        flowStates.add(PcsFlowStateEnum.PENDING.getCode());
        flowStates.add(PcsFlowStateEnum.RETURNED.getCode());
        return this.baseMapper.exists(
                new LambdaQueryWrapper<PcsHiExecution>()
                        .eq(PcsHiExecution::getFormId, formId)
                        .in(PcsHiExecution::getFlowState, flowStates)
                        .eq(PcsHiExecution::getIsEnabled, true));
    }

    /**
     * 查询表单流程状态
     *
     * @param formIdList 表单ID
     * @return 状态集合
     */
    public List<PcsFormStateVo> listFormState(List<Long> formIdList) {
        return baseMapper.listFormState(formIdList);
    }

    /**
     * 查询BPMN
     *
     * @param formId 表单ID
     * @return BPMN
     */
    public BaseResult<String> getBpmn(Long formId) {
        PcsHiExecution execution = getByFormId(formId);
        if (execution == null) {
            return BaseResult.ofFail(AdminErrorCode.THE_FORM_ID_DOES_NOT_EXIST);
        }
        PcsDeProcInstVo inst = procInstService.getWithBpmn(execution.getInstId());
        if (Objects.isNull(inst.getBpmn())) {
            return BaseResult.ofFail(AdminErrorCode.BPMN_IS_EMPTY);
        }
        String bpmn = Base64Decoder.decodeStr(new String(inst.getBpmn(), StandardCharsets.UTF_8));
        BpmnProcess bpmnProcess = BpmnParseUtil.parse(bpmn);

        List<PcsTaskVo> tasks = new ArrayList<>();
        if (PcsFlowStateEnum.getByCode(execution.getFlowState()) == PcsFlowStateEnum.PENDING) {
            tasks.addAll(ruTaskService.getAllTasksWithBpmnId(
                    execution.getId()));
        } else {
            tasks.addAll(hiTaskService.getAllTasksWithBpmnId(
                    execution.getId()));
        }
        setBpmnResults(tasks, bpmnProcess);

        String bpmnWithState = BpmnBuildUtil.build(bpmnProcess).asXML();
        return BaseResult.ofSuccess(Base64Encoder.encode(bpmnWithState));
    }

    /**
     * 设置BPMN活动状态
     *
     * @param tasks       节点
     * @param bpmnProcess bpmn流程对象
     */
    private void setBpmnResults(List<PcsTaskVo> tasks, BpmnProcess bpmnProcess) {
        //已完成节点 审核通过/审核驳回
        List<String> doneBpmnIds = tasks.stream().filter(t ->
                        PcsApproveResultEnum.getByCode(t.getApproveResult()) != PcsApproveResultEnum.PENDING)
                .map(PcsTaskVo::getBpmnId).toList();
        //待审核节点
        List<String> pendingBpmnIds = tasks.stream().filter(t ->
                        PcsApproveResultEnum.getByCode(t.getApproveResult()) == PcsApproveResultEnum.PENDING)
                .map(PcsTaskVo::getBpmnId).toList();
        //已驳回节点
        List<String> rejectBpmnIds = tasks.stream().filter(
                        t -> PcsApproveResultEnum.getByCode(t.getApproveResult()) == PcsApproveResultEnum.REJECTED)
                .map(PcsTaskVo::getBpmnId).toList();

        bpmnProcess.getTasks().stream().filter(t -> !"sequenceFlow".equalsIgnoreCase(t.getTag()))
                .forEach(bpmnTask -> {
                    if (doneBpmnIds.contains(bpmnTask.getId())) {
                        bpmnTask.setDone(1);
                        bpmnTask.setResult(PcsApproveResultEnum.AGREED.getCode());
                    }
                    if (pendingBpmnIds.contains(bpmnTask.getId())) {
                        bpmnTask.setResult(PcsApproveResultEnum.PENDING.getCode());
                    }
                    if (rejectBpmnIds.contains(bpmnTask.getId())) {
                        bpmnTask.setResult(PcsApproveResultEnum.REJECTED.getCode());
                    }
                });
        bpmnProcess.getTasks().stream().filter(t -> "sequenceFlow".equalsIgnoreCase(t.getTag())).forEach(flow -> {
            if (doneBpmnIds.contains(flow.getSourceRef())
                    && (doneBpmnIds.contains(flow.getTargetRef())
                    || pendingBpmnIds.contains(flow.getTargetRef()))) {
                flow.setDone(1);
            }
        });
    }


    /**
     * 查询流程详细
     *
     * @param formId 表单ID
     * @return 结果
     */
    public BaseResult<Map<String, Object>> getDetail(Long formId) {
        Map<String, Object> activity = new LinkedHashMap<>();

        PcsHiExecution execution = getByFormId(formId);
        if (execution == null) {
            return BaseResult.ofSuccess(activity);
        }
        //当前活动状态
        List<PcsRuTask> taskList = ruTaskService.getAllTasks(execution.getId(), true);
        if (CollUtil.isEmpty(taskList)) {
            return BaseResult.ofSuccess(activity);
        }
        List<PcsDeTask> deTaskList = deTaskService.listByIds(taskList.stream().map(PcsRuTask::getTaskId)
                .collect(Collectors.toSet()));
        List<PcsRuAssignee> assigneeList = ruAssigneeService.getAllForExecution(execution.getId());

        AtomicInteger taskIndex = new AtomicInteger(1);
        taskList.forEach(task -> activity.putAll(
                getDetailTask(deTaskList, task, assigneeList,
                        execution, taskIndex)));

        //失效节点
        return BaseResult.ofSuccess(activity);
    }


    private Map<String, Object> getDetailTask(List<PcsDeTask> deTaskList,
                                              PcsRuTask task,
                                              List<PcsRuAssignee> assigneeList,
                                              PcsHiExecution execution,
                                              AtomicInteger taskIndex) {
        Map<String, Object> activity = new LinkedHashMap<>();
        String taskName = getTaskName(deTaskList, task);
        Map<String, Object> jobMap = getTaskJobs(assigneeList, task);
        List<PcsRuRevoke> revokeList = ruRevokeService.getForTask(execution.getId(), task.getTaskId());
        Map<String, Object> vkM = new LinkedHashMap<>();
        AtomicInteger vkIndex = new AtomicInteger(1);
        revokeList.forEach(v -> vkM.put(vkIndex.getAndIncrement() + ".", v.getUserName()));
        Map<String, Object> ct = new LinkedHashMap<>();
        ct.put("待办审核", jobMap);
        ct.put("反审核", vkM);
        activity.put(taskIndex.getAndIncrement() + "." + taskName, ct);
        return activity;
    }

    /**
     * 节点名称
     *
     * @param deTaskList 节点实例
     * @param task       待办节点
     * @return 名称
     */
    private String getTaskName(List<PcsDeTask> deTaskList, PcsRuTask task) {
        PcsDeTask deTask = deTaskList.stream().filter(dt -> dt.getId().equals(task.getTaskId())).findAny().orElse(null);
        if (deTask == null) {
            return "";
        }
        String taskName = deTask.getDisplayName();
        if (PcsTaskEventEnum.getByCode(deTask.getEvent()) == PcsTaskEventEnum.GATEWAY) {
            if (PcsGatewayTypeEnum.getByCode(deTask.getGatewayType()) == PcsGatewayTypeEnum.EXCLUSIVE) {
                taskName = "排他网关";
            } else if (PcsGatewayTypeEnum.getByCode(deTask.getGatewayType()) == PcsGatewayTypeEnum.PARALLEL) {
                taskName = "并行网关";
            }
        }
        return taskName;
    }

    /**
     * 节点任务
     *
     * @param assigneeList 任务
     * @param task         节点
     * @return 结果
     */
    private Map<String, Object> getTaskJobs(List<PcsRuAssignee> assigneeList, PcsRuTask task) {
        List<PcsRuAssignee> jobs = assigneeList.stream().filter(a -> a.getRTaskId().equals(task.getId()))
                .toList();
        Map<String, Object> jobMap = new LinkedHashMap<>();
        AtomicInteger jobIndex = new AtomicInteger(1);
        jobs.forEach(job -> {
            String result = "已失效";
            if (Boolean.TRUE.equals(job.getIsEnabled())) {
                if (PcsApproveResultEnum.getByCode(job.getApproveResult()) == PcsApproveResultEnum.AGREED) {
                    result = "同意";
                } else if (PcsApproveResultEnum.getByCode(job.getApproveResult()) == PcsApproveResultEnum.REJECTED) {
                    result = "驳回";
                } else if (PcsApproveResultEnum.getByCode(job.getApproveResult()) == PcsApproveResultEnum.PENDING) {
                    result = "未审核";
                }
            }
            jobMap.put(jobIndex.getAndIncrement() + "." + job.getUserName(), result);
        });
        return jobMap;
    }

    /**
     * 查询操作权限
     *
     * @param formId 表单ID
     * @return 操作权限
     */
    public BaseResult<PcsOperationVo> getOperationForUser(Long formId) {
        SecurityUserInfo user = SecurityUtil.getUser();
        PcsOperationVo operationVo = baseMapper.getOperation(formId, user.getUserId());
        operationVo.setCancelable(1);
        PcsHiExecution execution = getByFormId(formId);
        setReason(execution, operationVo);

        // 加强空值检查
        if (Objects.isNull(execution)
                || Objects.isNull(execution.getUserId())
                || Objects.isNull(execution.getCreateBy())
                || PcsFlowStateEnum.getByCode(execution.getFlowState()) != PcsFlowStateEnum.PENDING) {
            operationVo.setCancelable(0);
            return BaseResult.ofSuccess(operationVo);
        }

        // 再进行用户匹配判断
        if (!user.getUserId().equals(execution.getUserId()) &&
                !user.getUserId().equals(execution.getCreateBy())) {
            operationVo.setCancelable(0);
            return BaseResult.ofSuccess(operationVo);
        }
        return BaseResult.ofSuccess(operationVo);
    }

    /**
     * 查询审核记录
     *
     * @param formId 表单ID
     * @return 审核记录
     */
    public BaseResult<List<PcsAppRecordResp>> getAppRecords(Long formId) {
        return BaseResult.ofSuccess(getAppDataRecords(formId));
    }

    /**
     * 查询审核记录
     *
     * @param formId 表单ID
     * @return 审核记录
     */
    public List<PcsAppRecordResp> getAppDataRecords(Long formId) {
        return getAppDataRecordDetails(formId).stream()
                .map(this::toAppRecordResp)
                .collect(Collectors.toList());
    }

    /**
     * 查询审核记录内部详情
     *
     * @param formId 表单ID
     * @return 审核记录内部详情
     */
    public List<PcsAppRecordDetailResp> getAppDataRecordDetails(Long formId) {
        List<PcsHiExecution> executionList = getListByFormId(formId);
        if (CollectionUtils.isEmpty(executionList)) {
            return ListUtil.empty();
        }

        List<PcsAppRecordDetailResp> allRecords = new ArrayList<>();
        Locale locale = UserLocaleContextHolder.getLocale();

        // 遍历所有流程实例
        for (PcsHiExecution execution : executionList) {
            PcsDeTask firstUserTask = deTaskService.getFirstUserTask(execution.getInstId());
            Long firstUserTaskId = Objects.nonNull(firstUserTask) ? firstUserTask.getId() : null;
            // 1. 获取当前流程实例的所有任务（包括当前和历史）
            List<PcsTaskVo> ruTasks = ruTaskService.getAllTasksWithBpmnId(execution.getId());
            List<PcsTaskVo> hiTasks = hiTaskService.getAllTasksWithBpmnId(execution.getId());
            Map<Long, String> taskMap = Stream.concat(ruTasks.stream(), hiTasks.stream())
                    .collect(Collectors.toMap(
                            PcsTaskVo::getTaskId,
                            PcsTaskVo::getDisplayName,
                            (existing, replacement) -> replacement // 任务ID冲突时取后者
                    ));

            // 2. 获取当前流程实例的所有审核记录（包括当前和历史）
            List<PcsRuAssignee> ruAssignees = ruAssigneeService.getAllForExecution(execution.getId());
            List<PcsHiAssignee> hiAssignees = hiAssigneeService.getAllForExecution(execution.getId());

            // 3. 转换并合并当前流程实例的所有有效记录
            List<PcsAppRecordDetailResp> records = new ArrayList<>();
            // 显式补发起记录，避免复用第一条审核记录导致实际审批记录丢失
            records.add(buildStartRecord(execution, locale));
            // 处理当前审核记录
            if (CollectionUtils.isNotEmpty(ruAssignees)) {
                List<PcsAppRecordDetailResp> ruRecords = ruAssignees.stream()
                        .filter(PcsRuAssignee::getIsEnabled)
                        .filter(a -> !isStartTaskRecord(a.getTaskId(), firstUserTaskId))
                        .map(a -> addRecord(a, taskMap, locale))
                        .toList();
                records.addAll(ruRecords);
            }

            // 处理历史审核记录
            if (CollectionUtils.isNotEmpty(hiAssignees)) {
                List<PcsAppRecordDetailResp> hiRecords = hiAssignees.stream()
                        .filter(PcsHiAssignee::getIsEnabled)
                        .filter(a -> a.getApproveResult() != PcsApproveResultEnum.PENDING.getCode())
                        .filter(a -> !isStartTaskRecord(a.getTaskId(), firstUserTaskId))
                        .map(a -> addRecord(a, taskMap, locale))
                        .toList();
                records.addAll(hiRecords);
            }

            // 排他网关直达结束节点时，不会生成审核人记录，这里补一条系统通过记录
            if (records.size() == 1
                    && PcsFlowStateEnum.getByCode(execution.getFlowState()) == PcsFlowStateEnum.AGREED) {
                records.add(buildAutoAgreeRecord(execution, locale));
            }

            // 将当前流程实例的记录添加到总记录列表
            allRecords.addAll(records);
        }

        // 4. 待审核(PENDING)记录置顶，其余按审核时间倒序（最新的在前）：
        //    待审核记录(approveResultCode=0)始终排在最前；
        //    已审核记录按 appTime 倒序排列在其下方；
        //    发起记录(START, 审核时间最早)排在最末，确保倒序展示正确反映操作先后顺序。
        allRecords.sort((r1, r2) -> {
            int p1 = pendingRank(r1);
            int p2 = pendingRank(r2);
            if (p1 != p2) {
                return p1 - p2;
            }
            // 同组内：待审核组内部按创建时间倒序，保持稳定顺序
            Date t1 = r1.getAppTime();
            Date t2 = r2.getAppTime();
            if (t1 == null && t2 == null) {
                return startLastRank(r1) - startLastRank(r2);
            }
            if (t1 == null) {
                return 1;
            }
            if (t2 == null) {
                return -1;
            }
            int cmp = t2.compareTo(t1);
            if (cmp != 0) {
                return cmp;
            }
            return startLastRank(r1) - startLastRank(r2);
        });
        return allRecords;
    }

    /**
     * 转换成前端响应记录，避免输出内部流程字段
     *
     * @param detail 审核记录内部详情
     * @return 前端审核记录
     */
    private PcsAppRecordResp toAppRecordResp(PcsAppRecordDetailResp detail) {
        PcsAppRecordResp record = new PcsAppRecordResp();
        record.setDisplayName(detail.getDisplayName());
        record.setCreateTime(detail.getCreateTime());
        record.setAppTime(detail.getAppTime());
        record.setAppUser(detail.getAppUser());
        record.setAppUserId(detail.getAppUserId());
        record.setAppResult(detail.getAppResult());
        record.setComment(detail.getComment());
        record.setTransferUser(detail.getTransferUser());
        return record;
    }

    /**
     * 是否为发起节点记录
     *
     * @param taskId          当前任务ID
     * @param firstUserTaskId 发起节点任务ID
     * @return true-发起节点记录
     */
    private boolean isStartTaskRecord(Long taskId, Long firstUserTaskId) {
        return Objects.nonNull(firstUserTaskId) && Objects.equals(taskId, firstUserTaskId);
    }

    /**
     * 发起记录排序权重：发起记录(START)返回1（优先级低、倒序时排在最后），其余返回0。
     * 用于审核时间相同时保证发起记录作为最早的发起事件排在最后，确保倒序展示正确。
     */
    private int startLastRank(PcsAppRecordDetailResp record) {
        return PcsApproveResultEnum.START.getCode().equals(record.getApproveResultCode()) ? 1 : 0;
    }

    /**
     * 待审核记录排序权重：待审核(PENDING)记录返回0（置顶），其余返回1（排在待审核下方）。
     */
    private int pendingRank(PcsAppRecordDetailResp record) {
        return PcsApproveResultEnum.PENDING.getCode().equals(record.getApproveResultCode()) ? 0 : 1;
    }

    /**
     * 构建发起记录
     *
     * @param execution 流程实例
     * @param locale    语言
     * @return 发起记录
     */
    private PcsAppRecordDetailResp buildStartRecord(PcsHiExecution execution, Locale locale) {
        PcsAppRecordDetailResp record = new PcsAppRecordDetailResp();
        record.setCreateTime(execution.getStartTime());
        record.setAppTime(execution.getStartTime());
        record.setAppUser(execution.getUserName());
        record.setAppUserId(execution.getUserId());
        record.setAppResult(messageSource.getMessage(PcsApproveResultEnum.START.getI18nKey(), null,
                PcsApproveResultEnum.START.getDesc(), locale));
        record.setApproveResultCode(PcsApproveResultEnum.START.getCode());
        record.setExecutionId(execution.getId());
        return record;
    }

    /**
     * 构建系统自动通过记录
     *
     * @param execution 流程实例
     * @param locale    语言
     * @return 自动通过记录
     */
    private PcsAppRecordDetailResp buildAutoAgreeRecord(PcsHiExecution execution, Locale locale) {
        PcsAppRecordDetailResp record = new PcsAppRecordDetailResp();
        Date appTime = Objects.nonNull(execution.getEndTime()) ? execution.getEndTime() : execution.getUpdateTime();
        record.setCreateTime(execution.getStartTime());
        record.setAppTime(appTime);
        record.setAppUser(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
        record.setAppUserId(CommonConstants.SYSTEM_BY);
        record.setAppResult(messageSource.getMessage(PcsApproveResultEnum.AGREED.getI18nKey(), null,
                PcsApproveResultEnum.AGREED.getDesc(), locale));
        record.setApproveResultCode(PcsApproveResultEnum.AGREED.getCode());
        record.setExecutionId(execution.getId());
        return record;
    }


    /**
     * 查询审核记录
     *
     * @param formId 表单ID
     * @return 审核记录
     */
    public BaseResult<List<PcsAppRecordResp>> getAllAppRecords(Long formId) {
        List<PcsAppRecordResp> list = baseMapper.getAllAppRecords(formId, "#{employee}");
        list.forEach(r -> r.setAppResult(PcsApproveResultEnum.getByCode(Integer.parseInt(r.getAppResult())).getDesc()));
        return BaseResult.ofSuccess(list);
    }

    /**
     * 查询待办任务列表
     *
     * @param req 查询条件
     * @return 查询结果
     */
    public BaseResult<Page<PcsTodoListResp>> listTodo(PcsTodoListReq req) {
        // 格式化时间
        ReqParamUtil.formatDateRange(req);
        // 设置代办人=当前登录人
        req.setTodoId(SecurityUtil.getUser().getUserId());
        Page<PcsTodoListResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<PcsTodoListResp> pageRs = baseMapper.listTodo(req, page);
        Locale locale = UserLocaleContextHolder.getLocale();
        String systemCreator = i18nConverter.convertConstant(CommonConstants.SYSTEM_PREPARED, locale);
        pageRs.getRecords().forEach(r -> {
            r.setFlowStateText(i18nConverter.convertConstant(PcsFlowStateEnum.getByCode(r.getFlowState()).getI18nKey(), locale));
            if (!Objects.equals(r.getBillType(), BizSourceBillTypeEnum.CUSTOM_FORM_APPLY.getValue())
                    || StringUtils.isBlank(r.getBillName())) {
                r.setBillName(i18nConverter.convertConstant(r.getBillType(), locale));
            }
            if (Objects.equals(r.getCreateBy(), CommonConstants.SYSTEM_BY)) {
                r.setCreateName(systemCreator);
            }
        });
        return BaseResult.ofSuccess(pageRs);
    }


    /**
     * 查询已办任务列表
     *
     * @param req 查询条件
     * @return 查询结果
     */
    public BaseResult<Page<PcsDoneListResp>> listDone(PcsDoneListReq req) {
        // 格式化时间
        ReqParamUtil.formatDateRange(req);
        // 设置已办人=当前登录人
        Long userId = SecurityUtil.getUser().getUserId();
        req.setDoneId(userId);
        Page<PcsDoneListResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<PcsDoneListResp> pageRs = baseMapper.listDone(req, page);
        Locale locale = UserLocaleContextHolder.getLocale();
        pageRs.getRecords().forEach(r -> {
            r.setFlowStateText(i18nConverter.convertConstant(PcsFlowStateEnum.getByCode(r.getFlowState()).getI18nKey(), locale));
            r.setBillName(resolveBillName(r.getBillType(), r.getBillName(), locale));
        });
        // 设置我的审批状态
        handlerMyFlowState(pageRs.getRecords(), userId, locale);
        return BaseResult.ofSuccess(pageRs);
    }

    /**
     * 查询我的申请列表
     *
     * @param req 查询条件
     * @return 查询结果
     */
    public BaseResult<Page<PcsMyApplyListResp>> listMyApply(PcsMyApplyListReq req) {
        // 格式化时间
        ReqParamUtil.formatDateRange(req);
        // 设置发起人=当前登录人
        req.setUserId(SecurityUtil.getUser().getUserId());
        Page<PcsMyApplyListResp> page = new Page<>(req.getPageNum(), req.getPageSize());
        Page<PcsMyApplyListResp> pageRs = baseMapper.listMyApply(req, page);
        Locale locale = UserLocaleContextHolder.getLocale();
        pageRs.getRecords().forEach(r -> {
            r.setFlowStateText(PcsFlowStateEnum.getByCode(r.getFlowState()).getDesc());
            r.setBillName(resolveBillName(r.getBillType(), r.getBillName(), locale));
        });
        return BaseResult.ofSuccess(pageRs);
    }

    /**
     * 单据类型列展示口径：非自定义表单统一展示单据类型名称
     * <p>项目方案等单据流程登记时 bill_name 存的是业务标题，直接展示会让「单据类型」列显示成业务名称，
     * 与待我审批列表口径保持一致；自定义表单保留其表单名称。</p>
     *
     * @param billType 单据类型
     * @param billName 单据名称
     * @param locale   语言环境
     * @return 展示用单据名称
     */
    public String resolveBillName(Integer billType, String billName, Locale locale) {
        if (Objects.equals(billType, BizSourceBillTypeEnum.CUSTOM_FORM_APPLY.getValue()) && StringUtils.isNotBlank(billName)) {
            return billName;
        }
        return i18nConverter.convertConstant(billType, locale);
    }

    /**
     * 催办
     *
     * @param formId 单据ID
     * @return 结果
     */
    public BaseResult<Object> remind(Long formId) {
        PcsHiExecution execution = getByFormId(formId);
        List<PcsTodoTaskAssigneeResp> todoTaskAssignees = this.baseMapper.listTodoTaskAssignee(formId);
        List<Long> toIdList = todoTaskAssignees.stream()
                .map(PcsTodoTaskAssigneeResp::getTodoUserId)
                .toList();
        ProcessUtil.pushTodo(MessageKeyEnum.APPROVE_URGING_MSG, execution, toIdList, true);
        return BaseResult.ofSuccess();
    }

    /**
     * 设置提示信息
     *
     * @param operationVo 操作信息
     */
    public void setPrompt(PcsOperationVo operationVo) {
        operationVo.setPrompt(StringUtils.EMPTY);
        if (Objects.isNull(operationVo.getTaskId())) {
            return;
        }
        PcsDeTask pcsDeTask = deTaskService.getById(operationVo.getTaskId());
        String prompt = Objects.isNull(pcsDeTask) ? StringUtils.EMPTY : pcsDeTask.getPrompt();
        operationVo.setPrompt(prompt);
    }

    public void setReason(PcsHiExecution execution, PcsOperationVo operationVo) {
        operationVo.setApprovalReason("无审核权限");
        operationVo.setRevocableReason("无反审核权限");
        if (Objects.isNull(execution)) {
            operationVo.setApprovalReason("单据未提交，无法审核");
            operationVo.setRevocableReason("单据未提交，无法反审核");
            operationVo.setCancelableReason("单据未提交，无法取消提交");
            return;
        }
        if (PcsFlowStateEnum.getByCode(execution.getFlowState()) != PcsFlowStateEnum.PENDING) {
            operationVo.setApprovalReason("流程已结束，无法审核");
            operationVo.setRevocableReason("流程已结束，无法反审核");
            operationVo.setCancelableReason("流程已结束，无法取消提交");
            return;
        }
        if (!Objects.equals(execution.getUserId(), SecurityUtil.getUser().getUserId())) {
            operationVo.setApprovalReason("无审核权限");
            operationVo.setCancelableReason("无取消提交权限");
        }
    }

    /**
     * 审核记录构建参数
     */
    @lombok.Data
    private static class AppRecordParam {
        private Date createTime;
        private Date approveTime;
        private String userName;
        private Long userId;
        private String displayName;
        private Integer approveResult;
        private String comment;
        private String transferUser;
        private boolean isAutoTransfer;
    }

    /**
     * 生成审核记录
     *
     * @param assignee 当前审核人
     * @param taskMap  任务名称映射
     * @param locale   语言
     */
    private PcsAppRecordDetailResp addRecord(PcsRuAssignee assignee,
                                             Map<Long, String> taskMap,
                                             Locale locale) {
        AppRecordParam param = new AppRecordParam();
        param.setCreateTime(assignee.getCreateTime());
        param.setApproveTime(assignee.getApproveTime());
        param.setUserName(assignee.getUserName());
        param.setUserId(assignee.getUserId());
        param.setDisplayName(taskMap.get(assignee.getTaskId()));
        param.setApproveResult(assignee.getApproveResult());
        param.setComment(assignee.getComment());
        param.setTransferUser(assignee.getTransferUser());
        param.setAutoTransfer(Boolean.TRUE.equals(assignee.getIsAutoTransfer()));
        PcsAppRecordDetailResp record = buildRecord(param, locale);
        record.setExecutionId(assignee.getExecutionId());
        record.setTaskId(assignee.getTaskId());
        record.setRTaskId(assignee.getRTaskId());
        return record;
    }

    /**
     * 生成历史审核记录
     *
     * @param assignee 历史审核人
     * @param taskMap  任务名称映射
     * @param locale   语言
     */
    private PcsAppRecordDetailResp addRecord(PcsHiAssignee assignee,
                                             Map<Long, String> taskMap,
                                             Locale locale) {
        AppRecordParam param = new AppRecordParam();
        param.setCreateTime(assignee.getCreateTime());
        param.setApproveTime(assignee.getApproveTime());
        param.setUserName(assignee.getUserName());
        param.setUserId(assignee.getUserId());
        param.setDisplayName(taskMap.get(assignee.getTaskId()));
        param.setApproveResult(assignee.getApproveResult());
        param.setComment(assignee.getComment());
        param.setTransferUser(assignee.getTransferUser());
        param.setAutoTransfer(Boolean.TRUE.equals(assignee.getIsAutoTransfer()));
        PcsAppRecordDetailResp record = buildRecord(param, locale);
        record.setExecutionId(assignee.getExecutionId());
        record.setTaskId(assignee.getTaskId());
        record.setRTaskId(assignee.getRTaskId());
        return record;
    }

    /**
     * 生成审核记录基础信息
     *
     * @param param  审核记录构建参数
     * @param locale 语言
     * @return 审核记录基础信息
     */
    private PcsAppRecordDetailResp buildRecord(AppRecordParam param, Locale locale) {
        PcsApproveResultEnum approveResultEnum = PcsApproveResultEnum.getByCode(param.getApproveResult());
        PcsAppRecordDetailResp record = new PcsAppRecordDetailResp();
        record.setCreateTime(param.getCreateTime());
        record.setAppTime(param.getApproveTime());
        // 系统自动操作时，操作人显示为"系统"
        if (param.isAutoTransfer() && CommonConstants.SYSTEM_BY.equals(param.getUserId())) {
            record.setAppUser(i18nConverter.convertConstant(CommonConstants.SYSTEM_CREATOR, locale));
        } else {
            record.setAppUser(param.getUserName());
        }
        record.setAppUserId(param.getUserId());
        record.setDisplayName(param.getDisplayName());
        if (Objects.nonNull(approveResultEnum)) {
            record.setAppResult(messageSource.getMessage(approveResultEnum.getI18nKey(), null,
                    approveResultEnum.getDesc(), locale));
            record.setApproveResultCode(approveResultEnum.getCode());
        }
        record.setComment(param.getComment());
        record.setTransferUser(param.getTransferUser());
        return record;
    }

    /**
     * 单据中我的审核状态设置
     *
     * @param records 审核记录
     * @param userId  当前用户id
     * @param locale
     */
    private void handlerMyFlowState(List<PcsDoneListResp> records, Long userId, Locale locale) {
        if (CollUtil.isEmpty(records)) {
            return;
        }

        // 正在审核的
        List<PcsDoneListResp> underApprovalList = records.stream()
                .filter(r -> PcsFlowStateEnum.PENDING.getCode().equals(r.getFlowState()))
                .toList();
        if (CollUtil.isNotEmpty(underApprovalList)) {
            List<Long> formIdList = underApprovalList.stream().map(PcsDoneListResp::getFormId).collect(Collectors.toList());
            List<PcsRuAssignee> ruAssignees = ruAssigneeService.listPcsHiAssigneeByFormIdList(formIdList, userId);
            if (CollUtil.isNotEmpty(ruAssignees)) {
                Map<Long, Integer> executionMap = ruAssignees.stream()
                        .filter(item -> Objects.nonNull(PcsApproveResultEnum.getByCode(item.getApproveResult())))
                        .collect(Collectors.toMap(PcsRuAssignee::getFormId, PcsRuAssignee::getApproveResult, (k1, k2) -> k2));
                setMyFlowStateText(underApprovalList, executionMap, locale);
            }
        }

        // 历史审核的
        List<PcsDoneListResp> approvedList = records.stream()
                .filter(r -> !PcsFlowStateEnum.PENDING.getCode().equals(r.getFlowState()))
                .toList();
        if (CollUtil.isNotEmpty(approvedList)) {
            List<Long> formIdList = approvedList.stream().map(PcsDoneListResp::getFormId).collect(Collectors.toList());
            List<PcsHiAssignee> hiExecutions = this.hiAssigneeService.listPcsHiAssigneeByFormIdList(formIdList, userId);
            if (CollUtil.isEmpty(hiExecutions)) {
                return;
            }

            Map<Long, Integer> executionMap = hiExecutions.stream()
                    .filter(item -> Objects.nonNull(PcsApproveResultEnum.getByCode(item.getApproveResult())))
                    .collect(Collectors.toMap(PcsHiAssignee::getFormId, PcsHiAssignee::getApproveResult, (k1, k2) -> k2));
            setMyFlowStateText(approvedList, executionMap, locale);
        }
    }

    /**
     * 设置我的审批结果文案
     *
     * @param records          已办记录
     * @param approveResultMap 单据审批结果映射
     * @param locale           语言
     */
    private void setMyFlowStateText(List<PcsDoneListResp> records, Map<Long, Integer> approveResultMap, Locale locale) {
        for (PcsDoneListResp record : records) {
            Integer approveResult = approveResultMap.get(record.getFormId());
            PcsApproveResultEnum approveResultEnum = PcsApproveResultEnum.getByCode(approveResult);
            if (Objects.isNull(approveResultEnum)) {
                continue;
            }
            record.setMyFlowState(approveResult);
            record.setMyFlowStateText(messageSource.getMessage(approveResultEnum.getI18nKey(), null,
                    approveResultEnum.getDesc(), locale));
        }
    }
}

