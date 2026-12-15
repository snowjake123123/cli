package com.huake.erp.model.base.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.List;

/**
 * 计划基础枚举
 *
 * @author zhangfan
 * @since 2024-03-29
 **/
@Getter
@AllArgsConstructor
public enum PlanBaseEnum {
    DYNAMIC(1, "动态"),
    COMMENTS(2, "评论"),
    PARTICIPANT(1, "参与人"),
    MANAGER(2, "负责人"),
    RECIPIENT(3, "抄送人"),
    DRAFT_TRUE(1, "是草稿"),
    DRAFT_FALSE(0, "不是草稿");


    private final Integer value;
    /**
     * 获取值集合
     */
    private static final List<Integer> PD_PLATE_NAMEENUM_VALUE_LIST =
            Arrays.stream(PlanBaseEnum.values()).map(PlanBaseEnum::getValue).toList();
    private final String plateName;


    /**
     * 检查枚举合法性
     *
     * @param value 板块类型
     * @return 是否在枚举范围内
     */
    public static Boolean checkValue(Integer value) {
        return PD_PLATE_NAMEENUM_VALUE_LIST.contains(value);
    }

}
