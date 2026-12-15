package com.huake.erp.user.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * 角色类型
 *
 * @author xiaokang
 * @since 2022-11-09
 */

@Getter
@AllArgsConstructor
public enum RoleTypeEnum {

    SUPER_ROOT_ROLE(0, "SUPER_ROOT_ROLE", "系统超级管理员"),

    TENANT_SUPER_ROLE(1, "TENANT_SUPER_ROLE", "租户管理员"),

    GENERAL_MANAGER(2, "GENERAL_MANAGER", "总经理"),

    NORMAL_ROLE(3, "NORMAL_ROLE", "组织|公司普通角色");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(RoleTypeEnum.values()).map(RoleTypeEnum::getRoleType).toList();
    private final Integer roleType;
    private final String roleCode;
    private final String roleName;


    /**
     * 检查枚举合法性
     *
     * @return boolean
     */
    public static Boolean checkValue(Integer roleType) {
        return STATUS_ENUM_VALUE_LIST.contains(roleType);
    }

    /**
     * 查询名称
     *
     * @param value value
     * @return name
     */
    public static String getName(Integer value) {
        for (RoleTypeEnum e : RoleTypeEnum.values()) {
            if (Objects.equals(e.getRoleType(), value)) {
                return e.getRoleName();
            }
        }
        return "";
    }

}
