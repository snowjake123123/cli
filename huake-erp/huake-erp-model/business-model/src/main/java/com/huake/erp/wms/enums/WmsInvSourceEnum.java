package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum WmsInvSourceEnum {
    SYSTEM(1, "系统生成"),
    IMPORT(2, "第三方导入");

    private final Integer value;
    private final String desc;

    public static String getDescByValue(Integer value) {
        for (WmsInvSourceEnum item : WmsInvSourceEnum.values()) {
            if (item.getValue().equals(value)) {
                return item.getDesc();
            }
        }
        return null;
    }

}
