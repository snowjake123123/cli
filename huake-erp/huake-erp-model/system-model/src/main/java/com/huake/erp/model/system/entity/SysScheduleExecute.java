package com.huake.erp.model.system.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.model.base.model.BaseModel;
import com.huake.erp.model.base.vo.UserIdName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.util.Date;
import java.util.Set;

/**
 * 日程执行计划表(SysScheduleExecute)实体类
 *
 * @author sunxk
 * @since 2023-08-03
 */

@Getter
@Setter
@ToString(callSuper = true)
@NoArgsConstructor
@TableName(value = "sys_schedule_execute")
@ApiModel(value = "SysScheduleExecute", description = "日程执行计划表")
public class SysScheduleExecute extends BaseModel {


    @Serial
    private static final long serialVersionUID = 340663046954063319L;

    @ApiModelProperty("id")
    @TableId
    private Long executeId;

    @ApiModelProperty("日程id")
    private Long scheduleId;

    @ApiModelProperty("目标类型")
    private Integer targetType;

    @ApiModelProperty("目标类型")
    @TableField(exist = false)
    private String targetCode;

    @ApiModelProperty("目标显示内容")
    private String targetShowStr;

    @ApiModelProperty("日程类型 0会议通知 1客户跟进 2活动提醒")
    @TableField(exist = false)
    private Integer scheduleType;

    @ApiModelProperty("日程内容")
    @TableField(exist = false)
    private String scheduleContent;

    @ApiModelProperty("日程内容国际化")
    @TableField(exist = false)
    private I18nParam scheduleContentI18n;

    @ApiModelProperty("执行时间")
    private Date executeTime;

    @ApiModelProperty("提醒时间")
    private Date remindTime;

    @ApiModelProperty("是否已执行")
    private Boolean executeStatus;

    @ApiModelProperty("所属组织id")
    private Long orgId;

    @ApiModelProperty("参与人")
    @TableField(exist = false)
    private Set<UserIdName> remindUsers;


    /**
     * 构造器
     *
     * @param scheduleId 日程id
     */
    public SysScheduleExecute(Long scheduleId) {
        this.scheduleId = scheduleId;
    }
}

