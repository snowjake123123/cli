package com.huake.erp.hr.service.attendance.validator;

import com.huake.erp.hr.service.attendance.HrAttLeaveCumulativeService;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttRuleViolation;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Objects;

/**
 * 请假自然年或自然月累计上限校验器。
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Order(600)
@Component
public class LeaveCumulativeLimitValidator implements HrAttLeaveRuleValidator {

    @Resource
    private HrAttLeaveCumulativeService cumulativeService;

    @Override
    public boolean supports(HrAttLeaveRuleContext context) {
        return Objects.equals(context.getLeaveType().getCumulativeLimitFlag(), 1);
    }

    @Override
    public void validate(HrAttLeaveRuleContext context, List<HrAttRuleViolation> violations) {
        if (cumulativeService.exceedsLimit(context)) {
            violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_LEAVE_CUMULATIVE_LIMIT));
        }
    }
}
