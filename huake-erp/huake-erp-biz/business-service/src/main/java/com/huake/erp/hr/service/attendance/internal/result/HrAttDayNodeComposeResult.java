package com.huake.erp.hr.service.attendance.internal.result;

import com.huake.erp.hr.entity.attendance.HrAttDayNode;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.ArrayList;
import java.util.List;

/**
 * 员工业务日节点组装结果。
 *
 * <p>承载叠加申请覆盖并合并后的最终节点，以及与节点同源计算出的四类申请分钟数。
 * 加班分钟不在此计算：它依赖打卡事实，须在事实匹配之后另行汇总。</p>
 *
 * <p>本模型是服务内部中间结构，不是前端契约，不放 {@code vo.dto}，也不继承 Entity。</p>
 *
 * @author lwk
 * @since 2026-10-12
 */
@Getter
@Setter
public class HrAttDayNodeComposeResult {

    /** 合并后的最终节点列表，已按计划时间、方向、场景稳定排序并重新编号。 */
    private List<HrAttDayNode> nodes = new ArrayList<>();

    /**
     * 扣休后的工作区间，用于在岗时段交集计算。
     */
    private List<Date[]> workIntervals = new ArrayList<>();

    /**
     * 请假、外出、出差覆盖区间，出勤扣减时合并去重。
     */
    private List<Date[]> coveredIntervals = new ArrayList<>();

    /** 请假分钟数：与当日有效工作时段的交集，重叠区间已合并。 */
    private int leaveMinutes;

    /** 外出分钟数：自然申请区间按业务日切分后累计，重叠区间已合并。 */
    private int outMinutes;

    /** 出差分钟数：与当日有效工作时段的交集，重叠区间已合并。 */
    private int travelMinutes;
}
