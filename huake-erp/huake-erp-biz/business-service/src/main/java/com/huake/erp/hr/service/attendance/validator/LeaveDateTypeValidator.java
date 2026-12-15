package com.huake.erp.hr.service.attendance.validator;

import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttRuleViolation;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 请假计入日期类型和有效班次覆盖校验器。
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Order(400)
@Component
public class LeaveDateTypeValidator implements HrAttLeaveRuleValidator {

    @Override
    public boolean supports(HrAttLeaveRuleContext context) {
        return true;
    }

    @Override
    public void validate(HrAttLeaveRuleContext context, List<HrAttRuleViolation> violations) {
        if (context.getAllowedDateTypes() == null || context.getAllowedDateTypes().isEmpty()
                || context.getCovers() == null || context.getCovers().isEmpty()
                || context.getTotalMinutes() == null || context.getTotalMinutes() <= 0) {
            violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_LEAVE_DATE_TYPE_INVALID));
        }
    }
}
