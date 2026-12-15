package com.huake.erp.fms.customs.enums;

import lombok.Getter;

/**
 * 电子报关单导入结果状态。
 */
@Getter
public enum CustomsImportResultStatusEnum {
    SUCCESS(1), SKIPPED(2), FAILED(3), MATCH_EXCEPTION(4);

    private final int value;

    CustomsImportResultStatusEnum(int value) {
        this.value = value;
    }
}
