package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 其他出入库单业务类型
 *
 * @author kimi
 * @since 2023-04-04
 **/
@Getter
@AllArgsConstructor
public enum WmsOtherBusinessEnum {
    INVENTORY_PROFIT_ENTRY(1, "盘盈入库"),
    TEMPORARILY_TRANSFER_ENTRY(2, "借调入库"),
    OTHER_ENTRY(3, "其他入库"),
    INVENTORY_LOSSES_OUTBOUND(4, "盘亏出库"),
    TEMPORARILY_OUTBOUND(5, "借调出库"),
    OTHER_OUTBOUND(6, "其他出库");
    private final Integer otherBusinessType;
    private final String otherBusinessTypeName;

    private static final Map<Integer, WmsOtherBusinessEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(WmsOtherBusinessEnum::getOtherBusinessType,
                    Function.identity()));

    /**
     * @param type 类型
     * @return 值
     */
    public static String getNameByType(Integer type) {
        if (type == null) {
            return "";
        }
        WmsOtherBusinessEnum businessType = KEY_MAP.get(type);
        return businessType == null ? "" : businessType.getOtherBusinessTypeName();
    }
}
