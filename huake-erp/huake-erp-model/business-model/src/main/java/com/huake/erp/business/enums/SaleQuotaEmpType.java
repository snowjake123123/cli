package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 员工目标类型枚举类
 *
 * @author lwk
 * @date 2025/11/24
 */
@Getter
@AllArgsConstructor
public enum SaleQuotaEmpType {
    // 年度
    Yearly(1, "年度"),
    // 月度
    Monthly(2, "月度");
    private final Integer type;
    private final String desc;
}
