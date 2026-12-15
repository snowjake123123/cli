package com.huake.erp.fms.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 差旅报销行程同行人员表(FmsExpenseApplyTravelCompanion)实体类
 *
 * @author sunxk
 * @since 2026-06-01
 */
@Getter
@Setter
@ToString
@TableName(value = "fms_expense_apply_travel_companion")
@ApiModel(value = "FmsExpenseApplyTravelCompanion", description = "差旅报销行程同行人员表")
public class FmsExpenseApplyTravelCompanion implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("同行人员ID")
    @TableId
    private Long companionId;

    @ApiModelProperty("行程ID")
    private Long travelId;

    @ApiModelProperty("系统人员ID（手动输入时为空）")
    private Long personId;

    @ApiModelProperty("人员名称")
    private String personName;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

    @ApiModelProperty("所属组织id")
    private Long orgId;
}
