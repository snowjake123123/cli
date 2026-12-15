package com.huake.erp.fms.customs.enums;

import lombok.Getter;

/**
 * 电子报关单关联单据类型。
 */
@Getter
public enum CustomsRelatedDocumentTypeEnum {
    SYSTEM_CUSTOMS_DOCUMENT("SYSTEM_CUSTOMS_DOCUMENT", "系统报关单证"),
    OUTPUT_INVOICE_STUB("OUTPUT_INVOICE_STUB", "销项发票存根"),
    INPUT_INVOICE_STUB("INPUT_INVOICE_STUB", "进项发票存根");

    private final String value;
    private final String name;

    CustomsRelatedDocumentTypeEnum(String value, String name) {
        this.value = value;
        this.name = name;
    }
}
