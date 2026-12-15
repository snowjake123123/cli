package com.huake.erp.hr.service.attendance;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.JHLongUtil;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttPatchMapper;
import com.huake.erp.hr.dao.attendance.HrAttSignInMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttLeave;
import com.huake.erp.hr.entity.attendance.HrAttLeaveType;
import com.huake.erp.hr.entity.attendance.HrAttPatch;
import com.huake.erp.hr.entity.attendance.HrAttSignIn;
import com.huake.erp.hr.enums.attendance.HrAttApplyEventTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttBusinessStatusEnum;
import com.huake.erp.hr.enums.attendance.HrAttLeaveTemplateTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttSourceEnum;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttMaternityEditSnapshot;
import com.huake.erp.hr.vo.req.attendance.HrAttApplyCancelReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttApplyIdReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttLeaveSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOutSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttOvertimeSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttPatchSaveReqVo;
import com.huake.erp.hr.vo.req.attendance.HrAttTravelSaveReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttApplyOperateRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.PcsBillOperationScenarioEnum;
import com.huake.erp.model.base.msg.CommonErrorCode;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.service.SysUserRoleService;
import com.huake.erp.workflow.function.PcsSingleParamFunction;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 考勤申请提交、撤回、取消及流程回调服务。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Slf4j
@Service
public class HrAttApplyProcessService {

    @Resource
    private HrAttApplyService applyService;
    @Resource
    private HrAttImportedHistoryGuard importedHistoryGuard;
    @Resource
    private HrAttApplyProcessService selfService;
    @Resource
    private HrAttApplyMapper applyMapper;
    @Resource
    private HrAttSignInMapper signInMapper;
    @Resource
    private HrAttPatchMapper patchMapper;
    @Resource
    private HrAttPatchNodeService patchNodeService;
    @Resource
    private HrAttApplyResultPortAdapter applyResultAdapter;
    @Resource
    private HrAttApplyEventService eventService;
    @Resource
    private HrAttLeaveTypeService leaveTypeService;
    @Resource
    private HrAttApplyResourceService resourceService;
    @Resource
    private HrAttApplyOvertimeService applyOvertimeService;
    @Resource
    private ProcessOperation processOperation;
    @Resource
    private PcsHiExecutionService hiExecutionService;
    @Resource
    private HrAttApplyModelResolver modelResolver;
    @Resource
    private SysUserRoleService sysUserRoleService;

    /**
     * 保存并提交链路的提交入口；用户行锁已由 saveAndSubmit 系列方法提前持有，这里不再重复加锁。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> submit(HrAttApplyIdReqVo reqVo) {
        lockCurrentUserForSubmit();
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        HrAttApply apply = applyService.requireOwnedForUpdate(reqVo.getId());
        if (Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVING.getCode())
                || Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVED.getCode())) {
            // 直接提交接口可能因网络重试重复到达，已进入流程的申请直接返回原流程结果。
            return BaseResult.ofSuccess(response(apply));
        }
        if (!Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.DRAFT.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
        }
        // 超长申请在提交阶段拦截：进入异步重算后才报错会让事件永久失败，单据停在审批通过但结果未落账。
        applyResultAdapter.requireRecalculableRange(apply);
        HrAttLeave leave = null;
        importedHistoryGuard.validate(apply);
        HrAttPatch patch = null;
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())) {
            leave = applyService.requireLeave(apply);
        } else if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())) {
            patch = applyService.requirePatch(apply);
            HrAttPatchSaveReqVo target = new HrAttPatchSaveReqVo();
            target.setTargetDate(patch.getTargetDate());
            target.setNodeId(patch.getNodeId());
            target.setNodeDirection(patch.getNodeDirection());
            target.setGroupVersionId(reqVo.getGroupVersionId());
            patchNodeService.validateSave(target, simpleUser);
        }
        HrAttLeaveRuleContext leaveRuleContext = applyService.refreshSnapshotForSubmit(apply, leave, patch);
        if (patch != null) {
            applyResultAdapter.requirePatchTargetNotCancelling(apply, patch);
        }
        // 时间互斥：四类时段申请与审批中/已通过申请分钟级重叠即阻断（补卡 endTime 为空天然跳过）；
        // 冲突时按 PRD §7.6 提示冲突申请的类型、单号与时间，便于定位
        HrAttApply conflict = apply.getEndTime() == null ? null : applyMapper.hasTimeConflictForUpdate(apply);
        if (conflict != null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_CONFLICT,
                    applyTypeName(conflict.getApplyType()), conflict.getBillCode(),
                    DateUtil.format(conflict.getStartTime(), "yyyy-MM-dd HH:mm"),
                    DateUtil.format(conflict.getEndTime(), "yyyy-MM-dd HH:mm"));
        }
        // 额度预检在时间互斥之后执行（对齐 PRD 校验链顺序），当前仅加班涉及
        applyOvertimeService.checkQuotaForSubmit(apply);
        resourceService.reserveForSubmit(apply, leave, patch, leaveRuleContext);
        // 提交流程模型由服务端按申请类型和提交场景校验；单据上记录的模型不是合法候选时阻断。
        Long submitModelId = requireModelId(requireApplyType(apply.getApplyType()), PcsBillOperationScenarioEnum.SUBMIT,
                apply.getInstanceId());
        Date submitTime = new Date();
        apply.setBusinessStatus(HrAttBusinessStatusEnum.APPROVING.getCode());
        apply.setFlowStatus(PcsFlowStateEnum.PENDING.getCode());
        apply.setSubmitTime(submitTime);
        apply.setUpdateBy(simpleUser.getUserId());
        apply.setUpdateTime(submitTime);
        // 回写实际使用的审批模型，保证响应与详情展示的都是服务端解析结果。
        apply.setInstanceId(submitModelId);
        applyMapper.updateById(apply);
        startScene(apply, PcsBillOperationScenarioEnum.SUBMIT, submitModelId, apply.getId(),
                this::approvedAfter, this::rejectAfter, this::returnAfter);
        // 申请人同时是审批节点处理人时，流程会在发起瞬间结束并直接落「已通过」。
        // 这里回读一次真实状态：既让响应体反映最终态（避免前端仍显示审批中），
        // 也把「自审自批」这一隐式结果记录成可观测日志，便于审计与产品侧补留痕。
        HrAttApply submitted = applyMapper.selectById(apply.getId());
        if (submitted != null
                && Objects.equals(submitted.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVED.getCode())) {
            log.info("考勤申请提交后立即通过（申请人兼审批人，节点自动通过），applyId={}，billCode={}，applyType={}，userId={}",
                    apply.getId(), apply.getBillCode(), apply.getApplyType(), apply.getUserId());
            return BaseResult.ofSuccess(response(submitted));
        }
        return BaseResult.ofSuccess(response(apply));
    }

    /**
     * 保存请假申请并立即发起审批；不要求前端先调用草稿保存接口。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> saveAndSubmitLeave(HrAttLeaveSaveReqVo reqVo) {
        // 已通过产假从通用“保存并提交”入口进入时，必须走整单修改审批，不能经 saveBase 覆盖正式申请。
        if (JHLongUtil.isNotNullOrZero(reqVo.getId())) {
            HrAttApply current = applyService.requireApplyOwned(reqVo.getId());
            if (applyService.isApprovedMaternity(current)) {
                return modifyMaternity(reqVo);
            }
        }
        lockCurrentUserForSubmit();
        return selfService.saveAndSubmit(applyService.saveLeave(reqVo));
    }

    /**
     * 保存外出申请并立即发起审批。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> saveAndSubmitOut(HrAttOutSaveReqVo reqVo) {
        lockCurrentUserForSubmit();
        return selfService.saveAndSubmit(applyService.saveOut(reqVo));
    }

    /**
     * 保存出差申请并立即发起审批。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> saveAndSubmitTravel(HrAttTravelSaveReqVo reqVo) {
        lockCurrentUserForSubmit();
        return selfService.saveAndSubmit(applyService.saveTravel(reqVo));
    }

    /**
     * 保存加班申请并立即发起审批。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> saveAndSubmitOvertime(HrAttOvertimeSaveReqVo reqVo) {
        // 加班保存本身负责在任何申请写入前获取用户行锁。
        return selfService.saveAndSubmit(applyService.saveOvertime(reqVo));
    }

    /**
     * 保存补卡申请并立即发起审批。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> saveAndSubmitPatch(HrAttPatchSaveReqVo reqVo) {
        lockCurrentUserForSubmit();
        BaseResult<HrAttApplyOperateRespVo> saved = applyService.savePatch(reqVo);
        if (!saved.isSuccess() || saved.getData() == null) {
            return saved;
        }
        HrAttApplyIdReqVo request = new HrAttApplyIdReqVo();
        request.setId(saved.getData().getApplyId());
        request.setGroupVersionId(reqVo.getGroupVersionId());
        return selfService.submit(request);
    }

    /**
     * 将保存结果转换为提交动作，保证保存和发起审批处于同一声明式事务中。
     */
    public BaseResult<HrAttApplyOperateRespVo> saveAndSubmit(
            BaseResult<HrAttApplyOperateRespVo> saveResult) {
        if (!saveResult.isSuccess() || saveResult.getData() == null) {
            return saveResult;
        }
        if (saveResult.getData().getInstanceId() == null) {
            throw new ServiceException(CommonErrorCode.INSTANCE_ID_NOT_BE_NULL);
        }
        HrAttApplyIdReqVo idReqVo = new HrAttApplyIdReqVo();
        idReqVo.setId(saveResult.getData().getApplyId());
        return selfService.submit(idReqVo);
    }

    /**
     * 在保存并提交发生任何申请写入前锁定当前组织用户，统一所有提交入口的锁顺序。
     */
    private void lockCurrentUserForSubmit() {
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        if (applyMapper.lockUserForSubmit(simpleUser.getOrgId(), simpleUser.getUserId()) == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_NOT_FOUND);
        }
    }

    /**
     * 撤回审批中的提交、修改或取消流程。
     *
     * <p>三个分支都必须先确认引擎侧流程取消成功，再回退业务状态：引擎实例已结束（例如审批刚通过）
     * 时取消会返回失败，此时若继续回退，会出现流程已通过、单据却回到草稿且冻结额度被释放的脏状态。</p>
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> withdraw(HrAttApplyIdReqVo reqVo) {
        HrAttApply apply = applyService.requireOwnedForUpdate(reqVo.getId());
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        Date updateTime = new Date();
        if (Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                && Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVED.getCode())) {
            // 先退出取消审批中状态，避免流程撤销回调再次为同一轮登记释放事件。
            apply.setCancelFlowStatus(PcsFlowStateEnum.CANCELED.getCode());
            apply.setUpdateBy(simpleUser.getUserId());
            apply.setUpdateTime(updateTime);
            applyMapper.updateById(apply);
            requireFlowCancelled(apply);
            eventService.createIfAbsent(apply, HrAttApplyEventTypeEnum.CANCEL_REJECT_RELEASE,
                    eventRoundKey("cancel-reject:", apply.getId(), HrAttApplyEventTypeEnum.CANCEL_REJECT_RELEASE));
            return BaseResult.ofSuccess(response(apply));
        }
        if (Objects.equals(apply.getModifyFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                && Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVED.getCode())) {
            // 产假修改审批撤回：引擎流程取消成功后，才结束修改流程并清理待审快照。
            requireFlowCancelled(apply);
            int modifyAffected = applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                    .set(HrAttApply::getModifyFlowStatus, PcsFlowStateEnum.CANCELED.getCode())
                    .set(HrAttApply::getModifySnapshot, null)
                    .set(HrAttApply::getUpdateBy, simpleUser.getUserId())
                    .set(HrAttApply::getUpdateTime, updateTime)
                    .eq(HrAttApply::getId, apply.getId())
                    .eq(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.APPROVED.getCode())
                    .eq(HrAttApply::getModifyFlowStatus, PcsFlowStateEnum.PENDING.getCode()));
            if (modifyAffected != 1) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
            }
            apply.setModifyFlowStatus(PcsFlowStateEnum.CANCELED.getCode());
            apply.setModifySnapshot(null);
            return BaseResult.ofSuccess(response(apply));
        }
        if (!Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVING.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
        }
        // 撤回审批中的提交流程
        requireFlowCancelled(apply);
        resourceService.releaseRejectedOrWithdrawnApply(apply);
        // 条件更新：仅「审批中」的原单回到草稿，状态已被审批回调推进时不再覆盖。
        int withdrawAffected = applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                .set(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.DRAFT.getCode())
                .set(HrAttApply::getFlowStatus, PcsFlowStateEnum.NONE_COMMIT.getCode())
                .set(HrAttApply::getUpdateBy, simpleUser.getUserId())
                .set(HrAttApply::getUpdateTime, updateTime)
                .eq(HrAttApply::getId, apply.getId())
                .eq(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.APPROVING.getCode()));
        if (withdrawAffected != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
        }
        apply.setBusinessStatus(HrAttBusinessStatusEnum.DRAFT.getCode());
        apply.setFlowStatus(PcsFlowStateEnum.NONE_COMMIT.getCode());
        return BaseResult.ofSuccess(response(apply));
    }

    /**
     * 取消申请当前有效的流程实例，并断言取消成功。
     *
     * <p>流程不在审批中（已审批结束、实例不存在）时引擎返回失败，必须抛出异常让事务回滚，
     * 不能忽略返回值继续回退业务状态和释放资源。</p>
     *
     * @param apply 已加行锁的申请
     */
    private void requireFlowCancelled(HrAttApply apply) {
        BaseResult<Object> cancelled = processOperation.cancel(apply.getId());
        if (!cancelled.isSuccess()) {
            log.warn("考勤申请撤回时流程取消失败，整体回滚，applyId={}，code={}", apply.getId(), cancelled.errorCode());
            throw new ServiceException(cancelled.errorCode(), cancelled.getArgs());
        }
    }

    /**
     * 发起已通过申请的整单取消流程。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> cancel(HrAttApplyCancelReqVo reqVo) {
        lockCurrentUserForSubmit();
        HrAttApply apply = applyService.requireOwnedForUpdate(reqVo.getId());
        if (!Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVED.getCode())
                || Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                || Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.AGREED.getCode())
                || Objects.equals(apply.getModifyFlowStatus(), PcsFlowStateEnum.PENDING.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
        }
        if (!Objects.equals(apply.getSource(), HrAttSourceEnum.NATIVE.getCode())) {
            // 导入/管理员维护的历史数据仅支持查看，不允许发起取消
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_SOURCE_READONLY);
        }
        applyResultAdapter.requireNoApprovingPatch(apply);
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.OUT.getCode())
                && signInMapper.selectCount(new LambdaQueryWrapper<HrAttSignIn>()
                    .eq(HrAttSignIn::getOrgId, apply.getOrgId())
                    .eq(HrAttSignIn::getOutApplyId, apply.getId())) > 0L) {
            throw new ServiceException(HrErrorCode.HR_ATT_OUT_CANCEL_HAS_SIGN_IN);
        }
        apply.setCancelReason(reqVo.getCancelReason());
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        Date updateTime = new Date();
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.OVERTIME.getCode())) {
            // 旧轮释放完成前不能开启新一轮，防止延迟事件释放新冻结额度。
            eventService.requireCancellationResourcesReady(apply);
            resourceService.reserveForCancellation(apply, user);
        }
        // 取消必须走审批：模型由服务端按申请类型和取消场景校验，
        // 客户端传值不在候选模型内、或当前组织未配置取消审批流程时直接阻断。
        Long cancelModelId = requireModelId(requireApplyType(apply.getApplyType()),
                PcsBillOperationScenarioEnum.CANCEL, reqVo.getCancelInstanceId());
        apply.setCancelInstanceId(cancelModelId);
        apply.setCancelFlowStatus(PcsFlowStateEnum.PENDING.getCode());
        apply.setUpdateBy(user.getUserId());
        apply.setUpdateTime(updateTime);
        applyMapper.updateById(apply);
        // 审批待办通过 formId 回查申请详情，取消流程继续使用真实申请主键。
        // 提交流程已终态但仍标记有效，发起新流程前停用旧执行，避免同 formId 多条有效记录。
        PcsHiExecution previousExecution = hiExecutionService.getByFormId(apply.getId());
        if (previousExecution != null) {
            if (Objects.equals(previousExecution.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
            }
            hiExecutionService.disable(previousExecution);
        }
        startScene(apply, PcsBillOperationScenarioEnum.CANCEL, cancelModelId, apply.getId(),
                this::cancelApprovedAfter, this::cancelRejectAfter, this::cancelReturnAfter);
        return BaseResult.ofSuccess(response(apply));
    }

    /**
     * 发起已通过产假的整单修改审批；审批通过前原申请继续生效。
     *
     * @param reqVo 修改后的完整请假表单
     * @return 修改流程状态
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<HrAttApplyOperateRespVo> modifyMaternity(HrAttLeaveSaveReqVo reqVo) {
        lockCurrentUserForSubmit();
        HrAttApply apply = applyService.requireOwnedForUpdate(reqVo.getId());
        if (!Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())
                || !Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVED.getCode())
                || Objects.equals(apply.getModifyFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                || Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                || Objects.equals(apply.getCancelFlowStatus(), PcsFlowStateEnum.AGREED.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
        }
        if (!Objects.equals(apply.getSource(), HrAttSourceEnum.NATIVE.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_SOURCE_READONLY);
        }
        HrAttLeave currentLeave = applyService.requireLeave(apply);
        HrAttLeaveType currentType = leaveTypeService.getById(currentLeave.getLeaveTypeId());
        if (currentType == null || !Objects.equals(currentType.getTemplateType(),
                HrAttLeaveTemplateTypeEnum.MATERNITY.getCode())
                || !Objects.equals(reqVo.getLeaveTypeId(), currentLeave.getLeaveTypeId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
        }
        if (!applyService.isMaternityEditable(apply, currentType)) {
            throw new ServiceException(HrErrorCode.HR_ATT_MATERNITY_EDIT_EXPIRED);
        }
        importedHistoryGuard.validateRange(apply.getOrgId(), apply.getEmployeeId(), reqVo.getStartTime(), reqVo.getEndTime());
        HrAttMaternityEditSnapshot snapshot = applyService.prepareMaternityEdit(apply, reqVo);
        // 修改后的时间跨度同样受单次重算上限约束，与提交口径一致。
        applyResultAdapter.requireRecalculableRange(snapshot.getApply());
        // 修改后的区间与审批中/已通过申请分钟级重叠即阻断；快照沿用原申请主键，查询天然排除自身。
        HrAttApply editConflict = applyMapper.hasTimeConflictForUpdate(snapshot.getApply());
        if (editConflict != null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_CONFLICT,
                    applyTypeName(editConflict.getApplyType()), editConflict.getBillCode(),
                    DateUtil.format(editConflict.getStartTime(), "yyyy-MM-dd HH:mm"),
                    DateUtil.format(editConflict.getEndTime(), "yyyy-MM-dd HH:mm"));
        }
        // 新区间若覆盖审批中补卡的目标日，修改生效会使补卡目标失效，与整单取消同口径阻断。
        applyResultAdapter.requireNoApprovingPatch(snapshot.getApply());
        // 修改审批仍使用原申请标识，路由天数必须取本次修改后的申请快照。
        apply.setDurationDays(calculateDurationDays(snapshot.getApply()));
        apply.setModifyFlowStatus(PcsFlowStateEnum.PENDING.getCode());
        apply.setModifySnapshot(JSON.toJSONString(snapshot));
        apply.setModifyInstanceId(null);
        apply.setUpdateBy(SecurityUtil.getSimpleUser().getUserId());
        apply.setUpdateTime(new Date());
        applyMapper.updateById(apply);
        PcsHiExecution previousExecution = hiExecutionService.getByFormId(apply.getId());
        if (previousExecution != null) {
            if (Objects.equals(previousExecution.getFlowState(), PcsFlowStateEnum.PENDING.getCode())) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_STATUS_INVALID);
            }
            hiExecutionService.disable(previousExecution);
        }
        // 产假修改同样必须由前端选择流程：前端选择框列出的是本单据「单据提交」场景的模型，
        // 这里只校验本次请求选择的模型，不匹配或系统中已不存在时直接阻断，不沿用原单据模型，也不回退。
        Long editModelId = requireModelId(requireApplyType(apply.getApplyType()),
                PcsBillOperationScenarioEnum.SUBMIT, reqVo.getInstanceId());
        PcsHiExecution execution = startScene(apply, PcsBillOperationScenarioEnum.EDIT, editModelId, apply.getId(),
                this::maternityEditApprovedAfter, this::maternityEditRejectAfter, this::maternityEditReturnAfter);
        apply.setModifyInstanceId(execution.getInstId());
        applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                .set(HrAttApply::getModifyInstanceId, execution.getInstId())
                .eq(HrAttApply::getId, apply.getId()));
        return BaseResult.ofSuccess(response(apply));
    }

    public PcsBizEventResult maternityEditApprovedAfter(Long formId) {
        if (!JHLongUtil.isNotNullOrZero(formId) || formId < 0) {
            return PcsBizEventResult.success();
        }
        HrAttApply apply = applyMapper.selectById(formId);
        if (apply == null || !Objects.equals(apply.getModifyFlowStatus(), PcsFlowStateEnum.PENDING.getCode())
                || CharSequenceUtil.isBlank(apply.getModifySnapshot())) {
            return PcsBizEventResult.success();
        }
        HrAttMaternityEditSnapshot snapshot = JSON.parseObject(apply.getModifySnapshot(), HrAttMaternityEditSnapshot.class);
        // 原申请影响日必须在覆盖主表、重建覆盖明细之前解析；修改生效后仅按新区间重算会让缩短产假移出的日期残留产假状态。
        List<Date> previousDates = applyResultAdapter.resolveAffectedDates(apply);
        // 条件更新确保重复回调或与撤回并发时只会有一个操作兑现修改快照。
        int affected = applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                .set(HrAttApply::getModifyFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .set(HrAttApply::getModifySnapshot, null)
                .set(HrAttApply::getUpdateTime, new Date())
                .eq(HrAttApply::getId, formId)
                .eq(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.APPROVED.getCode())
                .eq(HrAttApply::getModifyFlowStatus, PcsFlowStateEnum.PENDING.getCode()));
        if (affected == 1) {
            apply.setModifyFlowStatus(PcsFlowStateEnum.AGREED.getCode());
            apply.setModifySnapshot(null);
            applyService.applyMaternityEdit(apply, snapshot);
            // 原 ∪ 新影响日固化进事件负载，重放时不再依赖当时的覆盖明细。
            List<Date> recalcDates = new ArrayList<>(previousDates);
            recalcDates.addAll(applyResultAdapter.resolveAffectedDates(apply));
            eventService.createIfAbsent(apply, HrAttApplyEventTypeEnum.MATERNITY_EDIT_EFFECT,
                    eventRoundKey("maternity-edit:", apply.getId(), HrAttApplyEventTypeEnum.MATERNITY_EDIT_EFFECT), recalcDates);
        }
        return PcsBizEventResult.success();
    }

    public PcsBizEventResult maternityEditRejectAfter(Long formId) {
        return finishMaternityEdit(formId, PcsFlowStateEnum.REJECTED.getCode());
    }

    public PcsBizEventResult maternityEditReturnAfter(Long formId) {
        return finishMaternityEdit(formId, PcsFlowStateEnum.RETURNED.getCode());
    }

    private PcsBizEventResult finishMaternityEdit(Long formId, Integer flowStatus) {
        if (!JHLongUtil.isNotNullOrZero(formId) || formId < 0) {
            return PcsBizEventResult.success();
        }
        // 驳回或退回只结束修改流程并清理待审快照，原已通过申请内容保持不变。
        applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                .set(HrAttApply::getModifyFlowStatus, flowStatus)
                .set(HrAttApply::getModifySnapshot, null)
                .set(HrAttApply::getUpdateTime, new Date())
                .eq(HrAttApply::getId, formId)
                .eq(HrAttApply::getModifyFlowStatus, PcsFlowStateEnum.PENDING.getCode()));
        return PcsBizEventResult.success();
    }

    /**
     * 提交流程审批通过后的业务回调；先条件更新申请状态，再写入可靠事件。
     *
     * <p>审批通过后的结果组重算、补卡落账和余额兑现不在流程回调线程直接执行，
     * 由可靠事件执行器异步处理并按事件键重试，避免流程引擎重试造成重复副作用。</p>
     *
     * @param formId 提交流程表单 ID
     * @return 回调结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult approvedAfter(Long formId) {
        if (!JHLongUtil.isNotNullOrZero(formId) || formId <= 0) {
            return PcsBizEventResult.success();
        }
        HrAttApply apply = applyMapper.selectById(formId);
        if (apply == null) {
            return PcsBizEventResult.success();
        }
        if (Integer.valueOf(5).equals(apply.getApplyType())
                && Objects.equals(apply.getBusinessStatus(), HrAttBusinessStatusEnum.APPROVING.getCode())) {
            HrAttPatch patch = patchMapper.selectOne(new LambdaQueryWrapper<HrAttPatch>()
                    .eq(HrAttPatch::getApplyId, apply.getId()).eq(HrAttPatch::getOrgId, apply.getOrgId()));
            if (patch == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_DETAIL_NOT_FOUND);
            }
            // 通过状态写入前再校验；自己的合法占位不会被识别为他人占用。
            patchNodeService.requirePatchableNode(apply, patch);
        }
        Date approvedTime = new Date();
        apply.setBusinessStatus(HrAttBusinessStatusEnum.APPROVED.getCode());
        apply.setFlowStatus(PcsFlowStateEnum.AGREED.getCode());
        apply.setApprovedTime(approvedTime);
        int affected = applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                .set(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.APPROVED.getCode())
                .set(HrAttApply::getFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .set(HrAttApply::getApprovedTime, approvedTime)
                .set(HrAttApply::getUpdateTime, approvedTime)
                .eq(HrAttApply::getId, formId)
                .eq(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.APPROVING.getCode()));
        if (affected == 1) {
            eventService.createIfAbsent(apply, HrAttApplyEventTypeEnum.APPLY_EFFECT,
                    "apply-agree:" + formId);
        }
        return PcsBizEventResult.success();
    }

    /**
     * 提交流程审批驳回后的业务回调；先条件更新申请状态，再写入资源释放事件。
     *
     * <p>普通申请驳回释放提交阶段的余额或补卡占位。</p>
     *
     * @param formId 提交流程表单 ID
     * @return 回调结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult rejectAfter(Long formId) {
        if (!JHLongUtil.isNotNullOrZero(formId) || formId <= 0) {
            return PcsBizEventResult.success();
        }
        HrAttApply apply = applyMapper.selectById(formId);
        if (apply == null) {
            return PcsBizEventResult.success();
        }
        // 审批驳回后，将申请状态设置为草稿
        apply.setBusinessStatus(HrAttBusinessStatusEnum.DRAFT.getCode());
        apply.setFlowStatus(PcsFlowStateEnum.REJECTED.getCode());
        int affected = applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                .set(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.DRAFT.getCode())
                .set(HrAttApply::getFlowStatus, PcsFlowStateEnum.REJECTED.getCode())
                .set(HrAttApply::getUpdateTime, new Date())
                .eq(HrAttApply::getId, formId)
                .eq(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.APPROVING.getCode()));
        if (affected == 1) {
            eventService.createIfAbsent(apply, HrAttApplyEventTypeEnum.APPLY_REJECT_RELEASE,
                    eventRoundKey("apply-reject:", apply.getId(), HrAttApplyEventTypeEnum.APPLY_REJECT_RELEASE));
        } else {
            log.info("驳回回调状态条件更新未命中，跳过释放事件创建（重复回调或状态已推进），applyId={}", formId);
        }
        return PcsBizEventResult.success();
    }

    /**
     * 提交流程审批拒绝后的业务回调；先条件更新申请状态，再写入资源释放事件。
     *
     * <p>普通申请拒绝释放提交阶段的余额或补卡占位。</p>
     *
     * @param formId 提交流程表单 ID
     * @return 回调结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult returnAfter(Long formId) {
        if (!JHLongUtil.isNotNullOrZero(formId) || formId <= 0) {
            return PcsBizEventResult.success();
        }
        HrAttApply apply = applyMapper.selectById(formId);
        if (apply == null) {
            return PcsBizEventResult.success();
        }
        // 审批驳回后，将申请状态设置为草稿
        apply.setBusinessStatus(HrAttBusinessStatusEnum.REJECTED.getCode());
        apply.setFlowStatus(PcsFlowStateEnum.RETURNED.getCode());
        int affected = applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                .set(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.REJECTED.getCode())
                .set(HrAttApply::getFlowStatus, PcsFlowStateEnum.RETURNED.getCode())
                .set(HrAttApply::getUpdateTime, new Date())
                .eq(HrAttApply::getId, formId)
                .eq(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.APPROVING.getCode()));
        if (affected == 1) {
            eventService.createIfAbsent(apply, HrAttApplyEventTypeEnum.APPLY_REJECT_RELEASE,
                    eventRoundKey("apply-reject:", apply.getId(), HrAttApplyEventTypeEnum.APPLY_REJECT_RELEASE));
        } else {
            log.info("拒绝回调状态条件更新未命中，跳过释放事件创建（重复回调或状态已推进），applyId={}", formId);
        }
        return PcsBizEventResult.success();
    }

    /**
     * 整单取消流程审批通过后的回调；只推进取消流程状态，原申请仍保持「已通过」。
     *
     * <p>退回额度、撤销补卡事实、重算日结果等逆向动作由可靠事件异步执行，全部成功后
     * 才由 {@code HrAttApplyEventService#markCancellationCompleted} 落「已取消」。
     * 这里不能提前落终态，否则退账尚未完成（甚至已失败）时时间段占用就已释放，
     * 员工可在同一时段重复提交，且后续完成标记的条件更新永远不会命中。</p>
     *
     * @param formId 申请主键；兼容历史负数取消流程 ID
     * @return 回调结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult cancelApprovedAfter(Long formId) {
        if (!JHLongUtil.isNotNullOrZero(formId)) {
            return PcsBizEventResult.success();
        }
        Long applyId = normalizeFormId(formId);
        HrAttApply apply = applyMapper.selectById(applyId);
        if (apply == null) {
            return PcsBizEventResult.success();
        }
        if (HrAttBusinessStatusEnum.APPROVED.getCode().equals(apply.getBusinessStatus())
                && PcsFlowStateEnum.PENDING.getCode().equals(apply.getCancelFlowStatus())) {
            applyMapper.lockUserForSubmit(apply.getOrgId(), apply.getUserId());
            applyResultAdapter.requireNoApprovingPatch(apply);
        }
        apply.setCancelFlowStatus(PcsFlowStateEnum.AGREED.getCode());
        // 取消处理中：业务状态保持「已通过」，时段占用与额度在逆向事件完成前继续生效。
        int affected = applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                .set(HrAttApply::getCancelFlowStatus, PcsFlowStateEnum.AGREED.getCode())
                .set(HrAttApply::getUpdateTime, new Date())
                .eq(HrAttApply::getId, applyId)
                .eq(HrAttApply::getBusinessStatus, HrAttBusinessStatusEnum.APPROVED.getCode())
                .eq(HrAttApply::getCancelFlowStatus, PcsFlowStateEnum.PENDING.getCode()));
        if (affected == 1) {
            eventService.createIfAbsent(apply, HrAttApplyEventTypeEnum.CANCEL_EFFECT,
                    eventRoundKey("cancel-agree:", applyId, HrAttApplyEventTypeEnum.CANCEL_EFFECT));
        }
        return PcsBizEventResult.success();
    }

    /**
     * 整单取消流程审批驳回后的回调；原申请继续保持已通过。
     *
     * @param formId 申请主键；兼容历史负数取消流程 ID
     * @return 回调结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult cancelRejectAfter(Long formId) {
        if (!JHLongUtil.isNotNullOrZero(formId)) {
            return PcsBizEventResult.success();
        }
        Long applyId = normalizeFormId(formId);
        HrAttApply apply = applyMapper.selectById(applyId);
        if (apply == null) {
            return PcsBizEventResult.success();
        }
        apply.setCancelFlowStatus(PcsFlowStateEnum.REJECTED.getCode());
        int affected = applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                .set(HrAttApply::getCancelFlowStatus, PcsFlowStateEnum.REJECTED.getCode())
                .set(HrAttApply::getUpdateTime, new Date())
                .eq(HrAttApply::getId, applyId)
                .eq(HrAttApply::getCancelFlowStatus, PcsFlowStateEnum.PENDING.getCode()));
        if (affected == 1) {
            eventService.createIfAbsent(apply, HrAttApplyEventTypeEnum.CANCEL_REJECT_RELEASE,
                    eventRoundKey("cancel-reject:", applyId, HrAttApplyEventTypeEnum.CANCEL_REJECT_RELEASE));
        } else {
            log.info("取消驳回回调状态条件更新未命中，跳过事件创建（重复回调或状态已推进），applyId={}", applyId);
        }
        return PcsBizEventResult.success();
    }

    /**
     * 整单取消流程审批拒绝后的回调；原申请继续保持已通过。
     *
     * @param formId 申请主键；兼容历史负数取消流程 ID
     * @return 回调结果
     */
    @Transactional(rollbackFor = Exception.class)
    public PcsBizEventResult cancelReturnAfter(Long formId) {
        if (!JHLongUtil.isNotNullOrZero(formId)) {
            return PcsBizEventResult.success();
        }
        Long applyId = normalizeFormId(formId);
        HrAttApply apply = applyMapper.selectById(applyId);
        if (apply == null) {
            return PcsBizEventResult.success();
        }
        apply.setCancelFlowStatus(PcsFlowStateEnum.RETURNED.getCode());
        int affected = applyMapper.update(null, new LambdaUpdateWrapper<HrAttApply>()
                .set(HrAttApply::getCancelFlowStatus, PcsFlowStateEnum.RETURNED.getCode())
                .set(HrAttApply::getUpdateTime, new Date())
                .eq(HrAttApply::getId, applyId)
                .eq(HrAttApply::getCancelFlowStatus, PcsFlowStateEnum.PENDING.getCode()));
        if (affected == 1) {
            eventService.createIfAbsent(apply, HrAttApplyEventTypeEnum.CANCEL_REJECT_RELEASE,
                    eventRoundKey("cancel-reject:", applyId, HrAttApplyEventTypeEnum.CANCEL_REJECT_RELEASE));
        } else {
            log.info("取消拒绝回调状态条件更新未命中，跳过事件创建（重复回调或状态已推进），applyId={}", applyId);
        }
        return PcsBizEventResult.success();
    }


    /**
     * 校验前端选择的审批模型并返回。
     *
     * <p>考勤申请不允许走流程引擎的「无需审核」分支：未配置模型或前端选择的模型不是该场景的合法候选时，
     * 由解析器直接阻断，不能把模型 ID 置为 0 或负数后发起流程。</p>
     *
     * @param applyType        申请类型
     * @param scenario         操作场景
     * @param preferredModelId 前端选择的模型 ID
     * @return 审批模型 ID
     */
    private Long requireModelId(HrAttApplyTypeEnum applyType, PcsBillOperationScenarioEnum scenario,
                                Long preferredModelId) {
        return modelResolver.resolve(applyType, scenario, preferredModelId);
    }

    /**
     * 按编码解析申请类型，类型非法时阻断。
     *
     * @param applyType 申请类型编码
     * @return 申请类型
     */
    private HrAttApplyTypeEnum requireApplyType(Integer applyType) {
        HrAttApplyTypeEnum type = HrAttApplyTypeEnum.getByCode(applyType);
        if (type == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TYPE_INVALID);
        }
        return type;
    }

    /**
     * 发起系统审批流并返回本次新生成的流程执行实例。
     *
     * <p>审批模型必须由调用方经服务端权威解析后传入，且必须为正数：模型 ID 小于等于 0 时
     * 流程引擎不会创建流程实例，而是直接执行「无需审核」回调。流程实例只认本次调用新生成的
     * {@code pcs_hi_execution}，禁止用表单的历史实例兜底，否则未发起审批也会被伪装成发起成功。</p>
     *
     * @param apply            申请主表
     * @param scenario         操作场景
     * @param modelId          服务端解析出的审批模型 ID
     * @param formId           表单 ID
     * @param approvedCallback 审批通过回调
     * @param rejectCallback   审批驳回回调
     * @param returnCallback   审批拒绝回调
     * @return 本次新生成的流程执行实例
     */
    private PcsHiExecution startScene(HrAttApply apply, PcsBillOperationScenarioEnum scenario, Long modelId,
                                      Long formId, PcsSingleParamFunction<Long> approvedCallback,
                                      PcsSingleParamFunction<Long> rejectCallback,
                                      PcsSingleParamFunction<Long> returnCallback) {
        if (!JHLongUtil.isNotNullOrZero(modelId)) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_FLOW_NOT_CONFIGURED);
        }
        // 发起前记录表单已有的流程实例，发起后据此识别本次新生成的实例。
        Set<Long> historyIds = listExecutionIds(formId);
        SimpleUserInfo simpleUser = SecurityUtil.getSimpleUser();
        // 路由用户与流程发起人统一取当前登录用户，不采信请求中的用户信息。
        apply.setUserId(simpleUser.getUserId());
        // 角色流转条件同样以当前登录用户为准：把申请人在本组织的角色集快照到路由表单。
        apply.setRoleIds(resolveWorkflowRoleIds(simpleUser));
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())) {
            // 假期类型只取请假记录的名称快照，提交、取消和产假修改共用同一取值口径。
            apply.setLeaveTypeName(applyService.requireLeave(apply).getLeaveTypeName());
        }
        Integer billType = resolveWorkflowBillType(apply.getApplyType(), scenario);
        if (!Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())
                && !PcsBillOperationScenarioEnum.EDIT.equals(scenario)) {
            // 四类申请统一按首尾自然日计数；产假修改已使用修改后的时间快照计算。
            apply.setDurationDays(calculateDurationDays(apply));
        }
        PcsSubmitParam param = new PcsSubmitParam().setModelId(modelId).setFormId(formId)
                .setUserId(simpleUser.getUserId())
                .setFormCode(apply.getBillCode()).setBillType(billType).setBillName(BizSourceBillTypeEnum.getDescByValue(billType))
                .setPreparedBy(apply.getUserId())
                .setPreparedName(apply.getEmployeeName()).setDeptId(apply.getDeptId()).setDeptName(apply.getDeptName())
                .setBillDate(new Date()).setBizFormData(apply);
        processOperation.createProcess(param)
                .addTrigger(PcsHiTriggerEnum.AGREE, approvedCallback)
                .addTrigger(PcsHiTriggerEnum.REJECT, rejectCallback)
                .addTrigger(PcsHiTriggerEnum.RETURN, returnCallback).start();

        // 流程实例主键由流程引擎创建，不能使用模型ID或部署ID代替；只接受本次调用新生成的实例。
        PcsHiExecution execution = hiExecutionService.getByFormId(formId);
        if (execution == null || execution.getInstId() == null || historyIds.contains(execution.getId())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_FLOW_NOT_CONFIGURED);
        }
        return execution;
    }

    /**
     * 查询表单已有流程实例的主键集合。
     *
     * @param formId 表单 ID
     * @return 流程实例主键集合；没有历史实例时返回空集合
     */
    private Set<Long> listExecutionIds(Long formId) {
        List<PcsHiExecution> history = hiExecutionService.getListByFormId(formId);
        if (history == null || history.isEmpty()) {
            return Collections.emptySet();
        }
        return history.stream().map(PcsHiExecution::getId).collect(Collectors.toSet());
    }

    /**
     * 解析流程路由使用的角色ID集合，按角色ID升序逗号拼接。
     *
     * <p>「角色」流转条件按集合成员精确匹配，保留排序是为了让同一用户每次提交的表单快照稳定，
     * 便于排查与复用。用户在本组织没有角色时返回空串，由「为空」条件分支承接。</p>
     *
     * @param simpleUser 当前登录用户
     * @return 逗号分隔的角色ID集合
     */
    private String resolveWorkflowRoleIds(SimpleUserInfo simpleUser) {
        Set<Long> roleIds = sysUserRoleService.getRoleIdsByUserIdAndOrgId(
                simpleUser.getUserId(), simpleUser.getOrgId());
        if (roleIds == null || roleIds.isEmpty()) {
            return "";
        }
        return roleIds.stream().sorted().map(String::valueOf).collect(Collectors.joining(","));
    }

    /**
     * 计算流程使用的自然日天数：同日1天，开始与结束日期首尾均计入。
     *
     * @param apply 申请时间快照
     * @return 上海时区下横跨的自然日数量
     */
    private BigDecimal calculateDurationDays(HrAttApply apply) {
        if (apply.getStartTime() == null || apply.getEndTime() == null
                || apply.getEndTime().before(apply.getStartTime())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
        }
        return BigDecimal.valueOf(ChronoUnit.DAYS.between(HrAttBusinessDate.of(apply.getStartTime()),
                HrAttBusinessDate.of(apply.getEndTime())) + 1);
    }

    /**
     * 按申请类型和操作场景获取系统流程单据类型，取消审批使用独立单据名称。
     *
     * @param applyType 申请类型
     * @param scenario  操作场景
     * @return 系统流程单据类型编码
     */
    private Integer resolveWorkflowBillType(Integer applyType, PcsBillOperationScenarioEnum scenario) {
        HrAttApplyTypeEnum type = requireApplyType(applyType);
        if (PcsBillOperationScenarioEnum.CANCEL.equals(scenario)) {
            return switch (type) {
                case LEAVE -> BizSourceBillTypeEnum.ATTENDANCE_LEAVE_CANCEL.getValue();
                case OUT -> BizSourceBillTypeEnum.ATTENDANCE_OUT_CANCEL.getValue();
                case TRAVEL -> BizSourceBillTypeEnum.ATTENDANCE_TRAVEL_CANCEL.getValue();
                case OVERTIME -> BizSourceBillTypeEnum.ATTENDANCE_OVERTIME_CANCEL.getValue();
                case PATCH -> BizSourceBillTypeEnum.ATTENDANCE_PATCH_CANCEL.getValue();
            };
        }
        if (PcsBillOperationScenarioEnum.EDIT.equals(scenario)) {
            return switch (type) {
                case LEAVE -> BizSourceBillTypeEnum.ATTENDANCE_LEAVE_EDIT.getValue();
                case OUT -> BizSourceBillTypeEnum.ATTENDANCE_OUT_EDIT.getValue();
                case TRAVEL -> BizSourceBillTypeEnum.ATTENDANCE_TRAVEL_EDIT.getValue();
                case OVERTIME -> BizSourceBillTypeEnum.ATTENDANCE_OVERTIME_EDIT.getValue();
                case PATCH -> BizSourceBillTypeEnum.ATTENDANCE_PATCH_EDIT.getValue();
            };
        }
        return switch (type) {
            case LEAVE -> BizSourceBillTypeEnum.ATTENDANCE_LEAVE_APPLY.getValue();
            case OUT -> BizSourceBillTypeEnum.ATTENDANCE_OUT_APPLY.getValue();
            case TRAVEL -> BizSourceBillTypeEnum.ATTENDANCE_TRAVEL_APPLY.getValue();
            case OVERTIME -> BizSourceBillTypeEnum.ATTENDANCE_OVERTIME_APPLY.getValue();
            case PATCH -> BizSourceBillTypeEnum.ATTENDANCE_PATCH_APPLY.getValue();
        };
    }

    /**
     * 解析申请主键；负数仅用于兼容历史取消流程回调。
     */
    private Long normalizeFormId(Long formId) {
        return formId == null ? null : Math.abs(formId);
    }

    /**
     * 将申请状态和流程实例字段转换为接口响应。
     */
    private HrAttApplyOperateRespVo response(HrAttApply apply) {
        HrAttApplyOperateRespVo resp = new HrAttApplyOperateRespVo();
        resp.setApplyId(apply.getId());
        resp.setBillCode(apply.getBillCode());
        resp.setBusinessStatus(apply.getBusinessStatus());
        resp.setFlowStatus(apply.getFlowStatus());
        resp.setInstanceId(apply.getInstanceId());
        resp.setCancelFlowStatus(apply.getCancelFlowStatus());
        resp.setCancelInstanceId(apply.getCancelInstanceId());
        resp.setModifyFlowStatus(apply.getModifyFlowStatus());
        resp.setModifyInstanceId(apply.getModifyInstanceId());
        return resp;
    }

    /**
     * 构建可重新发起流程对应的轮次事件键，格式：{@code {prefix}{applyId}:{round}}。
     *
     * <p>提交或取消驳回后都允许重新发起流程；每轮事件必须独立成键，避免后续流程
     * 复用相同 formId 或流程模型时被唯一键吞掉。</p>
     *
     * <p>轮次 = 该申请同类型事件的已有条数 + 1。审批状态机保证轮次严格串行
     * （驳回回草稿或取消驳回后才能再次发起，提交入口有用户行锁、取消入口有申请行锁），因此
     * 回调触发时同申请同类型事件数即已完成的轮次数；同轮引擎重试回调时申请
     * 状态条件更新不命中（affected != 1），不会走到本方法重复计数。提交与取消
     * 按事件类型分别计数，互不影响轮次。</p>
     *
     * <p>不依赖 {@code pcs_hi_execution} 推导轮次：formId 即申请 ID，执行记录
     * 跨轮累积且有效标记的维护时机由引擎内部行为决定——getByFormId 在多条有效
     * 记录时抛异常、查不到时只能回退到跨轮固定的模型 ID，均无法作为稳定轮次标识。</p>
     *
     * @param prefix  事件键前缀
     * @param applyId 申请 ID
     * @param type    事件类型
     * @return 轮次化事件键
     */
    private String eventRoundKey(String prefix, Long applyId, HrAttApplyEventTypeEnum type) {
        long round = eventService.countByApplyAndType(applyId, type) + 1;
        String eventKey = prefix + applyId + ":" + round;
        log.info("考勤申请流程事件键生成，applyId={}，type={}，round={}，eventKey={}",
                applyId, type, round, eventKey);
        return eventKey;
    }

    /**
     * 申请类型编码转名称，用于时间冲突提示。
     */
    private String applyTypeName(Integer applyType) {
        HrAttApplyTypeEnum type = HrAttApplyTypeEnum.getByCode(applyType);
        return type == null ? "未知" : type.getName();
    }
}
