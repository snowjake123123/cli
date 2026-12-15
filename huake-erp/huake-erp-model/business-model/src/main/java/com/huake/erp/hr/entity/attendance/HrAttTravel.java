package com.huake.erp.hr.entity.attendance;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 出差主表，业务人员为申请发起人。
 *
 * @author xiaokang
 * @since 2026-08-11
 */
@Getter
@Setter
@TableName(value = "hr_att_travel", excludeProperty = "deleteFlag")
@ApiModel("出差记录")
public class HrAttTravel extends HrAttApplyBaseModel {

    @ApiModelProperty("申请公共表ID")
    private Long applyId;

    @ApiModelProperty("出差时长（半日数）")
    @TableField(insertStrategy = FieldStrategy.ALWAYS)
    private Integer durationHalfDays;

    @ApiModelProperty("出差时长展示快照，单位为天，例如2天、2.5天")
    private String durationText;
}
