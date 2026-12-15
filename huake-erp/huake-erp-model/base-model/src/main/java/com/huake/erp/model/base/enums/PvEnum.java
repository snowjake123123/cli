package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 产品类型:1SAAS基础版、2SAAS企业版、3SAAS旗舰版、4独立部署基础版、5独立部署企业版、6独立部署旗舰版、7用户注册体验版
 *
 * @author xiaokang
 * @since 2023-01-08
 */
@Getter
@AllArgsConstructor
public enum PvEnum {

    SAAS_BASE(1L, "SAAS基础版"),
    SAAS_PROFESSIONAL(8L, "SAAS专业版"),
    SAAS_ENTERPRISE(2L, "SAAS企业版"),
    SAAS_ULTIMATE(6L, "SAAS旗舰版");

    private static final List<Long> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(PvEnum.values()).map(PvEnum::getValue).toList();


    private static final Map<Long, PvEnum> VALUE_MAP = Arrays.stream(PvEnum.values())
            .collect(Collectors.toMap(PvEnum::getValue, Function.identity()));

    private final Long value;

    private final String description;

    /**
     * 获取
     *
     * @param value 版本
     * @return PvEnum
     */
    public static PvEnum parseValue(Long value) {
        return VALUE_MAP.get(value);
    }

    /**
     * 获取
     *
     * @param value 版本
     * @return PvEnum
     */
    public static String get(Long value) {
        if (Objects.isNull(value)) {
            return null;
        }
        return VALUE_MAP.get(value).getDescription();
    }

    /**
     * 检查枚举合法性
     *
     * @param value 版本
     * @return 是否存在
     */
    public static Boolean checkValue(Long value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }

}
