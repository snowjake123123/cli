package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 跟进记录类型枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-23
 */
@Getter
@AllArgsConstructor
public enum FollowUpRdTypeEnum {

    /**
     * 1：邮件记录，2：联系记录
     */
    MAIL_RECORD(1, "邮件记录"),
    CONTACT_RECORD(2, "联系记录");

    private final Integer val;
    private final String desc;


}
