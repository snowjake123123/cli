package com.huake.erp.hr.entity.attendance;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 嵌入组运行版本的完整班次内容。
 *
 * @author lwk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttShiftRuleSnapshot {

    /**
     * 班次主档及弹性、严重迟到等阈值。
     */
    private HrAttShift shift;

    /**
     * 原始时段及上下班开关、跨日标志、窗口阈值。
     */
    private List<HrAttShiftSegment> segments = new ArrayList<>();

    /**
     * 休息时段及是否扣减工作时长。
     */
    private List<HrAttShiftRest> rests = new ArrayList<>();

    /**
     * 晚走次日晚到的完整规则。
     */
    private List<HrAttShiftLateArrival> lateArrivals = new ArrayList<>();
}
