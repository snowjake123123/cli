package com.huake.erp.product.enums;

/**
 * 产品附件类型枚举类
 *
 * @author kimi
 * @since 2023-02-08
 **/
public enum PdAttachmentTypeEnum {
    RELEVANT_FILE(1, 7, "产品关联文件"),
    PRODUCT_PIC(0, 8, "产品图库");
    private Integer value;
    private Integer fileObjTypeValue;
    private String attachmentType;

    PdAttachmentTypeEnum(Integer value, Integer fileObjTypeValue, String attachmentType) {
        this.value = value;
        this.fileObjTypeValue = fileObjTypeValue;
        this.attachmentType = attachmentType;
    }

    /**
     * 通过值获取文件类型
     *
     * @return 文件类型值
     */
    public static Integer getFileObjTypeValueByValue(Integer value) {
        for (PdAttachmentTypeEnum codes : values()) {
            if (codes.getValue().equals(value)) {
                return codes.getFileObjTypeValue();
            }
        }
        return value;
    }

    public Integer getValue() {
        return value;
    }

    public Integer getFileObjTypeValue() {
        return fileObjTypeValue;
    }
}
