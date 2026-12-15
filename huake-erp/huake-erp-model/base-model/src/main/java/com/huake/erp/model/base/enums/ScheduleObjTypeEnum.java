package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 周期应用对象类型枚举
 *
 * @author lw
 * @date 2024/10/09
 */
@Getter
@AllArgsConstructor
public enum ScheduleObjTypeEnum {

    /**
     * 任务模板周期
     */
    TASK_TEMPLATE_SCHEDULE(1, "任务模板"),
    /**
     * 任务逾期提醒
     */
    TASK_EXPIRE_REMIND(2, "任务逾期提醒"),
    /**
     * 任务模板周期
     */
    CONFERENCE_TEMPLATE_SCHEDULE(3, "会议模板"),
    /**
     * 库存预警周期
     */
    INVENTORY_WARNING_SCHEDULE(4, "库存预警");
    
    private static final List<Integer> SCHEDULE_ENUM_VALUE_LIST =
            Arrays.stream(ScheduleObjTypeEnum.values()).map(ScheduleObjTypeEnum::getObjType).toList();
    private static final Map<Integer, ScheduleObjTypeEnum> KEY_MAP =
            Arrays.stream(values()).collect(Collectors.toMap(ScheduleObjTypeEnum::getObjType, Function.identity()));

    private final Integer objType;

    private final String objName;

    /**
     * 将key转换为枚举
     *
     * @param key 枚举key
     * @return #{@link FileObjTypeEnum}
     */
    public static String parseValue(Integer key) {
        if (!checkValue(key)) {
            return null;
        }
        return KEY_MAP.get(key).getObjName();
    }

    /**
     * 判断value是否存在
     *
     * @param objType 枚举key
     * @return true or false
     */
    public static Boolean checkValue(Integer objType) {
        return SCHEDULE_ENUM_VALUE_LIST.contains(objType);
    }

    /**
     * 判断枚举是否存在
     *
     * @param scheduleObjTypeEnum 枚举
     * @return true or false
     */
    public static Boolean check(ScheduleObjTypeEnum scheduleObjTypeEnum) {
        return checkValue(scheduleObjTypeEnum.getObjType());
    }

    /**
     * 获取枚举
     *
     * @param objType 值
     * @return 枚举
     */
    public static ScheduleObjTypeEnum getByObjType(Integer objType) {
        return KEY_MAP.get(objType);
    }

}
