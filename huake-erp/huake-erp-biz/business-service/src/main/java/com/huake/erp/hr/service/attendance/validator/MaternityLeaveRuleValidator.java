package com.huake.erp.hr.service.attendance.validator;

import com.huake.erp.hr.enums.attendance.HrAttLeaveTemplateTypeEnum;
import com.huake.erp.hr.entity.attendance.HrAttLeave;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttRuleViolation;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 产假申请字段完整性校验器。
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Order(900)
@Component
public class MaternityLeaveRuleValidator implements HrAttLeaveRuleValidator {

    @Override
    public Stage stage() {
        return Stage.AFTER_FACTS;
    }

    @Override
    public boolean supports(HrAttLeaveRuleContext context) {
        return Objects.equals(context.getLeaveType().getTemplateType(),
                HrAttLeaveTemplateTypeEnum.MATERNITY.getCode());
    }

    @Override
    public void validate(HrAttLeaveRuleContext context, List<HrAttRuleViolation> violations) {
        HrAttLeave leave = context.getLeave();
        if (!Objects.equals(leave.getFertilityStatus(), 1) && !Objects.equals(leave.getFertilityStatus(), 2)) {
            violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_MATERNITY_FERTILITY_STATUS_INVALID));
        } else if (Objects.equals(leave.getFertilityStatus(), 1)) {
            if (leave.getExpectedDeliveryDate() == null) {
                violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_LEAVE_EXPECTED_DATE_REQUIRED));
            } else if (leave.getBabyCount() == null || leave.getBabyCount() < 1) {
                violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_MATERNITY_BABY_COUNT_INVALID));
            } else if (leave.getDystociaFlag() != null && !Objects.equals(leave.getDystociaFlag(), 0)
                    && !Objects.equals(leave.getDystociaFlag(), 1)) {
                violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_MATERNITY_DYSTOCIA_INVALID));
            }
        } else if (!Objects.equals(leave.getMiscarriage4monthFlag(), 0)
                && !Objects.equals(leave.getMiscarriage4monthFlag(), 1)) {
            // 流产只需判断是否满四个月，不要求填写正常生产的预产期和胎儿数量。
            violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_MATERNITY_MISCARRIAGE_MONTH_INVALID));
        }
    }
}
