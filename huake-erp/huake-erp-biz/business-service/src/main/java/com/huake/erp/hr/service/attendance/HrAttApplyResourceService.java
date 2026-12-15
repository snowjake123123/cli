package com.huake.erp.hr.service.attendance;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.hr.entity.attendance.HrAttApply;
import com.huake.erp.hr.entity.attendance.HrAttLeave;
import com.huake.erp.hr.entity.attendance.HrAttOvertime;
import com.huake.erp.hr.entity.attendance.HrAttPatch;
import com.huake.erp.hr.enums.attendance.HrAttApplyTypeEnum;
import com.huake.erp.hr.enums.attendance.HrAttLeaveDurationUnitEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.model.base.msg.HrErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 考勤申请占用资源的生命周期服务。
 *
 * <p>提交时冻结可逆资源，流程回调只兑现已冻结的提交快照；拒绝、撤回及取消通过
 * 分别走对应的释放或返还路径，所有底层动作按申请 ID 具备幂等性。</p>
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Slf4j
@Service
public class HrAttApplyResourceService {

    @Resource
    private HrAttApplyService applyService;
    @Resource
    private HrAttLeaveBalanceService leaveBalanceService;
    @Resource
    private HrAttPatchReservationService patchReservationService;

    /**
     * 提交前占用限额假余额或补卡节点。
     *
     * <p>差异明细由提交链路装载后传入，与提交快照刷新共用同一份，本方法不再重复查询。</p>
     *
     * @param apply            已完成快照校验的申请
     * @param leave            请假差异明细，请假类型必传
     * @param patch            补卡差异明细，补卡类型必传
     * @param leaveRuleContext 请假提交时生成的规则与覆盖上下文
     */
    @Transactional(rollbackFor = Exception.class)
    public void reserveForSubmit(HrAttApply apply, HrAttLeave leave, HrAttPatch patch,
                                 HrAttLeaveRuleContext leaveRuleContext) {
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())) {
            // 额度占用标记在提交快照中固化，审批期间假期配置变化不能改变占用口径。
            if (Objects.equals(leave.getLimitedFlag(), 1)) {
                leaveBalanceService.freezeForApply(apply.getOrgId(), apply.getUserId(), leave.getLeaveTypeId(),
                        settlementMinutes(apply, leave, leaveRuleContext), apply.getId(), SecurityUtil.getSimpleUser());
            }
        } else if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())) {
            if (patch.getRemainTimes() != null && patch.getRemainTimes() != HrAttPatchQuotaService.UNLIMITED
                    && patch.getRemainTimes() <= 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_PATCH_QUOTA_EXHAUSTED);
            }
            patchReservationService.reserve(apply, patch);
        }
    }

    /**
     * 提交流程通过后的本地资源兑现。
     *
     * @param apply 已通过申请
     */
    @Transactional(rollbackFor = Exception.class)
    public void effectApprovedApply(HrAttApply apply) {
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())) {
            HrAttLeave leave = applyService.requireLeave(apply);
            if (isLimitedLeave(leave)) {
                leaveBalanceService.consumeFrozenForApply(apply, null);
            }
        } else if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())) {
            patchReservationService.markEffective(apply);
        } else if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.OVERTIME.getCode())) {
            // 申请时长直接发放；按打卡结算的日期只兑现已落账的实际分钟，
            // 工作日交集加班先按申请时长预发，日结后按实际打卡差额回扣。
            HrAttOvertime overtime = applyService.requireOvertime(apply);
            leaveBalanceService.grantForOvertimeComp(apply, overtime);
        }
    }

    /**
     * 审批拒绝或申请撤回后释放提交阶段占用。
     *
     * @param apply 被拒绝或撤回的申请
     */
    @Transactional(rollbackFor = Exception.class)
    public void releaseRejectedOrWithdrawnApply(HrAttApply apply) {
        log.info("拒绝/撤回资源释放入口，applyId={}，applyType={}，businessStatus={}",
                apply.getId(), apply.getApplyType(), apply.getBusinessStatus());
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())) {
            HrAttLeave leave = applyService.requireLeave(apply);
            if (isLimitedLeave(leave)) {
                leaveBalanceService.releaseFrozenForApply(apply, null);
            } else {
                log.info("请假类型非限额，跳过余额释放，applyId={}，leaveTypeId={}，limitedFlag={}",
                        apply.getId(), leave.getLeaveTypeId(), leave.getLimitedFlag());
            }
        } else if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())) {
            patchReservationService.release(apply);
        }
    }

    /**
     * 结果组确认补卡事实撤销后释放节点占位。
     *
     * @param apply 已完成取消逆向结果处理的申请
     */
    @Transactional(rollbackFor = Exception.class)
    public void releasePatchReservationAfterRevoke(HrAttApply apply) {
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.PATCH.getCode())) {
            patchReservationService.release(apply);
        }
    }

    /**
     * 整单取消通过后的本地逆向处理。
     *
     * @param apply 已完成取消审批、等待逆向事件处理的申请
     */
    @Transactional(rollbackFor = Exception.class)
    public void effectCancellation(HrAttApply apply) {
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.LEAVE.getCode())) {
            HrAttLeave leave = applyService.requireLeave(apply);
            if (isLimitedLeave(leave)) {
                // 取消事件可能先于审批兑现事件，先释放尚未兑现的冻结，再退回已使用额度。
                leaveBalanceService.releaseFrozenForApply(apply, null);
                leaveBalanceService.refundByOriginalBatches(apply, null);
            }
        } else if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.OVERTIME.getCode())) {
            leaveBalanceService.consumeForOvertimeCancel(apply, null);
        }
    }

    /**
     * 发起取消前按原发放量预占，任一目标不足时随取消事务整体回滚。
     */
    @Transactional(rollbackFor = Exception.class)
    public void reserveForCancellation(HrAttApply apply, SimpleUserInfo operator) {
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.OVERTIME.getCode())) {
            leaveBalanceService.reserveForOvertimeCancel(apply, operator);
        }
    }

    /**
     * 取消驳回或撤回后只释放该轮取消预占，原申请继续生效。
     */
    @Transactional(rollbackFor = Exception.class)
    public void releaseCancellation(HrAttApply apply) {
        if (Objects.equals(apply.getApplyType(), HrAttApplyTypeEnum.OVERTIME.getCode())) {
            leaveBalanceService.releaseForOvertimeCancel(apply, null);
        }
    }

    /**
     * 判断请假类型是否需要占用限额余额。
     */
    private boolean isLimitedLeave(HrAttLeave leave) {
        // 审批通过、拒绝、撤回和取消均使用提交时固化的限额标记，避免规则变更影响历史申请。
        return Objects.equals(leave.getLimitedFlag(), 1);
    }

    /**
     * 按假期配置单位换算余额分钟，班次覆盖分钟继续用于考勤事实。
     */
    private int settlementMinutes(HrAttApply apply, HrAttLeave leave, HrAttLeaveRuleContext context) {
        int minutes = apply.getDurationMinutes() == null ? 0 : Math.max(0, apply.getDurationMinutes());
        if (minutes == 0) {
            return minutes;
        }
        if (Objects.equals(leave.getDurationUnit(), HrAttLeaveDurationUnitEnum.HOUR.getCode())) {
            if (context == null || context.getDurationValue() == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
            }
            // 只冻结本次提交已计算的进位结算量，不把实际覆盖分钟误作余额扣减量。
            return context.getDurationValue().multiply(BigDecimal.valueOf(60)).intValueExact();
        }
        if (context == null || leave.getUnitMinutes() == null || leave.getUnitMinutes() <= 0) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
        }
        if (Objects.equals(leave.getDurationUnit(), HrAttLeaveDurationUnitEnum.HALF_DAY.getCode())) {
            if (context.getDurationValue() == null) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
            }
            return context.getDurationValue().multiply(BigDecimal.valueOf(leave.getUnitMinutes()))
                    .setScale(0, RoundingMode.HALF_UP).intValueExact();
        }
        if (!Objects.equals(leave.getDurationUnit(), HrAttLeaveDurationUnitEnum.DAY.getCode())) {
            throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
        }
        Map<Date, int[]> dailyCoverage = new LinkedHashMap<>();
        context.getCovers().forEach(cover -> {
            int[] totals = dailyCoverage.computeIfAbsent(cover.getBizDate(), key -> new int[2]);
            totals[0] += cover.getMinutes();
            totals[1] = cover.getWorkMinutes();
        });
        BigDecimal balanceMinutes = BigDecimal.ZERO;
        for (int[] totals : dailyCoverage.values()) {
            if (totals[1] <= 0) {
                throw new ServiceException(HrErrorCode.HR_ATT_APPLY_TIME_INVALID);
            }
            balanceMinutes = balanceMinutes.add(BigDecimal.valueOf(totals[0])
                    .multiply(BigDecimal.valueOf(leave.getUnitMinutes()))
                    .divide(BigDecimal.valueOf(totals[1]), 8, RoundingMode.HALF_UP));
        }
        return balanceMinutes.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }

}
