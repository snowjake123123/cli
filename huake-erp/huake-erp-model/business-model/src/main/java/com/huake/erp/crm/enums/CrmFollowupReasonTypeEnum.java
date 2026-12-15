package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 客户商机待跟进原因类别。
 *
 * @author 杨海生
 * @since 2026-10-27
 */
@Getter
@AllArgsConstructor
public enum CrmFollowupReasonTypeEnum {

    /**
     * 未跟进。
     */
    NO_FOLLOWUP(1, "crm.followup.reason.no_followup"),
    /**
     * 未下单。
     */
    NO_ORDER(2, "crm.followup.reason.no_order"),
    /**
     * 待跟进来信。
     */
    PENDING_MAIL(3, "crm.followup.reason.pending_mail"),
    /**
     * 指导建议。
     */
    GUIDANCE(4, "crm.followup.reason.guidance"),
    /**
     * 日程。
     */
    SCHEDULE(5, "crm.followup.reason.schedule");

    private final Integer value;

    private final String i18nKey;

    /**
     * 根据类别编码查找对应枚举。
     *
     * @param value 类别编码
     * @return 匹配的枚举；不存在时返回 null
     */
    public static CrmFollowupReasonTypeEnum getByValue(Integer value) {
        for (CrmFollowupReasonTypeEnum type : values()) {
            if (type.value.equals(value)) {
                return type;
            }
        }
        return null;
    }
}
