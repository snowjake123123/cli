package com.huake.erp.hr.enums.attendance;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 假期余额流水变动类型。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@AllArgsConstructor
public enum HrAttBalanceChangeEnum {
    GRANT(1, "发放"),
    FREEZE(2, "冻结"),
    RELEASE(3, "释放"),
    USE(4, "使用"),
    REFUND(5, "退回"),
    EXPIRE(6, "过期"),
    DECREASE(7, "调减"),
    INCREASE(8, "调增"),
    USE_TRANSFER_OUT(9, "使用转出"),
    USE_TRANSFER_IN(10, "使用转入"),
    /** 撤回手动批次：按被移除的批次剩余记反向变动，使批次流水合计归零。 */
    REVOKE(11, "撤回");

    private final Integer code;
    private final String name;
}
