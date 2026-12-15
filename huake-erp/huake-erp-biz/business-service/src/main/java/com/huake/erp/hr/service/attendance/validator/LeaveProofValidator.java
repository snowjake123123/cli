package com.huake.erp.hr.service.attendance.validator;

import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttRuleViolation;
import com.huake.erp.model.base.msg.HrErrorCode;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * 请假证明附件规则校验器。
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Order(700)
@Component
public class LeaveProofValidator implements HrAttLeaveRuleValidator {

    @Override
    public Stage stage() {
        return Stage.AFTER_FACTS;
    }

    @Override
    public boolean supports(HrAttLeaveRuleContext context) {
        return Objects.equals(context.getLeaveType().getProofRequired(), 2);
    }

    @Override
    public void validate(HrAttLeaveRuleContext context, List<HrAttRuleViolation> violations) {
        // 必传规则按当前申请已关联的请假附件数判断，草稿中的文件 ID 不作为证明事实。
        if (context.getAttachmentCount() == null || context.getAttachmentCount() <= 0) {
            violations.add(new HrAttRuleViolation(HrErrorCode.HR_ATT_LEAVE_PROOF_REQUIRED));
        }
    }
}
