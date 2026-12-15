package com.huake.erp.system.service.holiday.dto;

import lombok.Getter;
import lombok.Setter;

/**
 * 中国官方调休配置
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Getter
@Setter
public class ChinaHolidayConfigVo {

    private String holidayDate;

    private String holidayNameZh;

    private String holidayNameEn;

    private String localName;

    private String countryAlpha2;

    private String countryNameZh;

    private String countryNameEn;

    private String regionCode;

    private String regionNameZh;

    private String regionNameEn;

    private Boolean globalFlag;

    private Integer holidayType;

    private Integer dayStatus;

    private Integer sourceType;

    private Integer sortNo;
}
