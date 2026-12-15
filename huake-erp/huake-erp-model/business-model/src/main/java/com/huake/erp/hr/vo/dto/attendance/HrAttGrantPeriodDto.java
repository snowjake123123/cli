package com.huake.erp.hr.vo.dto.attendance;

import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 假期发放周期计算结果（区间 [startDate, endDate)，endDate 为下一周期开始日）。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
public final class HrAttGrantPeriodDto {

    /**
     * 发放周期标识，年周期如2026，月周期如2026-01
     */
    private String periodKey;

    /**
     * 周期开始日（含）
     */
    private Date startDate;

    /**
     * 下一周期开始日（不含，即本周期结束日的次日）
     */
    private Date endDate;
}
