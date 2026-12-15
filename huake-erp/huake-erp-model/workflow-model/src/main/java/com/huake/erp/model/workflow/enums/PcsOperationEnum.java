package com.huake.erp.model.workflow.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 审核操作枚举
 *
 * @author wangkai
 * @since 2023-03-02
 */
@Getter
public enum PcsOperationEnum {
    AGREE(0, "审核通过"),
    REJECT(1, "审核驳回"),
    RETURN(4, "审批拒绝"),
    REVOKED(2, "反审核"),
    TRANSMIT(3, "转交");

    private static final List<Integer> CODE_LIST =
            Arrays.stream(PcsOperationEnum.values()).map(PcsOperationEnum::getCode).toList();

    /**
     * 代码
     */
    private final Integer code;
    /**
     * 描述
     */
    private final String desc;

    PcsOperationEnum(Integer code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    /**
     * 检查枚举合法性
     *
     * @param code 类型代码
     * @return 结果
     */
    public static boolean checkCode(Integer code) {
        return CODE_LIST.contains(code);
    }


    /**
     * 获取枚举
     *
     * @param code 类型代码
     * @return 枚举对象
     */
    public static PcsOperationEnum getByCode(Integer code) {
        return Arrays.stream(PcsOperationEnum.values())
                .filter(te -> te.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
