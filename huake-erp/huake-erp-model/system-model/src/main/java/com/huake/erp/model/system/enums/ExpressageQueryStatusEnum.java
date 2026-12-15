package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author jiangzc
 * @since 2025-09-04
 */
@Getter
@AllArgsConstructor
public enum ExpressageQueryStatusEnum {
    SUCCESS_HAS_TRACE("success_has_trace", "查询成功，有物流轨迹"),
    SUCCESS_NO_TRACE("success_no_trace", "查询成功，暂无物流信息"),
    FAILED_PARAMETER("failed_parameter", "参数错误"),
    FAILED_QUOTA_EXCEEDED("failed_quota_exceeded", "配额不足，无法查询"),
    FAILED_UNKNOWN("failed_unknown", "其余错误");

    private final String code;
    private final String desc;

}
