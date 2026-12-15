package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2023-04-19
 */
@Getter
@AllArgsConstructor
public enum DeleteTypeEnum {

    /*
     * 删除（逻辑删除）
     */
    LOGICALLY_DELETE(0, "删除（邮件指的是标记为已删除邮件）"),
    /*
     *禁用
     */
    PHYSICAL_DELETE(1, "彻底删除（邮件指的是移动到回收站）");

    private static final List<Integer> STATUS_ENUM_VALUE_LIST =
            Arrays.stream(DeleteTypeEnum.values()).map(DeleteTypeEnum::getKey).toList();
    private final Integer key;
    private final String value;


    /**
     * 校验枚举合法性
     *
     * @param key key
     * @return value 是否存在
     */
    public static Boolean checkValue(Integer key) {
        return STATUS_ENUM_VALUE_LIST.contains(key);
    }

}
