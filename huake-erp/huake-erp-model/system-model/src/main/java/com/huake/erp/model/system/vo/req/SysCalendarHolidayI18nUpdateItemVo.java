package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Map;

/**
 * 日历节日国际化更新项VO
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysCalendarHolidayI18nUpdateItemVo", description = "日历节日国际化更新项VO")
public class SysCalendarHolidayI18nUpdateItemVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -3026374396973669906L;

    @ApiModelProperty("资源key")
    private String resourceKey;

    @ApiModelProperty("翻译内容，key为语言编码，value为翻译值")
    private Map<String, String> translations;
}
