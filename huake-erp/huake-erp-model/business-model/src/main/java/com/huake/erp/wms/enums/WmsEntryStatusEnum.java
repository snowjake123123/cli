package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 入库单入库状态  0 未入库 1 部分入库 2 已入库
 *
 * @author kimi
 * @since 2023-04-04
 **/
@Getter
@AllArgsConstructor
public enum WmsEntryStatusEnum {
    NO_ENTRY(0, "未入库"),
    PART_ENTRY(1, "部分入库"),
    IS_ENTRY(2, "已入库");
    private final Integer entryStatus;
    private final String entryStatusName;

    private static final Map<Integer, WmsEntryStatusEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(WmsEntryStatusEnum::getEntryStatus,
                    Function.identity()));

    /**
     * @param type 类型
     * @return 值
     */
    public static String getNameByType(Integer type) {
        return KEY_MAP.get(type).getEntryStatusName();
    }
}
