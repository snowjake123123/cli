package com.huake.erp.co.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 签发状态枚举
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-04-02
 */
@Getter
@AllArgsConstructor
public enum CoConferenceIssueStatus {

    /**
     * 签发状态枚举
     */
    ISSUED(0, "已签发"),
    UNISSUED(1, "未签发");


    private final Integer val;

    private final String desc;

    /**
     * 根据类型值获取类型名称
     *
     * @param val 类型值
     * @return 类型名称
     */
    public static String getDescByVal(Integer val) {
        for (CoConferenceIssueStatus e : values()) {
            if (e.val.equals(val)) {
                return e.desc;
            }
        }
        return null;
    }

}
