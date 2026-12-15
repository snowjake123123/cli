package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;

/**
 * 请假累计周期聚合结果。
 *
 * @author sunxk
 * @since 2026-09-28
 */
@Getter
@Setter
public class HrAttLeaveCumulativePeriodVo {

    /**
     * 周期键，年度为 yyyy，月度为 yyyy-MM
     */
    private String periodKey;

    /**
     * 已占用分钟数
     */
    private Integer usedMinutes;
}
