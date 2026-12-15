package com.huake.erp.system.service.holiday.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * Nager.Date 节日返回
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Getter
@Setter
public class NagerHolidayResp {

    private String date;

    private String localName;

    private String name;

    private String countryCode;

    private Boolean global;

    private List<String> counties;

    private List<String> types;
}
