package com.huake.erp.fms.enums;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 发票存根-核销状态枚举
 *
 * @author kimi
 * @since 2026-06-11
 **/
@Getter
public enum FmsWriteOffStatusEnum {

    RED_NO_WRITE_OFF(-1, "红字-不参与核销"),
    NOT_WRITTEN_OFF(0, "未核销"),
    PART_WRITTEN_OFF(1, "部分核销"),
    WRITTEN_OFF(2, "已核销");

    private static final Map<Integer, FmsWriteOffStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(FmsWriteOffStatusEnum::getStatus, Function.identity()));
    private final Integer status;
    private final String name;

    FmsWriteOffStatusEnum(Integer status, String name) {
        this.status = status;
        this.name = name;
    }

    /**
     * @param status 值
     * @return 名称
     */
    public static String getNameByStatus(Integer status) {
        FmsWriteOffStatusEnum e = KEY_MAP.get(status);
        return e == null ? null : e.getName();
    }
}
