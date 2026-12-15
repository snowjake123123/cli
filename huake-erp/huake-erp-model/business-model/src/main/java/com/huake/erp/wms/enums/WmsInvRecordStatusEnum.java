package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum WmsInvRecordStatusEnum {
    NORM(0, "正常"),
    LOCKED(1, "锁定中"),
    CANCELED(2, "已作废");

    private final Integer value;
    private final String desc;

    public static String getDescByValue(Integer value) {
        for (WmsInvRecordStatusEnum item : WmsInvRecordStatusEnum.values()) {
            if (item.getValue().equals(value)) {
                return item.getDesc();
            }
        }
        return null;
    }
}
