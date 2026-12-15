package com.huake.erp.hr.service.attendance.validator;

import com.huake.erp.hr.vo.dto.attendance.HrAttLeaveRuleContext;
import com.huake.erp.hr.vo.dto.attendance.HrAttRuleViolation;

import java.util.List;

/**
 * 请假使用规则校验器扩展点。
 *
 * @author sunxk
 * @since 2026-09-28
 */
public interface HrAttLeaveRuleValidator {

    /**
     * 返回校验阶段。默认依赖覆盖结果，新增前置规则时显式覆盖即可。
     */
    default Stage stage() {
        return Stage.AFTER_COVERAGE;
    }

    /**
     * 判断当前规则上下文是否由本校验器处理。
     */
    boolean supports(HrAttLeaveRuleContext context);

    /**
     * 执行规则校验，失败时追加违规结果。
     */
    void validate(HrAttLeaveRuleContext context, List<HrAttRuleViolation> violations);

    /**
     * 规则校验阶段。
     */
    enum Stage {
        BEFORE_COVERAGE,
        AFTER_COVERAGE,
        AFTER_FACTS
    }
}
