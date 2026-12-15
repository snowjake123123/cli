package com.huake.erp.model.workflow.enums;

import lombok.Getter;

import java.util.Arrays;

/**
 * 流程节点结果枚举
 *
 * @author wangkai
 * @since 2023-03-02
 */
@Getter
public enum PcsApproveResultEnum {

    PENDING(0, "待审核", "pcs.approve.result.pending"),
    AGREED(1, "审核通过", "pcs.approve.result.agreed"),
    REJECTED(2, "审核驳回", "pcs.approve.result.rejected"),
    FORWARD(3, "转交", "pcs.approve.result.forward"),
    BACKEND(4, "撤销审核", "pcs.approve.result.backend"),
    START(5, "发起审核", "pcs.approve.result.start"),
    RETURNED(6, "审批拒绝", "pcs.approve.result.returned");

    private final Integer code;
    private final String desc;
    private final String i18nKey;

    PcsApproveResultEnum(Integer code, String desc, String i18nKey) {
        this.code = code;
        this.desc = desc;
        this.i18nKey = i18nKey;
    }

    /**
     * 查询枚举
     *
     * @param code 代码
     * @return 枚举对象
     */
    public static PcsApproveResultEnum getByCode(Integer code) {
        return Arrays.stream(PcsApproveResultEnum.values())
                .filter(te -> te.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
