package com.huake.erp.hr.service.attendance.validator;

import com.huake.erp.hr.enums.attendance.HrAttLeaveTemplateTypeEnum;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttRuleViolation;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 产检假月份规则校验器。
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Order(910)
@Component
public class PrenatalLeaveRuleValidator implements HrAttLeaveRuleValidator {

    @Override
    public Stage stage() {
        return Stage.AFTER_FACTS;
    }

    @Override
    public boolean supports(HrAttLeaveRuleContext context) {
        return Objects.equals(context.getLeaveType().getTemplateType(),
                HrAttLeaveTemplateTypeEnum.PRENATAL.getCode());
    }

    @Override
    public void validate(HrAttLeaveRuleContext context, List<HrAttRuleViolation> violations) {
        // 孕月由员工填写，提交时校验；草稿可缺省，也不再要求预产期反算。
        Integer pregnancyMonth = context.getLeave().getPregnancyMonth();
        if (pregnancyMonth == null || pregnancyMonth <= 0) {
            violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_LEAVE_PREGNANCY_MONTH_INVALID));
            return;
        }
        boolean matched = context.getPrenatalRules().stream().anyMatch(rule -> rule.containsMonth(pregnancyMonth)
                && rule.getEntitledDays() != null && rule.getEntitledDays() >= 0);
        // 当前怀孕月份没有任何可用的产检额度规则时单独提示，便于管理员补充规则配置。
        if (!matched) {
            violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_LEAVE_PRENATAL_RULE_NOT_MATCHED));
        }
    }

}
