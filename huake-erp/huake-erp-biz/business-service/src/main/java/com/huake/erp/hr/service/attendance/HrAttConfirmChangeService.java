package com.huake.erp.hr.service.attendance;

import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.dao.attendance.HrAttConfirmMapper;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttConfirmEmployee;
import com.huake.erp.hr.entity.attendance.HrAttConfirmSnapshot;
import com.huake.erp.hr.service.attendance.internal.HrAttBusinessDate;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcContext;
import com.huake.erp.hr.service.attendance.internal.model.HrAttRecalcReasonEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttConfirmChangeDto;
import com.huake.erp.hr.vo.req.attendance.HrAttConfirmPageReqVo;
import com.huake.erp.hr.vo.resp.attendance.HrAttConfirmChangeRespVo;
import com.huake.erp.model.base.constants.NumberConstants;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * 正式考勤变化登记、展示内容比较及自动撤回。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Service
@Slf4j
public class HrAttConfirmChangeService {
    @Resource
    private HrAttConfirmMapper confirmMapper;
    @Resource
    private HrAttConfirmService confirmService;

    /**
     * 仅列出当前仍有员工档案权限的失败变化。
     */
    public BaseResult<Page<HrAttConfirmChangeRespVo>> failedPage(HrAttConfirmPageReqVo reqVo) {
        confirmService.preparePageReq(reqVo);
        Page<HrAttConfirmChangeRespVo> page = new Page<>(reqVo.getPageNum(), reqVo.getPageSize());
        return BaseResult.ofSuccess(confirmMapper.selectFailedChanges(page, reqVo));
    }

    /**
     * 管理员将失败事件重新置为待处理，由下一轮任务补偿。
     */
    @Transactional(rollbackFor = Exception.class)
    public BaseResult<Void> retry(Long changeId) {
        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        HrAttConfirmPageReqVo reqVo = new HrAttConfirmPageReqVo();
        confirmService.preparePageReq(reqVo);
        HrAttConfirmChangeRespVo visible = confirmMapper.selectAdminFailedChange(changeId, reqVo);
        if (visible == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        confirmMapper.selectAutoEmployeeForUpdate(visible.getConfirmEmployeeId(), user.getOrgId());
        if (confirmMapper.retryChange(changeId, user.getOrgId()) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttConfirmChangeDto change = confirmMapper.selectChangeForUpdate(changeId, user.getOrgId());
        confirmMapper.updateAutoWithdrawPending(change.getConfirmEmployeeId(), change.getOldSnapshotId(), user.getOrgId());
        return BaseResult.ofSuccess();
    }

    /**
     * 正式人员日落库后，同事务登记受影响的当前发送版本并立即禁用员工确认。
     */
    public void recordForUserDay(Long orgId, Long userId, Date bizDate, Integer triggerType) {
        recordForUserDay(orgId, userId, bizDate, triggerType, "系统（正式考勤重算）");
    }

    /**
     * 在正式写入事务内留存明确来源，不依赖下载时查询业务最新状态。
     */
    public void recordForUserDay(Long orgId, Long userId, Date bizDate, Integer triggerType, String source) {
        String month = HrAttConfirmExportFormat.format(bizDate, "yyyy-MM");
        String affectedDates = HrAttConfirmExportFormat.format(bizDate, "yyyy-MM-dd");
        recordForUserMonth(orgId, userId, month, affectedDates, triggerType, source);
    }

    /**
     * 按申请实际覆盖的自然月登记变化；新旧申请及多申请按员工月合并，避免重复撤回事件。
     *
     * @param orgId 当前组织
     * @param applies 覆盖前旧申请与本次新申请，可为空集合
     * @param triggerType 触发类型
     * @param source 变化发生时固化的来源说明
     */
    public void recordForApplyRanges(Long orgId, List<HrAttApply> applies, Integer triggerType, String source) {
        if (applies == null || applies.isEmpty()) {
            return;
        }
        Map<Long, Map<YearMonth, Set<LocalDate>>> userMonths = new HashMap<>();
        for (HrAttApply apply : applies) {
            accumulateApplyMonths(orgId, apply, userMonths);
        }
        for (Map.Entry<Long, Map<YearMonth, Set<LocalDate>>> userEntry : userMonths.entrySet()) {
            for (Map.Entry<YearMonth, Set<LocalDate>> monthEntry : userEntry.getValue().entrySet()) {
                recordForUserMonth(orgId, userEntry.getKey(), monthEntry.getKey().toString(),
                        summarizeAffectedDates(monthEntry.getValue()), triggerType, source);
            }
        }
    }

    /**
     * 将一条申请覆盖的首尾日期归入每个自然月，长周期申请不展开逐日集合。
     */
    private void accumulateApplyMonths(Long orgId, HrAttApply apply,
                                       Map<Long, Map<YearMonth, Set<LocalDate>>> userMonths) {
        if (apply == null || apply.getUserId() == null || apply.getStartTime() == null || apply.getEndTime() == null
                || !apply.getEndTime().after(apply.getStartTime())) {
            log.warn("跳过无法确定自然月的申请确认变化，orgId={}，applyId={}，userId={}",
                    orgId, apply == null ? null : apply.getId(), apply == null ? null : apply.getUserId());
            return;
        }
        LocalDate first = HrAttBusinessDate.of(apply.getStartTime());
        LocalDate last = HrAttBusinessDate.of(new Date(apply.getEndTime().getTime() - NumberConstants.ONE));
        YearMonth month = YearMonth.from(first);
        YearMonth lastMonth = YearMonth.from(last);
        while (!month.isAfter(lastMonth)) {
            LocalDate monthFirst = month.atDay(NumberConstants.ONE);
            LocalDate monthLast = month.atEndOfMonth();
            Set<LocalDate> dates = userMonths.computeIfAbsent(apply.getUserId(), key -> new HashMap<>())
                    .computeIfAbsent(month, key -> new TreeSet<>());
            // 每月只保留各申请覆盖首尾日期摘要，处理本身不依赖该字段。
            dates.add(first.isBefore(monthFirst) ? monthFirst : first);
            dates.add(last.isAfter(monthLast) ? monthLast : last);
            month = month.plusMonths(NumberConstants.ONE);
        }
    }

    /**
     * 日期摘要按完整日期截断，避免超出hr_att_confirm_change.affected_dates的500字符上限。
     */
    private String summarizeAffectedDates(Set<LocalDate> dates) {
        StringBuilder summary = new StringBuilder();
        for (LocalDate date : dates) {
            String next = date.toString();
            int addition = next.length() + (summary.length() == 0 ? 0 : 1);
            if (summary.length() + addition > NumberConstants.FIVE_HUNDRED) {
                break;
            }
            if (summary.length() > 0) {
                summary.append(',');
            }
            summary.append(next);
        }
        return summary.toString();
    }

    /**
     * 按员工自然月写入当前发送版本变化，并立即禁止旧版本继续确认。
     */
    private void recordForUserMonth(Long orgId, Long userId, String month, String affectedDates,
                                    Integer triggerType, String source) {
        for (HrAttConfirmEmployee employee : confirmMapper.selectActiveByUserMonth(orgId, userId, month)) {
            employee = confirmMapper.selectAutoEmployeeForUpdate(employee.getId(), orgId);
            if (employee == null || !Objects.equals(employee.getSendStatus(), 2)) {
                continue;
            }
            HrAttConfirmSnapshot sent = confirmMapper.selectSnapshotById(employee.getCurrentSnapshotId(), orgId);
            if (sent == null) {
                continue;
            }
            confirmMapper.insertChange(IdWorker.getId(), employee, sent.getContentHash(), affectedDates, triggerType, source);
            confirmMapper.updateAutoWithdrawPending(employee.getId(), sent.getId(), orgId);
        }
    }

    /**
     * 单条变化独立事务；同发送版本无实际展示差异时保留确认入口。
     */
    @Transactional(rollbackFor = Exception.class)
    public void processOne(Long changeId, Long orgId) {
        HrAttConfirmChangeDto located = confirmMapper.selectChange(changeId, orgId);
        if (located == null) {
            return;
        }
        HrAttConfirmEmployee employee = confirmMapper.selectAutoEmployeeForUpdate(located.getConfirmEmployeeId(), orgId);
        HrAttConfirmChangeDto change = confirmMapper.selectChangeForUpdate(changeId, orgId);
        if (change == null || (change.getProcessStatus() != 1 && change.getProcessStatus() != 4)) {
            return;
        }
        if (Objects.equals(change.getProcessStatus(), 4)
                && ((change.getRetryCount() != null && change.getRetryCount() >= 20)
                    || (change.getNextRetryTime() != null && change.getNextRetryTime().after(new Date())))) {
            return;
        }
        if (employee == null || !Objects.equals(employee.getSendStatus(), 2)
                || !Objects.equals(employee.getCurrentSnapshotId(), change.getOldSnapshotId())) {
            confirmMapper.finishChange(changeId, orgId, 2, null);
            releaseCurrentIfSettled(employee, orgId);
            return;
        }
        HrAttConfirmSnapshot sent = confirmMapper.selectSnapshotById(change.getOldSnapshotId(), orgId);
        if (sent == null) {
            throw new ServiceException(HrErrorCode.HR_ATT_RECORD_NOT_FOUND);
        }
        HrAttConfirmSnapshot current = confirmService.currentSystemSnapshot(employee, sent.getHashVersion());
        String currentHash = current.getContentHash();
        String sourceHash = sent.getSourceContentHash() == null ? sent.getContentHash() : sent.getSourceContentHash();
        // 只比较已留存的证据摘要，未采集的证据不能推断为发生变化。
        boolean evidenceUnchanged = sent.getEvidenceHash() == null
                || Objects.equals(sent.getEvidenceHash(), current.getEvidenceHash());
        evidenceUnchanged = evidenceUnchanged && (sent.getExportEvidenceHash() == null
                || Objects.equals(sent.getExportEvidenceHash(), current.getExportEvidenceHash()));
        if (evidenceUnchanged && (Objects.equals(sourceHash, currentHash)
                || Objects.equals(change.getOldContentHash(), currentHash))) {
            confirmMapper.finishChange(changeId, orgId, 2, currentHash);
            releaseCurrentIfSettled(employee, orgId);
            return;
        }
        if (confirmMapper.updateAutoWithdrawDone(employee.getId(), change.getOldSnapshotId(), orgId) != 1) {
            throw new ServiceException(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_CHANGED);
        }
        confirmMapper.invalidateCert(employee.getId(), change.getOldSnapshotId(), orgId,
                String.valueOf(HrErrorCode.HR_ATT_CONFIRM_PREVIEW_CHANGED.getCode()), null);
        confirmMapper.freezeInvalidSource(change.getOldSnapshotId(), orgId, 2,
                change.getTriggerSource() == null ? "系统（来源业务及单号：历史未留存；事件号：" + change.getId() + "）" : change.getTriggerSource());
        confirmService.refreshSystemDraft(employee);
        confirmMapper.finishChange(changeId, orgId, 3, currentHash);
        confirmMapper.closeSnapshotChanges(employee.getId(), change.getOldSnapshotId(), orgId);
        confirmMapper.cancelEmployeeMessages(employee.getId(), orgId);
    }

    /**
     * 失败记录在独立事务中保留，旧发送版本维持禁止确认。
     */
    @Transactional(rollbackFor = Exception.class)
    public void markFailed(Long changeId, Long orgId, RuntimeException exception) {
        HrAttConfirmChangeDto located = confirmMapper.selectChange(changeId, orgId);
        if (located == null) {
            return;
        }
        confirmMapper.selectAutoEmployeeForUpdate(located.getConfirmEmployeeId(), orgId);
        HrAttConfirmChangeDto change = confirmMapper.selectChangeForUpdate(changeId, orgId);
        if (change == null || (change.getProcessStatus() != 1 && change.getProcessStatus() != 4)) {
            return;
        }
        String reason = exception instanceof ServiceException serviceException
                ? String.valueOf(serviceException.getResultCode().getCode()) : String.valueOf(HrErrorCode.HR_ATT_CONFIRM_SEND_FAILED.getCode());
        confirmMapper.failChange(changeId, orgId, reason);
        confirmMapper.updateAutoWithdrawFailed(change.getConfirmEmployeeId(), change.getOldSnapshotId(), orgId);
        if (change.getRetryCount() != null && change.getRetryCount() + 1 >= 20) {
            log.error("考勤确认自动撤回重试耗尽，转人工处置，changeId={}，orgId={}", changeId, orgId, exception);
        } else {
            log.warn("考勤确认自动撤回处理失败，changeId={}", changeId, exception);
        }
    }

    /**
     * 只按人员当前发送快照复核锁定态，历史失败不得阻塞新版本。
     */
    private void releaseCurrentIfSettled(HrAttConfirmEmployee employee, Long orgId) {
        if (employee != null && Objects.equals(employee.getSendStatus(), 2)
                && employee.getCurrentSnapshotId() != null
                && confirmMapper.countPendingChangesForEmployee(employee.getId(), employee.getCurrentSnapshotId(), orgId) == 0) {
            confirmMapper.updateAutoWithdrawNoDiff(employee.getId(), employee.getCurrentSnapshotId(), orgId);
        }
    }

    /**
     * 原生重算入口携带申请/打卡/配置上下文，补卡等业务单号在此时固化。
     */
    public void recordForRecalculation(Long orgId, Long userId, Date date, HrAttRecalcContext context) {
        HrAttRecalcReasonEnum reason = context.getReason();
        String source;
        int trigger;
        if (reason == HrAttRecalcReasonEnum.APPLY_EFFECT || reason == HrAttRecalcReasonEnum.APPLY_CANCEL
                || reason == HrAttRecalcReasonEnum.PATCH_CHANGE) {
            String bill = context.getChangeId() == null ? null : confirmMapper.selectApplyChangeSource(context.getChangeId(), orgId);
            source = "系统（" + (bill == null ? "考勤申请，来源单号：历史未留存" : bill) + "）";
            trigger = reason == HrAttRecalcReasonEnum.PATCH_CHANGE ? 1 : reason == HrAttRecalcReasonEnum.APPLY_CANCEL ? 4 : 5;
        } else {
            source = "系统（" + switch (reason) {
                case PUNCH_CHANGE -> "打卡事实";
                case FIELD_APPROVED -> "外勤审批";
                case CONFIG_CHANGE -> "考勤配置发布";
                case SETTLE -> "例行结算";
                case PRECALCULATE -> "当日预计算";
                case MANUAL_ADJUST -> "管理员调整";
                default -> "正式考勤重算";
            } + (context.getChangeId() == null ? "" : "，业务记录：" + context.getChangeId())
                    + (context.getEventKey() == null ? "" : "，事件：" + context.getEventKey()) + "）";
            // 管理员调整由重算入口统一登记，沿用管理员调整触发类型，不再由调整接口重复登记。
            trigger = reason == HrAttRecalcReasonEnum.MANUAL_ADJUST ? 3 : 8;
        }
        recordForUserDay(orgId, userId, date, trigger, source);
    }
}
