package com.huake.erp.hr.service.attendance.validator;

import com.huake.erp.hr.enums.HrEmploymentStatusEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttGrantEmployeeDto;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttRuleViolation;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Objects;

/**
 * 员工在职、入职月数和转正资格校验器。
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Order(200)
@Component
public class LeaveQualificationValidator implements HrAttLeaveRuleValidator {

    private static final ZoneId BUSINESS_ZONE = ZoneId.of("Asia/Shanghai");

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
        HrAttGrantEmployeeDto employee = context.getEmployee();
        if (employee == null || context.getApply().getStartTime() == null) {
            invalid(violations);
            return;
        }
        Integer qualification = context.getLeaveType().getQualification();
        LocalDate startDate = toLocalDate(context.getApply().getStartTime());
        if (Objects.equals(qualification, 1)) {
            // 启用的组织账号未关联员工档案时，只允许“在职即可申请”。
            if (employee.getEmployeeId() == null || isActive(employee.getEmployeeStatus())) {
                return;
            }
            invalid(violations);
            return;
        }
        if (employee.getEmployeeId() == null || !isActive(employee.getEmployeeStatus())) {
            invalid(violations);
            return;
        }
        // 2入职满3个月
        if (Objects.equals(qualification, 2)) {
            if (employee.getEntryDate() == null
                    || startDate.isBefore(toLocalDate(employee.getEntryDate()).plusMonths(3))) {
                invalid(violations);
            }
            return;
        }
        // 3转正后可申请
        if (Objects.equals(qualification, 3)) {
            if (employee.getEmployeeStatus() == null || !Objects.equals(employee.getEmployeeStatus(), HrEmploymentStatusEnum.REGULAR.getVal())) {
                invalid(violations);
            }
            return;
        }
        invalid(violations);
    }

    private boolean isActive(Integer status) {
        return Objects.equals(status, HrEmploymentStatusEnum.PROBATION.getVal())
                || Objects.equals(status, HrEmploymentStatusEnum.REGULAR.getVal());
    }

    private LocalDate toLocalDate(Date value) {
        return Instant.ofEpochMilli(value.getTime()).atZone(BUSINESS_ZONE).toLocalDate();
    }

    private void invalid(List<HrAttRuleViolation> violations) {
        violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_LEAVE_QUALIFICATION_INVALID));
    }
}
