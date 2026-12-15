package com.huake.erp.schedule.vo;

import lombok.Data;

import java.util.List;

/**
 * 自定义周期规则vo
 *
 * @author lwk
 * @date 2024/10/07
 */
@Data
public class CustomScheduleRuleVo {

    /**
     * 重复频率（如 1天、2周、3月、4年）
     */
    private Integer frequency;

    /**
     * 重复的间隔
     */
    private Integer interval;

    /**
     * 每周星期几（数组），frequency为：weekly，monthly时存储值
     * 1-7分别代表周一到周日
     */
    private List<Integer> daysOfWeek;

    /**
     * 每年的那一天，frequency为：yearly时存储值
     */
    private String daysOfYear;

    /**
     * frequency为：monthly时，每月的第几个星期
     * frequency为：monthly时，每月的第几天
     */
    private Integer whichNumber;
}
