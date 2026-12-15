package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 汇报链接收方式枚举（co_wr_rule_chain.receive_type）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Getter
@AllArgsConstructor
public enum ReceiveTypeEnum {

    /**
     * 一级主管
     */
    FIRST_LEADER(1, "一级主管"),

    /**
     * 二级主管
     */
    SECOND_LEADER(2, "二级主管"),

    /**
     * N级主管
     */
    NTH_LEADER(3, "N级主管"),

    /**
     * 指定岗位
     */
    DESIGNATED_POST(4, "指定岗位"),

    /**
     * 指定人员
     */
    DESIGNATED_USER(5, "指定人员");

    /**
     * 接收方式编码
     */
    private final Integer code;

    /**
     * 接收方式名称
     */
    private final String desc;

    /**
     * 按编码解析枚举
     *
     * @param code 接收方式编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static ReceiveTypeEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (ReceiveTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
