package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 本次月份查询单个员工批次的事实，使用后即释放，不跨权限或请求缓存。
 *
 * @author sunxk
 * @since 2026-11-23
 */
@Getter
@Setter
public class HrAttConfirmMonthDataDto {
    /** 本批实际发起的事实/展示Mapper查询数，用于SQL次数回归观测。 */
    private int sourceQueryCount;
    /** 合并并补全展示后的人员日；每批最多200名员工。 */
    private final Map<Long, List<HrAttConfirmDaySourceDto>> days = new LinkedHashMap<>();
    /** 申请次数及外勤打卡次数，缺失用户按0处理。 */
    private final Map<Long, HrAttConfirmFactsDto> facts = new LinkedHashMap<>();
    /** 同用户、同假期类型的冻结汇总，维持既有稳定排序。 */
    private final Map<Long, List<HrAttConfirmLeaveFactDto>> leaves = new LinkedHashMap<>();
    /** 有效出差行程，用于半日去重及预览版本摘要。 */
    private final Map<Long, List<HrAttConfirmTravelSegmentDto>> travels = new LinkedHashMap<>();
}
