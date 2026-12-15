package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 日历节日表
 *
 * @author 杨海生
 * @since 2026-05-06
 */
@Getter
@Setter
@ToString
@TableName(value = "sys_calendar_holiday")
@ApiModel(value = "SysCalendarHoliday", description = "日历节日表")
public class SysCalendarHoliday implements Serializable {

    @Serial
    private static final long serialVersionUID = -2448050916471754730L;

    @TableId(value = "holiday_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("节日id")
    private Long holidayId;

    @TableField(value = "holiday_date")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @ApiModelProperty("节日日期")
    private Date holidayDate;

    @TableField(value = "holiday_year")
    @ApiModelProperty("节日年份")
    private Integer holidayYear;

    @TableField(value = "holiday_name_zh")
    @ApiModelProperty("中文节日名称")
    private String holidayNameZh;

    @TableField(value = "holiday_name_en")
    @ApiModelProperty("英文节日名称")
    private String holidayNameEn;

    @TableField(value = "local_name")
    @ApiModelProperty("当地语言节日名称")
    private String localName;

    @TableField(value = "country_alpha2")
    @ApiModelProperty("国家二字码")
    private String countryAlpha2;

    @TableField(value = "country_name_zh")
    @ApiModelProperty("国家中文名称")
    private String countryNameZh;

    @TableField(value = "country_name_en")
    @ApiModelProperty("国家英文名称")
    private String countryNameEn;

    @TableField(value = "region_code")
    @ApiModelProperty("地区编码")
    private String regionCode;

    @TableField(value = "region_name_zh")
    @ApiModelProperty("地区中文名称")
    private String regionNameZh;

    @TableField(value = "region_name_en")
    @ApiModelProperty("地区英文名称")
    private String regionNameEn;

    @TableField(value = "global_flag")
    @ApiModelProperty("是否全国性节日")
    private Boolean globalFlag;

    @TableField(value = "holiday_type")
    @ApiModelProperty("节日本体类型")
    private Integer holidayType;

    @TableField(value = "day_status")
    @ApiModelProperty("日期状态")
    private Integer dayStatus;

    @TableField(value = "source_type")
    @ApiModelProperty("来源类型")
    private Integer sourceType;

    @TableField(value = "source_key")
    @ApiModelProperty("来源唯一键")
    private String sourceKey;

    @TableField(value = "all_day")
    @ApiModelProperty("是否全天")
    private Boolean allDay;

    @TableField(value = "enable_flag")
    @ApiModelProperty("是否启用")
    private Boolean enableFlag;

    @TableField(value = "sort_no")
    @ApiModelProperty("展示排序")
    private Integer sortNo;

    @TableField(value = "sync_batch_no")
    @ApiModelProperty("同步批次号")
    private String syncBatchNo;

    @TableField(value = "last_sync_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("最后同步时间")
    private Date lastSyncTime;

    @TableField(value = "create_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("创建时间")
    private Date createTime;

    @TableField(value = "update_time")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty("更新时间")
    private Date updateTime;
}
