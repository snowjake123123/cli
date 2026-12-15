package com.huake.erp.hr.service.attendance.validator;

import com.huake.erp.hr.enums.attendance.HrAttLeaveDurationUnitEnum;
import com.huake.erp.hr.util.attendance.HrAttLeaveDurationUtil;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttRuleViolation;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * 请假时长单位步长校验器。
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Order(500)
@Component
public class LeaveDurationStepValidator implements HrAttLeaveRuleValidator {

    @Override
    public boolean supports(HrAttLeaveRuleContext context) {
        return true;
    }

    @Override
    public void validate(HrAttLeaveRuleContext context, List<HrAttRuleViolation> violations) {
        Integer unit = context.getLeaveType().getDurationUnit();
        BigDecimal step;
        if (Objects.equals(unit, HrAttLeaveDurationUnitEnum.DAY.getCode())) {
            step = BigDecimal.ONE;
        } else if (Objects.equals(unit, HrAttLeaveDurationUnitEnum.HALF_DAY.getCode())) {
            step = new BigDecimal("0.5");
        } else if (Objects.equals(unit, HrAttLeaveDurationUnitEnum.HOUR.getCode())) {
            // 净时长已先向上进位，校验所选假期配置的最小单位，不能再固定为0.5小时。
            step = HrAttLeaveDurationUtil.hourStep(context.getLeaveType().getMinDurationMode(),
                    context.getLeaveType().getMinDuration());
        } else {
            step = BigDecimal.ZERO;
        }
        BigDecimal durationValue = context.getDurationValue();
        if (step.signum() <= 0 || durationValue == null || durationValue.signum() <= 0
                || durationValue.remainder(step).compareTo(BigDecimal.ZERO) != 0) {
            violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_LEAVE_DURATION_RULE_INVALID));
        }
    }
}
