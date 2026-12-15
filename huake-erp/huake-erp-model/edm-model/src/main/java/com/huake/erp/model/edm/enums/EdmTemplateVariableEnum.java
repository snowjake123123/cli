package com.huake.erp.model.edm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * EDM模板变量
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Getter
@AllArgsConstructor
public enum EdmTemplateVariableEnum {

    CONTACT_NAME("联系人名称", "{{TEMP.CONTACT_NAME}}");


    private final String key;

    private final String value;


}
