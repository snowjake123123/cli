package com.huake.erp.co.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 会议接收状态枚举类
 *
 * @author jiangzc
 * @since 2025-02-27
 */
@Getter
@AllArgsConstructor
public enum CoConferenceInvitedStatusEnum {

    /**
     * 会议接收状态
     */
    ACCEPT(1, "接受"),
    TENTATIVE(2, "暂定"),
    REFUSE(3, "拒绝");


    private final Integer val;

    private final String desc;

    /**
     * 根据类型值获取类型名称
     *
     * @param val 类型值
     * @return 类型名称
     */
    public static String getDescByVal(Integer val) {
        for (CoConferenceInvitedStatusEnum e : values()) {
            if (e.val.equals(val)) {
                return e.desc;
            }
        }
        return null;
    }

}
