package com.huake.erp.hr.service.attendance;

import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.hr.service.attendance.internal.HrAttDayChangeLocks;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.file.service.IFileRelatedSearchService;
import com.huake.erp.hr.dao.attendance.HrAttFieldPunchApplyMapper;
import com.huake.erp.hr.dao.attendance.HrAttPunchEventMapper;
import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import com.huake.erp.hr.entity.attendance.HrAttFieldPunchApply;
import com.huake.erp.hr.entity.attendance.HrAttPunchEvent;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcContext;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcReasonEnum;
import com.huake.erp.hr.vo.resp.attendance.HrAttFieldPunchApplyDetailRespVo;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.model.base.enums.FileObjTypeEnum;
import com.huake.erp.model.base.enums.PcsBillOperationScenarioEnum;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.system.entity.SysRuleBill;
import com.huake.erp.model.system.enums.SysRuleBillCodeEnum;
import com.huake.erp.model.system.vo.req.GeneratorCodeParamVo;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.entity.PcsReModel;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.system.service.rule.SysCodeRuleBillService;
import com.huake.erp.system.service.rule.SysRuleBillService;
import com.huake.erp.workflow.service.PcsHiExecutionService;
import com.huake.erp.workflow.service.PcsReModelService;
import com.huake.erp.workflow.util.process.ProcessOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

/**
 * 外勤打卡审批服务：发起独立协同审批并处理审批回调。
 *
 * <p>外勤打卡审批是独立于五类申请的独立场景（PRD 考勤打卡 3.3），
 * 更新待审批外勤打卡时，在写入事务内取消旧审批，按新事实决定是否重新发起。</p>
 *
 * <p>流程表单 ID 直接使用打卡事实主键：审批回调只携带 formId，
 * 回调据此精确定位到本次外勤事实，无需额外映射。</p>
 *
 * @author lwk
 * @since 2026-10-08
 */
@Slf4j
@Service
public class HrAttFieldApprovalService {

    @Resource
    private ProcessOperation processOperation;

    @Resource
    private PcsHiExecutionService hiExecutionService;

    @Resource
    private HrAttPunchEventMapper punchEventMapper;

    @Resource
    private HrAttFieldPunchApplyMapper fieldPunchApplyMapper;

    @Resource
    private HrAttPunchUpdateService punchUpdateService;

    @Resource
    private IFileRelatedSearchService fileRelatedSearchService;

    @Resource
    private HrAttDayCalcService dayCalcService;

    @Resource
    private SysRuleBillService sysRuleBillService;

    @Resource
    private SysCodeRuleBillService codeRuleBillService;

    @Resource
    private PcsReModelService pcsReModelService;

    /** 查询创建人或协同审批参与人可见的外勤详情。 */
    public HrAttFieldPunchApplyDetailRespVo detail(Long id) {
        if (id == null || id <= 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_NOT_FOUND);
        }
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttFieldPunchApplyDetailRespVo detail = fieldPunchApplyMapper.selectVisibleDetail(id,
                user.getTenantId(), user.getOrgId(), user.getUserId(), BizSourceBillTypeEnum.ATTENDANCE_FIELD_PUNCH.getValue());
        if (detail == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_NOT_FOUND);
        }
        detail.setFiles(fileRelatedSearchService.getFullFileByObjIdAndObjType(
                detail.getPunchEventId(), FileObjTypeEnum.HR_ATT_PUNCH_PHOTO.getObjType()));
        return detail;
    }

    /**
     * 为已落库的外勤事实发起独立审批，并回写真实流程实例ID。
     *
     * <p>必须在打卡事务内调用：流程不可用时抛异常会连同打卡事实一起回滚，
     * 不会留下「有事实无流程」的脏数据。</p>
     *
     * @param event 外勤打卡事实
     * @param replacedEventId 提交时该节点上已生效的事实，首次打卡为空
     */
    public void startApproval(HrAttPunchEvent event, Long replacedEventId) {
        BizSourceBillTypeEnum billType = BizSourceBillTypeEnum.ATTENDANCE_FIELD_PUNCH;
        Long modelId = resolveSubmitModelId();
        String billCode = createApply(event, billType, replacedEventId);
        PcsSubmitParam param = new PcsSubmitParam()
                .setModelId(modelId)
                .setUserId(event.getUserId())
                .setFormId(event.getId())
                .setFormCode(billCode)
                .setBillType(billType.getValue())
                .setBillName(billType.getDesc())
                .setPreparedBy(event.getUserId())
                .setPreparedName(event.getEmployeeName())
                .setDeptId(event.getDeptId())
                .setDeptName(event.getDeptName())
                .setBillDate(event.getAttendanceDate())
                .setBizFormData(event);
        processOperation.createProcess(param)
                .addTrigger(PcsHiTriggerEnum.AGREE, this::approvedAfter)
                .addTrigger(PcsHiTriggerEnum.REJECT, this::rejectAfter)
                // 退回与驳回业务终态相同（打卡均不生效），仅流程状态码不同；
                // 不注册会让外勤事实永远停留在审批中
                .addTrigger(PcsHiTriggerEnum.RETURN, this::returnAfter)
                .start();
        // 沿用协同实例ID口径，按表单ID定位本次执行，再取其 instId。
        PcsHiExecution execution = hiExecutionService.getByFormId(event.getId());
        if (execution == null || execution.getInstId() == null) {
            // 流程未启用或刚完成时有效标记可能已关闭，仍取本次表单最新实例回写真实 instId
            List<PcsHiExecution> history = hiExecutionService.getListByFormId(event.getId());
            if (history != null && !history.isEmpty()) {
                execution = history.stream().max(Comparator.comparing(PcsHiExecution::getId)).orElse(null);
            }
        }
        if (execution == null || execution.getInstId() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_FIELD_FLOW_NOT_CONFIGURED);
        }
        int updated = fieldPunchApplyMapper.update(null, new LambdaUpdateWrapper<HrAttFieldPunchApply>()
                .eq(HrAttFieldPunchApply::getPunchEventId, event.getId())
                .set(HrAttFieldPunchApply::getInstanceId, execution.getInstId())
                .set(HrAttFieldPunchApply::getUpdateBy, event.getCreateBy())
                .set(HrAttFieldPunchApply::getUpdateTime, new Date()));
        if (updated != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
    }

    private String createApply(HrAttPunchEvent event, BizSourceBillTypeEnum billType, Long replacedEventId) {
        HrAttFieldPunchApply apply = new HrAttFieldPunchApply();
        apply.setPunchEventId(event.getId());
        apply.setReplacedEventId(replacedEventId);
        apply.setTenantId(event.getTenantId());
        apply.setOrgId(event.getOrgId());
        apply.setBillCode(codeRuleBillService.getCodeAndValidRepeat(new GeneratorCodeParamVo(
                SysRuleBillCodeEnum.ATTENDANCE_FIELD_PUNCH, billType, event.getId(), null,
                event.getOrgId(), event.getTenantId())));
        apply.setApprovalStatus(PcsFlowStateEnum.PENDING.getCode());
        apply.setCreateBy(event.getUserId());
        apply.setCreateTime(event.getCreateTime());
        apply.setUpdateBy(event.getUpdateBy());
        apply.setUpdateTime(event.getUpdateTime());
        if (fieldPunchApplyMapper.insert(apply) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
        }
        return apply.getBillCode();
    }

    /** 按系统单据和提交场景取本组织已部署的外勤流程。 */
    private Long resolveSubmitModelId() {
        SysRuleBill bill = sysRuleBillService.getByCodeEnum(SysRuleBillCodeEnum.ATTENDANCE_FIELD_PUNCH);
        if (bill == null || bill.getMenuId() == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_FIELD_FLOW_NOT_CONFIGURED);
        }
        List<Long> modelIds = pcsReModelService.getModelIdByBill(
                        bill.getMenuId(), PcsBillOperationScenarioEnum.SUBMIT.getCode()).stream()
                .filter(model -> bill.getId().equals(model.getBillId()))
                .map(PcsReModel::getId)
                .distinct()
                .toList();
        if (modelIds.size() != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_FIELD_FLOW_NOT_CONFIGURED);
        }
        return modelIds.get(0);
    }

    /**
     * 外勤打卡审批通过后的回调：置有效并定点重算该事实命中的节点。
     *
     * <p>条件更新保证幂等，流程引擎重复回调不会重复处理。
     * 该事实此前 count_result_flag=0 不参与结果计算，故只需定点重算，
     * 不重建当日全部节点、不重新匹配全部事实。</p>
     *
     * @param formId 提交流程表单 ID，即外勤打卡事实ID
     * @return 回调结果
     */
    public PcsBizEventResult approvedAfter(Long formId) {
        // 流程注册使用方法引用，必须显式经过代理，不能依赖this回调上的事务注解。
        return SpringUtil.getBean(HrAttFieldApprovalService.class).approveInTx(formId);
    }

    /**
     * 在同一事务内使外勤事实生效并同步节点及人员日结果，失败整体回滚。
     *
     * @param formId 外勤事实主键
     * @return 流程回调结果
     */
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public PcsBizEventResult approveInTx(Long formId) {
        if (formId == null || formId <= 0) {
            return PcsBizEventResult.success();
        }
        HrAttPunchEvent event = punchEventMapper.selectById(formId);
        if (event == null) {
            return PcsBizEventResult.success();
        }
        List<String> locks = HrAttDayChangeLocks.acquire(event.getTenantId(), event.getOrgId(),
                event.getUserId(), event.getAttendanceDate());
        try {
            if (!transitionApproval(formId, PcsFlowStateEnum.AGREED)) {
                return PcsBizEventResult.success();
            }
            HrAttDayNode target = fieldPunchApplyMapper.selectApprovalTarget(formId);
            if (target == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
            }
            if (target.getEvidenceId() != null) {
                punchUpdateService.invalidateReplacedEvent(target.getEvidenceId(), 1, SecurityUtil.getCurrentUserId(), new Date());
            }
            int affected = punchEventMapper.update(null, new LambdaUpdateWrapper<HrAttPunchEvent>()
                    .set(HrAttPunchEvent::getCountResultFlag, 1).set(HrAttPunchEvent::getUpdateTime, new Date())
                    .eq(HrAttPunchEvent::getId, formId).eq(HrAttPunchEvent::getValidStatus, 1)
                    .eq(HrAttPunchEvent::getCountResultFlag, 0)
                    .eq(HrAttPunchEvent::getFieldFlag, 1));
            if (affected != 1) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
            }
            HrAttDayNode applied = recalcApprovedNode(event);
            if (applied == null || !target.getId().equals(applied.getId()) || !HrAttPunchFactMatcher.requiresPunch(applied)) {
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_CONTEXT_CHANGED);
            }
            return PcsBizEventResult.success();
        } finally {
            HrAttDayChangeLocks.release(locks);
        }
    }

    /**
     * 外勤打卡审批拒绝后的回调：仅置拒绝状态。
     *
     * <p>该事实 count_result_flag 保持 0，本就不参与结果计算，
     * 节点继续按其他有效事实或缺卡计算，故不触发任何重算。</p>
     *
     * @param formId 提交流程表单 ID，即外勤打卡事实ID
     * @return 回调结果
     */
    public PcsBizEventResult rejectAfter(Long formId) {
        if (formId != null && formId > 0) {
            transitionApproval(formId, PcsFlowStateEnum.REJECTED);
        }
        return PcsBizEventResult.success();
    }

    /**
     * 外勤打卡审批被退回后的回调：与驳回同终态，仅流程状态码不同。
     *
     * <p>打卡事实仍不参与结果计算，不触发任何重算。</p>
     *
     * @param formId 提交流程表单 ID，即外勤打卡事实ID
     * @return 回调结果
     */
    public PcsBizEventResult returnAfter(Long formId) {
        if (formId != null && formId > 0) {
            transitionApproval(formId, PcsFlowStateEnum.RETURNED);
        }
        return PcsBizEventResult.success();
    }

    private boolean transitionApproval(Long punchEventId, PcsFlowStateEnum status) {
        return fieldPunchApplyMapper.update(null, new LambdaUpdateWrapper<HrAttFieldPunchApply>()
                .eq(HrAttFieldPunchApply::getPunchEventId, punchEventId)
                .eq(HrAttFieldPunchApply::getApprovalStatus, PcsFlowStateEnum.PENDING.getCode())
                .set(HrAttFieldPunchApply::getApprovalStatus, status.getCode())
                .set(HrAttFieldPunchApply::getUpdateBy, SecurityUtil.getCurrentUserId())
                .set(HrAttFieldPunchApply::getUpdateTime, new Date())) == 1;
    }

    /**
     * 审批通过后定点重算：只更新这条事实命中的节点及其连带节点。
     *
     * <p>节点尚未适配时抛出原异常，由流程可靠回调重试，不提交半成品事实资格。</p>
     *
     * @param event 已置为有效的外勤事实
     */
    private HrAttDayNode recalcApprovedNode(HrAttPunchEvent event) {
        SimpleUserInfo user = HrAttDayCalcService.buildUser(event.getTenantId(), event.getOrgId(), event.getUserId());
        Date day = HrAttBusinessDate.startOfDay(HrAttBusinessDate.of(event.getAttendanceDate()));
        return dayCalcService.updateAfterPunch(user, day, event,
                HrAttRecalcContext.of(HrAttRecalcReasonEnum.FIELD_APPROVED, day, event.getId(), null));
    }

    /**
     * 在换卡事务内取消旧外勤审批。流程表单ID即旧打卡事实ID。
     *
     * @param event 待失效的旧外勤事实
     */
    public void cancelPendingApproval(HrAttPunchEvent event) {
        BaseResult<Object> result;
        try {
            result = processOperation.cancel(event.getId());
        } catch (RuntimeException exception) {
            log.warn("旧外勤打卡审批取消异常，eventId={}", event.getId(), exception);
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_UPDATE_FIELD_CANCEL_FAILED);
        }
        if (!result.isSuccess() || !transitionApproval(event.getId(), PcsFlowStateEnum.CANCELED)) {
            log.warn("旧外勤打卡审批未取消，eventId={}", event.getId());
            throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_UPDATE_FIELD_CANCEL_FAILED);
        }
    }

    /**
     * 人员改为免打卡后取消本人全部审批中的外勤，待审批事实同步失效。
     *
     * <p>流程与审批状态均为条件流转：审批已先结束的外勤只记录日志，不回滚本次配置重算。
     * 待审批事实未挂到节点证据，失效不改动其他业务日已生成的结果。</p>
     *
     * @param user 已改为免打卡的目标员工
     */
    public void cancelPendingApprovals(SimpleUserInfo user) {
        List<HrAttPunchEvent> pending = fieldPunchApplyMapper.selectUserPendingEvents(
                user.getTenantId(), user.getOrgId(), user.getUserId(), PcsFlowStateEnum.PENDING.getCode());
        Date now = new Date();
        for (HrAttPunchEvent event : pending) {
            BaseResult<Object> result;
            try {
                result = processOperation.cancel(event.getId());
            } catch (RuntimeException exception) {
                log.warn("免打卡取消外勤审批异常，eventId={}", event.getId(), exception);
                throw new ServiceException(HrErrorCode.HR_ATT_PUNCH_UPDATE_FIELD_CANCEL_FAILED);
            }
            if (!result.isSuccess() || !transitionApproval(event.getId(), PcsFlowStateEnum.CANCELED)) {
                log.warn("免打卡取消外勤审批未生效，eventId={}", event.getId());
                continue;
            }
            punchEventMapper.update(null, new LambdaUpdateWrapper<HrAttPunchEvent>()
                    .eq(HrAttPunchEvent::getId, event.getId())
                    .eq(HrAttPunchEvent::getValidStatus, 1)
                    .eq(HrAttPunchEvent::getCountResultFlag, 0)
                    .set(HrAttPunchEvent::getValidStatus, 2)
                    .set(HrAttPunchEvent::getInvalidReasonType, 1)
                    .set(HrAttPunchEvent::getUpdateBy, user.getUserId())
                    .set(HrAttPunchEvent::getUpdateTime, now));
        }
    }
}
