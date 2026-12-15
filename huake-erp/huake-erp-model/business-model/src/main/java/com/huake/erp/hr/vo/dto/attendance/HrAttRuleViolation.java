package com.huake.erp.hr.vo.dto.attendance;

import com.huake.erp.model.base.response.ErrorCodeModel;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 请假使用规则违规结果。
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Getter
@AllArgsConstructor
public class HrAttRuleViolation {

    /**
     * 对外错误码
     */
    private final ErrorCodeModel errorCode;
}
