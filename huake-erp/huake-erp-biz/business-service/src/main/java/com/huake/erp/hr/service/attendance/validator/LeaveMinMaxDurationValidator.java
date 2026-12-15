package com.huake.erp.hr.service.attendance.validator;

import com.huake.erp.hr.enums.attendance.HrAttLeaveDurationUnitEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttRuleViolation;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * 请假单次最小和最大有效时长校验器。
 *
 * <p>最小值仅当 minDurationMode=2（固定额度）且有值时校验，1不限制或半天制（天然 0.5 天粒度）跳过；
 * 最大值仅当 maxDurationMode=2（固定额度）且有值时校验，1不限制跳过。申请数量已按申请单位和实际班次日分钟折算。</p>
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Order(510)
@Component
public class LeaveMinMaxDurationValidator implements HrAttLeaveRuleValidator {

    /** 单次时长模式：2固定额度（1不限制时不校验） */
    private static final int DURATION_MODE_FIXED = 2;

    @Override
    public boolean supports(HrAttLeaveRuleContext context) {
        return true;
    }

    @Override
    public void validate(HrAttLeaveRuleContext context, List<HrAttRuleViolation> violations) {
        BigDecimal durationValue = context.getDurationValue();
        if (durationValue == null) {
            return;
        }
        // 1. 最小值校验：仅固定额度模式且有值时执行
        BigDecimal minDuration = minDuration(context);
        if (minDuration != null && durationValue.compareTo(minDuration) < 0) {
            violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_LEAVE_DURATION_RULE_INVALID));
            return;
        }
        // 2. 最大值校验：仅固定额度模式且有值时执行
        BigDecimal maxDuration = maxDuration(context);
        if (maxDuration != null && durationValue.compareTo(maxDuration) > 0) {
            violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_LEAVE_DURATION_RULE_INVALID));
        }
    }

    private BigDecimal minDuration(HrAttLeaveRuleContext context) {
        Integer durationUnit = context.getLeaveType().getDurationUnit();
        // 半天制不展示最小时长字段，申请天然以 0.5 天为最小粒度，此处不校验
        if (Objects.equals(durationUnit, HrAttLeaveDurationUnitEnum.HALF_DAY.getCode())) {
            return null;
        }
        if (!Objects.equals(context.getLeaveType().getMinDurationMode(), DURATION_MODE_FIXED)
                || context.getLeaveType().getMinDuration() == null) {
            return null;
        }
        return context.getLeaveType().getMinDuration();
    }

    private BigDecimal maxDuration(HrAttLeaveRuleContext context) {
        if (!Objects.equals(context.getLeaveType().getMaxDurationMode(), DURATION_MODE_FIXED)
                || context.getLeaveType().getMaxDuration() == null) {
            return null;
        }
        return context.getLeaveType().getMaxDuration();
    }
}
