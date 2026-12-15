package com.huake.erp.system.service.holiday;

import com.huake.erp.system.service.holiday.dto.SysCalendarHolidayProviderResult;

/**
 * 日历节日数据提供方
 *
 * @author 杨海生
 * @since 2026-05-06
 */
public interface SysCalendarHolidayProvider {

    /**
     * 查询指定年份范围内的节日数据
     *
     * @param startYear 开始年份
     * @param endYear   结束年份
     * @return 节日同步结果
     */
    SysCalendarHolidayProviderResult listHolidays(Integer startYear, Integer endYear);
}
