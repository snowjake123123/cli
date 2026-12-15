package com.huake.erp.crm.enums;

import com.huake.erp.model.base.enums.EnableDisableEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.List;

/**
 * @author jiangzc
 * @since 2022-12-02
 */
@Getter
@AllArgsConstructor
public enum CustomerStatusEnum {
    /*
     * 常规状态
     */
    RECYCLE(-1, "回收站", "crm.customer.status.recycle"),
    /*
     * 常规状态
     */
    NORMAL(0, "私海客户", "crm.customer.status.private.sea"),
    /*
     * 公海池
     */
    PUBLIC(1, "公海客户", "crm.customer.status.public"),
    /*
     * 客户池
     */
    CUSTOMER_POOL(2, "静默客户", "crm.customer.status.customer.pool"),
    /*
     * 黑名单
     */
    BLACK_LIST(3, "黑名单客户", "crm.customer.status.black.list");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(EnableDisableEnum.values()).map(EnableDisableEnum::getValue).toList();

    private final Integer value;

    private final String location;

    private final String i18nKey;


    /**
     * 检查枚举合法性
     *
     * @param value v
     * @return true or false
     */
    public static Boolean checkValue(Integer value) {
        return STATUS_ENUM_VALUE_LIST.contains(value);
    }

    /**
     * 获取位置信息
     *
     * @param value 数据库类型值
     */
    public static String getLocation(Integer value) {
        for (CustomerStatusEnum customerStatusEnum : values()) {
            if (customerStatusEnum.getValue().equals(value)) {
                return customerStatusEnum.getLocation();
            }
        }
        return StringUtils.EMPTY;
    }

    public static String getI18nKey(Integer value) {
        for (CustomerStatusEnum customerStatusEnum : values()) {
            if (customerStatusEnum.getValue().equals(value)) {
                return customerStatusEnum.getI18nKey();
            }
        }
        return StringUtils.EMPTY;
    }

    /**
     * 检查枚举合法性
     *
     * @param value v
     * @return true or false
     */
    public static CustomerStatusEnum getEnumByValue(Integer value) {
        for (CustomerStatusEnum customerStatusEnum : values()) {
            if (customerStatusEnum.getValue().equals(value)) {
                return customerStatusEnum;
            }
        }
        return null;
    }

}
