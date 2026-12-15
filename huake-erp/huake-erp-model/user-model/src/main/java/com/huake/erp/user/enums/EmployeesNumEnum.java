package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 试用版本与员工数量对应枚举
 *
 * @author lwk
 * @date 2025/08/25
 */
@Getter
@AllArgsConstructor
public enum EmployeesNumEnum {

    /**
     * 基础版员工数量
     */
    ONE_TO_TEN(1, "1~10", 1L, "基础版", 1867081325295681536L),

    /**
     * 专业版员工数量
     */
    TEN_TO_THIRTY(2, "10~30", 8L, "专业版", 1867078126308409344L),

    /**
     * 企业版员工数量
     */
    THIRTY_TO_FIFTY(3, "30~50", 2L, "企业版", 1867076236216614912L),

    /**
     * 旗舰版员工数量
     */
    FIFTY_ABOVE(4, "50以上", 3L, "旗舰版", 1867023920458788864L);

    private static final List<Integer> ALL_VALUE_LIST =
            Arrays.stream(EmployeesNumEnum.values()).map(EmployeesNumEnum::getValue).toList();

    private static final List<Long> ALL_TRIAL_TENANT_ID =
            Arrays.stream(EmployeesNumEnum.values()).map(EmployeesNumEnum::getTenantId).toList();

    private static final List<Long> ALL_PV_ID_LIST =
            Arrays.stream(EmployeesNumEnum.values()).map(EmployeesNumEnum::getPvId).toList();

    private final int value;
    private final String description;
    private final Long pvId;
    private final String pvName;
    private final Long tenantId;


    /**
     * 检查枚举合法性
     *
     * @param value v
     * @return true
     */
    public static Boolean checkValue(Integer value) {
        return ALL_VALUE_LIST.contains(value);
    }

    /**
     * 检查枚举合法性
     *
     * @param tenantId 租户的id
     * @return true
     */
    public static Boolean checkTenantId(Long tenantId) {
        return ALL_TRIAL_TENANT_ID.contains(tenantId);
    }

    public static EmployeesNumEnum getByTenantId(Long tenantId) {
        for (EmployeesNumEnum value : EmployeesNumEnum.values()) {
            if (value.getTenantId().equals(tenantId)) {
                return value;
            }
        }
        return null;
    }

    public static EmployeesNumEnum getByPvId(Long pvId) {
        for (EmployeesNumEnum valueEnum : EmployeesNumEnum.values()) {
            if (valueEnum.getPvId().equals(pvId)) {
                return valueEnum;
            }
        }
        return null;
    }
}
