package com.huake.erp.wms.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * 入库检验状态
 *
 * @author kimi
 * @since 2023-08-31
 **/
@AllArgsConstructor
@Getter
public enum WmsInspectionStatusEnum {

    EMPTY(1, "空"),
    NO_INSPECTION(2, "未送检"),
    SUBMITTED_INSPECTION(3, "已送检"),
    VERIFIED(4, "已检验");


    private final Integer value;

    private final String desc;

    /**
     * 解析普通保存的检验状态，保留质检开关调整与既有换货重检入口。
     *
     * @param currentStatus 库中检验状态
     * @param requestedStatus 页面检验状态
     * @return 允许保存的检验状态
     */
    public static Integer resolveSaveStatus(Integer currentStatus, Integer requestedStatus) {
        // 送检中不能回退；保存不能直接写成已送检或已检验，已检验仅保留既有 4→2 换货重检
        if (Objects.equals(currentStatus, SUBMITTED_INSPECTION.getValue())
                || (!Objects.equals(requestedStatus, EMPTY.getValue())
                && !Objects.equals(requestedStatus, NO_INSPECTION.getValue()))
                || (Objects.equals(currentStatus, VERIFIED.getValue())
                && Objects.equals(requestedStatus, EMPTY.getValue()))) {
            return currentStatus;
        }
        return requestedStatus;
    }
}
