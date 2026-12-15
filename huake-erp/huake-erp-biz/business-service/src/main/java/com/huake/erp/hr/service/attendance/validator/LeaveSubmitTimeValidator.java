package com.huake.erp.hr.service.attendance.validator;

import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttRuleViolation;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;

/**
 * 请假提交时间窗口校验器。
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Order(300)
@Component
public class LeaveSubmitTimeValidator implements HrAttLeaveRuleValidator {

    @Override
    public Stage stage() {
        return Stage.BEFORE_COVERAGE;
    }

    @Override
    public boolean supports(HrAttLeaveRuleContext context) {
        return !Objects.equals(context.getLeaveType().getSubmitLimitType(), 1);
    }

    @Override
    public void validate(HrAttLeaveRuleContext context, List<HrAttRuleViolation> violations) {
        Integer type = context.getLeaveType().getSubmitLimitType();
        Integer days = context.getLeaveType().getSubmitLimitDays();
        if (days == null || days < 0 || context.getApply().getStartTime() == null
                || context.getApply().getEndTime() == null) {
            invalid(violations);
            return;
        }
        Instant now = Instant.now();
        if (Objects.equals(type, 2)) {
            Instant deadline = context.getApply().getStartTime().toInstant().minus(days, ChronoUnit.DAYS);
            if (now.isAfter(deadline)) {
                invalid(violations);
            }
            return;
        }
        if (Objects.equals(type, 3)) {
            Instant deadline = context.getApply().getEndTime().toInstant().plus(days, ChronoUnit.DAYS);
            if (now.isAfter(deadline)) {
                invalid(violations);
            }
            return;
        }
        invalid(violations);
    }

    private void invalid(List<HrAttRuleViolation> violations) {
        violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_LEAVE_SUBMIT_LIMIT));
    }
}
