package com.huake.erp.ad.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 广告申请状态枚举
 *
 * @author 苗朝府
 * @since 2026-07-24
 */
@Getter
@AllArgsConstructor
public enum AdApplyStatusEnum {

    /** 未提交 */
    DRAFT(0, "未提交"),
    /** 审核中 */
    PENDING(1, "审核中"),
    /** 审核通过 */
    APPROVED(2, "审核通过"),
    /** 审核驳回 */
    REJECTED(3, "审核驳回"),
    /** 执行中 */
    EXECUTING(4, "执行中"),
    /** 已完成 */
    COMPLETED(5, "已完成");

    private final Integer code;
    private final String desc;

    /**
     * 根据code获取描述
     */
    public static String getDescByCode(Integer code) {
        if (code == null) {
            return "";
        }
        for (AdApplyStatusEnum e : values()) {
            if (e.getCode().equals(code)) {
                return e.getDesc();
            }
        }
        return "";
    }
}
