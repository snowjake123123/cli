package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.validation.UpdateGroup;
import com.huake.erp.model.base.vo.UserIdName;
import com.huake.erp.model.system.enums.ScheduleCirculateCycleEnum;
import com.huake.erp.model.system.vo.resp.SysScheduleExecuteDateVo;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.Date;
import java.util.List;
import java.util.Set;

/**
 * 日程信息信息表(SysScheduleInfo)实体类
 *
 * @author sunxk
 * @since 2023-03-17
 */

@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_schedule_info")
@ApiModel(value = "SysScheduleInfo", description = "日程信息信息表")
public class SysScheduleInfo extends BaseModel {

    @Serial
    private static final long serialVersionUID = -6349637606608311239L;

    @ApiModelProperty("日程id")
    @TableId
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.SysScheduleInfo.scheduleId}")
    private Long scheduleId;

    @ApiModelProperty("日程类型 0会议通知 1客户跟进 2活动提醒 3线索")
    @NotNull(message = "{NotNull.SysScheduleInfo.scheduleType}")
    private Integer scheduleType;

    @ApiModelProperty("主题色")
    private String themeColour;

//    @ApiModelProperty("客户id")
//    private Long customerId;
//
//    @ApiModelProperty("客户编码")
//    private String customerCode;
//
//    @ApiModelProperty("客户名称")
//    private String customerName;
//
//    @ApiModelProperty("展示邮箱")
//    private String emailStr;

    @ApiModelProperty("跳转目标类型")
    private Integer targetType;

    @ApiModelProperty("跳转目标id")
    private Long targetId;

    @ApiModelProperty("跳转目标编码")
    private String targetCode;

    @ApiModelProperty("跳转目标附带内容")
    private String targetShowStr;

    @ApiModelProperty("日程内容")
    @NotBlank(message = "{NotBlank.SysScheduleInfo.scheduleContent}")
    private String scheduleContent;

    @ApiModelProperty("日程内容")
    @TableField(value = "schedule_content_i18n", typeHandler = JacksonTypeHandler.class)
    private I18nParam scheduleContentI18n;

    @ApiModelProperty("日程时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(exist = false)
    private Date calendarTime;

    /**
     * @see ScheduleCirculateCycleEnum
     */
    @ApiModelProperty("循环周期(0-不重复、1-每日、2-每周、3-每月、4-每年")
    private Integer circulateCycle = 0;

    @ApiModelProperty("是否提醒")
    private Boolean isRemind = false;

    @ApiModelProperty("提前提醒分钟数")
    private Integer earlyRemindMinute;

    @ApiModelProperty("提醒时间")
    @TableField(exist = false)
    private Date remindTime;

    @ApiModelProperty("业务类型")
    private Integer businessType;

    @ApiModelProperty("业务id")
    private Long businessId;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("登陆人日程状态 0未完成 1已完成")
    @TableField(exist = false)
    private Integer userScheduleStatus;

    @ApiModelProperty("参与人")
    @NotEmpty(message = "{NotEmpty.SysScheduleInfo.remindUsers}")
    @TableField(exist = false)
    private Set<UserIdName> remindUsers;

    @ApiModelProperty("执行日期")
    @TableField(exist = false)
    private List<SysScheduleExecuteDateVo> executeTimes;

    @ApiModelProperty("关联id")
    @TableField(exist = false)
    private Long associatedId;

    @ApiModelProperty("添加日程来源 参考ScheduleSourceEnum 0-客户，1-承运商，2-供货商，3-供货商，4-单位同事")
    @TableField(exist = false)
    private Integer scheduleSource;
}

