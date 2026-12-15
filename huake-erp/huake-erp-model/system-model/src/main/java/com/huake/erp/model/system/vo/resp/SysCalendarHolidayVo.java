package com.huake.erp.model.system.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 日历节日VO
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Getter
@Setter
@ToString
@EqualsAndHashCode
@NoArgsConstructor
@ApiModel(value = "SysCalendarHolidayVo", description = "日历节日VO")
public class SysCalendarHolidayVo implements Serializable {

    @Serial
    private static final long serialVersionUID = -1582547369840399841L;

    @ApiModelProperty("节日id")
    private Long holidayId;

    @ApiModelProperty("节日日期")
    private String holidayDate;

    @ApiModelProperty("当前语言节日名称")
    private String holidayName;

    @ApiModelProperty("当地语言节日名称")
    private String localName;

    @ApiModelProperty("国家二字码")
    private String countryAlpha2;

    @ApiModelProperty("当前语言国家名称")
    private String countryName;

    @ApiModelProperty("展示范围名称")
    private String scopeName;

    @ApiModelProperty("地区编码")
    private String regionCode;

    @ApiModelProperty("当前语言地区名称")
    private String regionName;

    @ApiModelProperty("是否全国性节日")
    private Boolean globalFlag;

    @ApiModelProperty("节日本体类型")
    private Integer holidayType;

    @ApiModelProperty("节日本体类型名称")
    private String holidayTypeName;

    @ApiModelProperty("日期状态")
    private Integer dayStatus;

    @ApiModelProperty("日期状态名称")
    private String dayStatusName;

    @ApiModelProperty("是否全天")
    private Boolean allDay;

    @ApiModelProperty("是否只读")
    private Boolean readOnly = true;

    @ApiModelProperty("展示排序")
    private Integer sortNo;
}
