package com.huake.erp.model.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 系统参数 key
 *
 * @author heyangyang
 * @since 2024-03-13
 */
@Getter
@AllArgsConstructor
public enum TemplateTypeEnum {

    /**
     * 设计器模板
     */
    DESIGNER_PRINT(0, "设计器模板"),

    /**
     * word模板
     */
    WORD_PRINT(1, "word模板"),
    /**
     * excel模板
     */
    EXCEL_PRINT(2, "excel模板");

    private final Integer type;
    private final String desc;

    /**
     * 是否是word模板打印
     *
     * @param type 模板类型
     * @return true 是 false 否
     */
    public static boolean isWordPrint(Integer type) {
        return type.equals(WORD_PRINT.type);
    }

    /**
     * 是否是excel模板打印
     *
     * @param type 模板类型
     * @return true 是 false 否
     */
    public static boolean isExcelPrint(Integer type) {
        return type.equals(EXCEL_PRINT.type);
    }


    /**
     * 是否是word或者excel模板打印
     *
     * @param type 模板类型
     * @return true 是 false 否
     */
    public static boolean isWordOrExcelPrint(Integer type) {
        if (isWordPrint(type) || isExcelPrint(type)) {
            return Boolean.TRUE;
        } else {
            return Boolean.FALSE;
        }
    }


}
