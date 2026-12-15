package com.huake.erp.hr.service.attendance.validator;

import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttRuleViolation;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 假期适用人员规则校验器。
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Order(100)
@Component
public class LeaveApplicabilityValidator implements HrAttLeaveRuleValidator {

    @Override
    public Stage stage() {
        return Stage.BEFORE_COVERAGE;
    }

    @Override
    public boolean supports(HrAttLeaveRuleContext context) {
        return true;
    }

    @Override
    public void validate(HrAttLeaveRuleContext context, List<HrAttRuleViolation> violations) {
        if (!Boolean.TRUE.equals(context.getApplicable())) {
            violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_LEAVE_NOT_APPLICABLE));
        }
    }
}
