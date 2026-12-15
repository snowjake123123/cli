package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 行政考勤加班固定休息时段（候选加班时长额外扣除休息的唯一入口）。
 *
 * @author lwk
 * @since 2026-09-08
 */
@Getter
@Setter
@TableName("hr_att_overtime_rest")
@ApiModel("行政考勤加班固定休息时段（候选加班时长额外扣除休息的唯一入口）")
public class HrAttOvertimeRest implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    @ApiModelProperty("日期类型规则ID（随加班规则版本行复制）")
    private Long dateRuleId;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息开始时间（HH:mm）")
    private Date startTime;

    @JsonFormat(pattern = "HH:mm", timezone = "GMT+8")
    @ApiModelProperty("休息结束时间（HH:mm），须晚于开始")
    private Date endTime;

    @ApiModelProperty("结束跨日：0否 1是")
    private Integer endNextDayFlag;


    @ApiModelProperty("创建人ID")
    private Long createBy;

    @ApiModelProperty("创建时间")
    private Date createTime;

    @ApiModelProperty("组织ID")
    private Long orgId;

    @ApiModelProperty("租户ID")
    private Long tenantId;
}
