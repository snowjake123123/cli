package com.huake.erp.bp.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 业务伙伴跟进记录类型枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-06
 */
@Getter
@AllArgsConstructor
public enum BpRecordTypeEnum {

    /**
     * 记录类型
     */
    E_MAIL(1, "邮件记录"),
    CONTACT(2, "联系记录");


    private final Integer val;

    private final String desc;

    /**
     * 根据类型值获取类型名称
     *
     * @param val 类型值
     * @return 类型名称
     */
    public static String getDescByVal(Integer val) {
        for (BpRecordTypeEnum e : values()) {
            if (e.val.equals(val)) {
                return e.desc;
            }
        }
        return null;
    }

}
