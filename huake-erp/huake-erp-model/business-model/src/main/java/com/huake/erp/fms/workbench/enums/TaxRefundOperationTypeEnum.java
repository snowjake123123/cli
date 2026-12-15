package com.huake.erp.fms.workbench.enums;

import lombok.Getter;

/**
 * 退税工作台最近操作记录操作类型。
 */
@Getter
public enum TaxRefundOperationTypeEnum {

    /**
     * 电子报关单XML文件导入。
     */
    ELECTRONIC_XML_IMPORT(1, "电子报关单XML文件导入", "导入报关单 X 单"),

    /**
     * 电子报关单XML文件删除。
     */
    ELECTRONIC_XML_DELETE(2, "电子报关单XML文件删除", "删除报关单 X 单"),

    /**
     * 退税申报单文件导入。
     */
    DECLARATION_FILE_IMPORT(3, "退税申报单文件导入", "导入文件 X 份"),

    /**
     * 退税申报单导入记录删除。
     */
    DECLARATION_IMPORT_RECORD_DELETE(4, "退税申报单导入记录删除", "删除文件 X 份"),

    /**
     * 货物报关单列表文件导入。
     */
    GOODS_LIST_FILE_IMPORT(5, "货物报关单列表文件导入", "导入报关单 X 单"),

    /**
     * 货物报关单列表文件删除。
     */
    GOODS_LIST_FILE_DELETE(6, "货物报关单列表文件删除", "删除报关单 X 单"),

    /**
     * 货物报关单单一文件导入。
     */
    GOODS_SINGLE_FILE_IMPORT(7, "货物报关单单一文件导入", "导入报关单 X 单"),

    /**
     * 货物报关单单一文件删除。
     */
    GOODS_SINGLE_FILE_DELETE(8, "货物报关单单一文件删除", "删除报关单 X 单"),

    /**
     * 货物报关单原件导入。
     */
    GOODS_ORIGINAL_IMPORT(9, "货物报关单原件导入", "导入原件 X 份"),

    /**
     * 货物报关单原件删除。
     */
    GOODS_ORIGINAL_DELETE(10, "货物报关单原件删除", "删除原件 X 份"),

    /**
     * 退税备案库文件上传。
     */
    FILING_FILE_UPLOAD(11, "退税备案库文件上传", "上传文件 X 份"),

    /**
     * 退税备案库文件删除。
     */
    FILING_FILE_DELETE(12, "退税备案库文件删除", "删除文件 X 份"),

    /**
     * 货物报关单列表导出。
     */
    GOODS_LIST_EXPORT(13, "货物报关单列表导出", "导出报关单 X 单"),

    /**
     * 退税备案库列表导出。
     */
    FILING_LIST_EXPORT(14, "退税备案库列表导出", "导出报关单 X 单"),

    /**
     * 退税备案库资料导出。
     */
    FILING_MATERIAL_EXPORT(15, "退税备案库资料导出", "导出原件 X 份"),

    FILING_WARN_RULE_SAVE(16, "备案预警规则保存", "更新备案预警规则");

    private final int value;

    private final String desc;

    /**
     * 操作说明模板，其中 X 为数量占位符，如「导入报关单 X 单」。
     */
    private final String descTemplate;

    TaxRefundOperationTypeEnum(int value, String desc, String descTemplate) {
        this.value = value;
        this.desc = desc;
        this.descTemplate = descTemplate;
    }

    /**
     * 按 value 查找枚举，未匹配返回 null。
     */
    public static TaxRefundOperationTypeEnum getByValue(Integer value) {
        if (value == null) {
            return null;
        }
        for (TaxRefundOperationTypeEnum e : values()) {
            if (e.value == value) {
                return e;
            }
        }
        return null;
    }
}
