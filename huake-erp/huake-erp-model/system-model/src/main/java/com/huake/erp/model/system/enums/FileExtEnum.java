package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 文件后缀枚举
 *
 * @author heyangyang
 * @since 2025-02-06
 */
@Getter
@AllArgsConstructor
public enum FileExtEnum {    PDF("pdf"),

    /**
     * jpeg
     */
    JPEG("jpeg"),

    /**
     * jpg
     */
    JPG("jpg"),

    /**
     * png
     */
    PNG("png"),

    /**
     * png
     */
    XLSX("xlsx");

    private final String description;

}
