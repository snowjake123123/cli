package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 文件打印支持类型枚举
 *
 * @author alan
 * @since 2024-05-27
 */
@Getter
@AllArgsConstructor
public enum PrintExtEnum {
    /**
     * pdf
     */
    PDF("pdf"),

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
    PNG("png");

    private static final List<String> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(PrintExtEnum.values()).map(PrintExtEnum::getDescription).toList();
    private final String description;


    /**
     * 检查枚举合法性
     *
     * @param description ext类型
     * @return true
     */
    public static Boolean checkValue(String description) {
        return STATUS_ENUM_VALUE_LIST.contains(description);
    }

}
