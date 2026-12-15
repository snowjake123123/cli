package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 审批流程操作场景枚举
 *
 * @author xiaokang
 * @since 2026-04-07
 */
@Getter
@AllArgsConstructor
public enum PcsBillOperationScenarioEnum {
    SUBMIT(0, "单据提交", "PcsBillOperationScenarioEnum.SUBMIT"),
    EDIT(1, "单据修改", "PcsBillOperationScenarioEnum.EDIT"),
    DELETE(2, "单据删除", "PcsBillOperationScenarioEnum.DELETE"),
    CANCEL(3, "单据取消", "PcsBillOperationScenarioEnum.CANCEL"),
    RECORD_MIGRATE(9, "跟进记录迁移", "PcsBillOperationScenarioEnum.RECORD_MIGRATE");

    private static final List<Integer> CODE_LIST =
            Arrays.stream(PcsBillOperationScenarioEnum.values()).map(PcsBillOperationScenarioEnum::getCode).toList();

    /**
     * 代码
     */
    private final Integer code;
    /**
     * 描述
     */
    private final String desc;
    /**
     * 国际化key
     */
    private final String i18nKey;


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
    public static PcsBillOperationScenarioEnum getByCode(Integer code) {
        return Arrays.stream(PcsBillOperationScenarioEnum.values())
                .filter(te -> te.getCode().equals(code))
                .findFirst()
                .orElse(null);
    }
}
