package com.huake.erp.file.api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import static com.huake.erp.file.api.constants.FileConstants.FILE_TGA_SYS_FILE;
import static com.huake.erp.file.api.constants.FileConstants.FILE_TGA_SYS_FILE_RELATED;

@Getter
@AllArgsConstructor
public enum FileMethodEnum {
    DELETE_FILE_RELATED_BY_OBJ_IDS("deleteFileRelatedByObjIds", "据业务id集合删除相关文件关联记录", FILE_TGA_SYS_FILE_RELATED),
    DELETE_FILE_RELATED_BY_OBJ_IDS_AND_OBJ_TYPE("deleteFileRelatedByObjIdsAndObjType", "根据业务id集合删除相关文件关联记录", FILE_TGA_SYS_FILE_RELATED),
    UPDATE_FILE_RELATED_SIMPLE("updateFileRelatedSimple", "批量关联附件到指定的业务数据", FILE_TGA_SYS_FILE),
    UPDATE_FILE_RELATED("updateFileRelated", "批量关联附件到指定的业务数据", FILE_TGA_SYS_FILE),
    UPDATE_FILE_RELATED_LIST("updateFileRelatedList", "批量关联附件到指定的业务数据", FILE_TGA_SYS_FILE);


    private final String methodName;

    /**
     * 方法描述
     */
    private final String description;

    /**
     * 所属标签
     */
    private final String tag;

    /**
     * 根据方法名获取枚举
     * @param methodName 方法名
     * @return 系统方法枚举
     */
    public static FileMethodEnum getByMethodName(String methodName) {
        return getByEnumName(methodName);
    }

    /**
     * 根据方法名获取枚举
     *
     * @param enumName 枚举名
     * @return 系统方法枚举
     */
    public static FileMethodEnum getByEnumName(String enumName) {
        for (FileMethodEnum methodEnum : values()) {
            if (methodEnum.name().equals(enumName)) {
                return methodEnum;
            }
        }
        return null;
    }

    /**
     * 根据标签获取方法列表
     * @param tag 标签名
     * @return 方法枚举数组
     */
    public static FileMethodEnum[] getByTag(String tag) {
        return java.util.Arrays.stream(values())
                .filter(method -> method.getTag().equals(tag))
                .toArray(FileMethodEnum[]::new);
    }
}
