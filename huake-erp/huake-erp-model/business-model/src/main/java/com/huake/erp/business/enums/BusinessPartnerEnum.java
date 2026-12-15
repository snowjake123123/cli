package com.huake.erp.business.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 业务伙伴关联类型枚举类
 *
 * @author yuan.y
 * @version 1.0
 * @since 2023-01-12
 */
@Getter
@AllArgsConstructor
public enum BusinessPartnerEnum {
    /**
     * 供货商 0
     */
    SUPPLIER(0, "供货商", "Supplier", "BusinessPartnerEnum.Supplier"),
    /**
     * 承运商 1
     */
    CARRIER(1, "承运商", "Carrier", "BusinessPartnerEnum.Carrier"),
    /**
     * 服务商 2
     */
    DEALINGS(2, "服务商", "DealingsCompany", "BusinessPartnerEnum.DealingsCompany"),
    /**
     * 客户 3
     */
    CUSTOMER(3, "客户", "Customer", "BusinessPartnerEnum.Customer");

    /**
     * 字段类型值
     */
    private final Integer value;

    /**
     * 关联类型名称
     */
    private final String description;

    /**
     * 模块类型
     */
    private final String moduleName;

    private final String i18nKey;


    private static final Map<Integer, BusinessPartnerEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BusinessPartnerEnum::getValue,
                    Function.identity()));

    private static final Map<String, BusinessPartnerEnum> MODULE_NAME_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(BusinessPartnerEnum::getModuleName,
                    Function.identity()));

    /**
     * @param value 类型
     * @return 值
     */
    public static String getNameByValue(Integer value) {
        if (value == null) {
            return "";
        }
        return KEY_MAP.get(value).getDescription();
    }

    /**
     * @param moduleName 类型
     * @return 值
     */
    public static String getNameByModuleName(String moduleName) {
        if (MODULE_NAME_MAP.containsKey(moduleName)) {
            return MODULE_NAME_MAP.get(moduleName).getDescription();
        }
        return null;
    }
}
