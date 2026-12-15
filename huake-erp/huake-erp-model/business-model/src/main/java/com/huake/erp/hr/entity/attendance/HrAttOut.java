package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 外出主表。
 *
 * @author xiaokang
 * @since 2026-08-11
 */
@Getter
@Setter
@TableName(value = "hr_att_out", excludeProperty = "deleteFlag")
@ApiModel("外出记录")
public class HrAttOut extends HrAttApplyBaseModel {

    @ApiModelProperty("申请公共表ID")
    private Long applyId;

    @ApiModelProperty("外出类型")
    private Integer outType;

    @ApiModelProperty("外出类型名称快照")
    private String outTypeName;

    @ApiModelProperty("外出时长换算单位，固定60分钟为1小时")
    @TableField(insertStrategy = FieldStrategy.ALWAYS)
    private Integer unitMinutes = 60;

    @ApiModelProperty("外出时长展示快照，例如0.5小时、2小时")
    private String durationText;
}
