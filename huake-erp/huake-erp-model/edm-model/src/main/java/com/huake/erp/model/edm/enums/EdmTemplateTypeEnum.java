package com.huake.erp.model.edm.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * EDM模板类型
 *
 * @author xiaokang
 * @since 2024-07-04
 */
@Getter
@AllArgsConstructor
public enum EdmTemplateTypeEnum {

    COMMON(0, "公共模板"),

    PERSONAL(1, "个人模板"),

    RECOMMEND(2, "推荐模板");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(EdmTemplateTypeEnum.values()).map(EdmTemplateTypeEnum::getKey).toList();

    private final Integer key;

    private final String value;


}
