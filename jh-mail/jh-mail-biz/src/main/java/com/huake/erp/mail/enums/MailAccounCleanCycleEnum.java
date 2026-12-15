package com.huake.erp.mail.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 邮箱清理周期
 *
 * @author xiaokang
 * @since 2024-02-01
 */
@Getter
@AllArgsConstructor
public enum MailAccounCleanCycleEnum {

    ONE_WEEK(1, "最近7天", 168),
    ONE_MONTH(2, "最近30天", 720),
    THREE_MONTH(3, "最近3个月", 2160);


    private static final Map<Integer, MailAccounCleanCycleEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(MailAccounCleanCycleEnum::getKey, Function.identity()));


    private final Integer key;
    private final String desc;
    private final Integer value;


    /**
     * 检查枚举合法性
     *
     * @param key 邮箱类型
     * @return #{@link Boolean}
     */
    public static Boolean checkKey(Integer key) {
        return KEY_MAP.containsKey(key);
    }


    /**
     * @param key 类型
     * @return 值
     */
    public static Integer getValueByKey(Integer key) {
        return KEY_MAP.get(key).getValue();
    }

}
