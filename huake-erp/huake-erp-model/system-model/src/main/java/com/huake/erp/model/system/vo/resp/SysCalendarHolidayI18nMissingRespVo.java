package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 日历节日国际化缺失返回VO
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Getter
@Setter
@ToString
@ApiModel(value = "SysCalendarHolidayI18nMissingRespVo", description = "日历节日国际化缺失返回VO")
public class SysCalendarHolidayI18nMissingRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -5954315569541355078L;

    @ApiModelProperty("资源类型：HOLIDAY/COUNTRY")
    private String resourceType;

    @ApiModelProperty("资源key")
    private String resourceKey;

    @ApiModelProperty("来源英文名称")
    private String sourceNameEn;

    @ApiModelProperty("来源中文名称")
    private String sourceNameZh;

    @ApiModelProperty("当地语言名称")
    private String localName;

    @ApiModelProperty("缺失语言列表")
    private List<String> missingLanguages;

    @ApiModelProperty("已有翻译")
    private Map<String, String> existingTranslations = new LinkedHashMap<>();
}
