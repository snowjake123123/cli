package com.huake.erp.system.service.holiday.dto;

import com.google.common.collect.Lists;
import com.huake.erp.model.system.entity.SysCalendarHoliday;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 节日数据提供方返回结果
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Getter
@Setter
public class SysCalendarHolidayProviderResult {

    /**
     * 是否完整同步，完整同步时允许禁用来源中已经失效的旧数据
     */
    private Boolean complete = true;

    private List<SysCalendarHoliday> holidays = Lists.newArrayList();
}
