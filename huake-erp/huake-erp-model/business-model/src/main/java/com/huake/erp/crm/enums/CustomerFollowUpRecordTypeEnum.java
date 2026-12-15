package com.huake.erp.crm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 客户跟进记录枚举类型
 *
 * @author heyangyang
 * @since 2023-11-30
 */
@Getter
@AllArgsConstructor
public enum CustomerFollowUpRecordTypeEnum {

    /**
     * 邮件记录
     */
    EMAIL_RECORD(1, "邮件记录"),
    /**
     * 联系记录
     */
    CONTACT_RECORD(2, "联系记录"),
    /**
     * 指导建议
     */
    GUIDANCE_SUGGESTIONS(3, "指导建议");

    /**
     * 指导建议类型
     */
    private final Integer key;

    /**
     * 指导建议类型描述
     */
    private final String desc;
}
