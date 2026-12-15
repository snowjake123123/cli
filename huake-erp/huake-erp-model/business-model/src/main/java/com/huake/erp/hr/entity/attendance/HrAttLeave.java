package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.util.Date;

/**
 * 请假主表。
 *
 * @author xiaokang
 * @since 2026-08-11
 */
@Getter
@Setter
@TableName(value = "hr_att_leave", excludeProperty = "deleteFlag")
@ApiModel("请假记录")
public class HrAttLeave extends HrAttApplyBaseModel {

    @Serial
    private static final long serialVersionUID = -2916217557305926640L;

    @ApiModelProperty("申请公共表ID")
    private Long applyId;

    @ApiModelProperty("假期类型ID")
    private Long leaveTypeId;

    @ApiModelProperty("提交时使用的假期规则版本号")
    private Integer ruleVersionNo;

    @ApiModelProperty("假期名称快照")
    private String leaveTypeName;

    @ApiModelProperty("假期模板类型：1普通假 2年假 3产假 4产检假 5调休假")
    @TableField(exist = false)
    private Integer templateType;

    @ApiModelProperty("一天换算分钟数快照")
    private Integer unitMinutes;

    @ApiModelProperty("产假可享天数快照；仅产假使用")
    private Integer maternityEntitledDays;

    @ApiModelProperty("提交时是否占用余额快照：1是 0否")
    private Integer limitedFlag;

    @ApiModelProperty("请假时长单位：1天 2半天 3小时")
    private Integer durationUnit;

    @ApiModelProperty("请假时长展示快照；半天制按天显示，例如2天、0.5天或4小时")
    private String durationText;

    @ApiModelProperty("半天制开始时段：1上午 2下午；天制/小时制为空")
    private Integer startTimeType;

    @ApiModelProperty("半天制结束时段：1上午 2下午；天制/小时制为空")
    private Integer endTimeType;

    @ApiModelProperty("生育情况")
    private Integer fertilityStatus;

    @ApiModelProperty("预产期，仅产假正常生产场景必填，产检假不要求")
    private Date expectedDeliveryDate;

    @ApiModelProperty("实际生产日期")
    private Date actualDeliveryDate;

    @ApiModelProperty("是否难产 1是 0否")
    private Integer dystociaFlag;

    @ApiModelProperty("胎儿数量")
    private Integer babyCount;

    @ApiModelProperty("是否满4个月流产 1是 0否")
    @TableField(value = "miscarriage_4month_flag")
    private Integer miscarriage4monthFlag;

    @ApiModelProperty("怀孕月份（正整数），产检假由前端填写并保存")
    private Integer pregnancyMonth;

}
