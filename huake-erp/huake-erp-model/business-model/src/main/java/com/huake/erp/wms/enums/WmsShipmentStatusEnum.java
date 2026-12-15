package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 出运状态  0 未出运 1 部分出运 2 已出运
 *
 * @author kimi
 * @since 2026-03-18
 **/
@Getter
@AllArgsConstructor
public enum WmsShipmentStatusEnum {
    NO_OUTBOUND(0, "未出运"),
    PART_OUTBOUND(1, "部分出运"),
    IS_OUTBOUND(2, "已出运");
    private static final Map<Integer, WmsShipmentStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(WmsShipmentStatusEnum::getStatus,
                    Function.identity()));
    private final Integer status;
    private final String name;

    /**
     * @param type 类型
     * @return 值
     */
    public static String getNameByType(Integer type) {
        return KEY_MAP.get(type).getName();
    }
}
