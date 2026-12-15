package com.huake.erp.hr.service.attendance;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.hr.service.attendance.validator.HrAttLeaveRuleValidator;
import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttRuleViolation;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * 请假使用规则校验编排服务。
 *
 * <p>按 Spring Order 顺序执行，并在首个违规项出现后立即失败，避免继续执行累计等高成本查询。</p>
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Service
public class HrAttLeaveRuleValidationService {

    @Resource
    private List<HrAttLeaveRuleValidator> validators;

    /**
     * 执行不依赖班次覆盖结果的低成本规则校验。
     */
    public void validateBeforeCoverage(HrAttLeaveRuleContext context) {
        validate(context, HrAttLeaveRuleValidator.Stage.BEFORE_COVERAGE);
    }

    /**
     * 执行依赖班次覆盖、累计或附件事实的规则校验。
     */
    public void validateAfterCoverage(HrAttLeaveRuleContext context) {
        validate(context, HrAttLeaveRuleValidator.Stage.AFTER_COVERAGE);
    }

    /**
     * 执行依赖附件、交接人或模板专属规则事实的规则校验。
     */
    public void validateAfterFacts(HrAttLeaveRuleContext context) {
        validate(context, HrAttLeaveRuleValidator.Stage.AFTER_FACTS);
    }

    private void validate(HrAttLeaveRuleContext context, HrAttLeaveRuleValidator.Stage stage) {
        List<HrAttRuleViolation> violations = new ArrayList<>();
        for (HrAttLeaveRuleValidator validator : validators) {
            if (validator.stage() != stage || !validator.supports(context)) {
                continue;
            }
            validator.validate(context, violations);
            if (!violations.isEmpty()) {
                throw new ServiceException(violations.get(0).getErrorCode());
            }
        }
    }
}
