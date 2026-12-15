package com.huake.erp.co.enums.report;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 报告提交方式枚举（co_wr_record.submit_mode / co_wr_rule.submit_modes）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Getter
@AllArgsConstructor
public enum SubmitModeEnum {

    /**
     * 在线填写
     */
    ONLINE(1, "在线填写"),

    /**
     * 文件上传（季度复盘/年度述职）
     */
    FILE(2, "文件上传");

    /**
     * 提交方式编码
     */
    private final Integer code;

    /**
     * 提交方式名称
     */
    private final String desc;

    /**
     * 按编码解析枚举
     *
     * @param code 提交方式编码
     * @return 匹配的枚举，无匹配返回 null
     */
    public static SubmitModeEnum of(Integer code) {
        if (code == null) {
            return null;
        }
        for (SubmitModeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
