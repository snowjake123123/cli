package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Objects;

/**
 * @author heyangyang
 * @since 2024-12-10
 */
@Getter
@AllArgsConstructor
public enum PermissionOperationEnum {

    DELETE(0, "删除"),
    UPDATE(1, "修改"),
    ENABLE(2, "启用"),
    DISABLE(3, "禁用");

    /**
     * 类型
     */
    private int type;

    /**
     * 描述
     */
    private String description;


    /**
     * 根据类型获取描述信息
     *
     * @param type 操作类型
     * @return 描述信息
     */
    public static String getDescription(Integer type) {
        for (PermissionOperationEnum e : PermissionOperationEnum.values()) {
            if (Objects.equals(e.getType(), type)) {
                return e.getDescription();
            }
        }
        return "";
    }

    /**
     * 是否修改权限
     *
     * @param type 操作类型
     * @return 是否是修改操作类型
     */
    public static boolean isUpdate(Integer type) {
        return Objects.equals(PermissionOperationEnum.UPDATE.getType(), type);
    }

}
