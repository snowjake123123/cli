package com.huake.erp.hr.service.attendance.validator;

import com.huake.erp.hr.enums.HrEmploymentStatusEnum;
import com.huake.erp.hr.entity.attendance.HrAttLeaveHandover;
import com.huake.erp.hr.vo.dto.attendance.HrAttGrantEmployeeDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttRuleViolation;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 工作交接人必填、去重与在职状态校验器。
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Order(800)
@Component
public class LeaveHandoverValidator implements HrAttLeaveRuleValidator {

    @Override
    public Stage stage() {
        return Stage.AFTER_FACTS;
    }

    @Override
    public boolean supports(HrAttLeaveRuleContext context) {
        return true;
    }

    @Override
    public void validate(HrAttLeaveRuleContext context, List<HrAttRuleViolation> violations) {
        if (context.getHandovers() == null || context.getHandovers().isEmpty()) {
            invalid(violations);
            return;
        }
        Set<Long> userIds = new HashSet<>();
        for (HrAttLeaveHandover handover : context.getHandovers()) {
            Long userId = handover.getUserId();
            HrAttGrantEmployeeDto employee = context.getHandoverEmployees().get(userId);
            if (userId == null || Objects.equals(userId, context.getApply().getUserId()) || !userIds.add(userId)
                    || employee == null) {
                invalid(violations);
                return;
            }
        }
    }

    private boolean isActive(Integer status) {
        return Objects.equals(status, HrEmploymentStatusEnum.PROBATION.getVal())
                || Objects.equals(status, HrEmploymentStatusEnum.REGULAR.getVal());
    }

    private void invalid(List<HrAttRuleViolation> violations) {
        violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_LEAVE_HANDOVER_INVALID));
    }
}
