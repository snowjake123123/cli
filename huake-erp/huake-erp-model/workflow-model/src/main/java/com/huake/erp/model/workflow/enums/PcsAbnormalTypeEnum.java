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
public enum PcsAbnormalTypeEnum {

    AGREE(1, "自动通过"),
    REJECT(2, "自动拒绝"),
    FORWARD(3, "转交审批");

    private final Integer code;
    private final String desc;

    PcsAbnormalTypeEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 查询枚举
     *
     * @param code 代码
     * @return 枚举对象
     */
    public static PcsAbnormalTypeEnum getByCode(Integer code) {
        return Arrays.stream(PcsAbnormalTypeEnum.values())
                .filter(te -> te.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
