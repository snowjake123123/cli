package com.huake.erp.hr.enums.recruit;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 录取通知列表排序字段枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2025-02-25
 */
@Getter
@AllArgsConstructor
public enum RecruitOfferLetterSortFieldEnum {
    /**
     * 发送时间
     */
    AGE(0, "rol.birth_date"),
    /**
     * 创建时间
     */
    CREATE_TIME(1, "rol.create_time"),
    /**
     * 发送时间
     */
    SEND_TIME(2, "rol.send_time");

    private final Integer val;

    private final String desc;

    public static String getDesc(Integer val) {
        for (RecruitOfferLetterSortFieldEnum typeEnum : RecruitOfferLetterSortFieldEnum.values()) {
            if (typeEnum.val.equals(val)) {
                return typeEnum.desc;
            }
        }
        return null;
    }

}
