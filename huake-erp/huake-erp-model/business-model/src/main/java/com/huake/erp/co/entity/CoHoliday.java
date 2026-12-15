package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * 节日日期(CoTaskTag)实体类
 *
 * @author lw
 * @since 2024-08-23 17:05:33
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "co_holiday")
@ApiModel(value = "CoHoliday", description = "节日日期-实体类")
public class CoHoliday {
    /**
     * 主键id
     */
    @ApiModelProperty("主键id")
    @TableId
    private Long id;
    /**
     * 名称
     */
    @ApiModelProperty("名称")
    private String name;
    /**
     * 节日日期
     */
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("节日日期")
    private Date date;
    /**
     * 年份
     */
    @ApiModelProperty("年份")
    private String year;
    /**
     * 节假日类型: 2：放假（含节假日和休息日），3：补班
     */
    @ApiModelProperty("节假日类型:2：放假（含节假日和休息日），3：补班")
    @TableField(value = "type")
    private Integer type;

    /**
     * 放假日期性质：1节假日 2休息日；补班日期为空。
     */
    @ApiModelProperty("放假日期性质：1节假日 2休息日；补班日期为空")
    @TableField(value = "holiday_day_type")
    private Integer holidayDayType;

    /**
     * 是否周末：0否，1是
     */
    @ApiModelProperty(value = "是否周末：0否，1是", hidden = true)
    @TableField(value = "is_week")
    private Boolean week;

    /**
     * 节日编号：同一节日的休息日与调休上班日共用同一编号（CoHolidayFestivalEnum）
     */
    @ApiModelProperty("节日编号：0未识别 1元旦 2春节 3清明节 4劳动节 5端午节 6中秋节 7国庆节 8中秋节、国庆节（中秋国庆连休） 9抗战胜利日")
    @TableField(value = "holiday_code")
    private Integer holidayCode;

}


