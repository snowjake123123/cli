package com.huake.erp.system.service.holiday.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * 日历节日生成规则
 *
 * @author 杨海生
 * @since 2026-05-08
 */
@Getter
@Setter
public class CalendarHolidayRuleVo {

    private String holidayCode;

    private String sourceTypeCode;

    private String holidayNameZh;

    private String holidayNameEn;

    private String localName;

    private String countryAlpha2;

    private String countryNameZh;

    private String countryNameEn;

    private Boolean globalFlag;

    private Integer holidayType;

    private Integer sortNo;

    private String ruleType;

    private Integer month;

    private Integer day;

    private Integer weekOfMonth;

    private Integer dayOfWeek;

    private String solarTermCode;
}
