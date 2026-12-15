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
 * 差旅报销行程业务对象表(FmsExpenseApplyTravelBusiness)实体类
 *
 * @author sunxk
 * @since 2026-06-18
 */
@Getter
@Setter
@ToString
@TableName(value = "fms_expense_apply_travel_business")
@ApiModel(value = "FmsExpenseApplyTravelBusiness", description = "差旅报销行程业务对象表")
public class FmsExpenseApplyTravelBusiness implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("行程业务对象ID")
    @TableId
    private Long travelBusinessId;

    @ApiModelProperty("行程ID")
    private Long travelId;

    @ApiModelProperty("业务类型")
    private Integer billType;

    @ApiModelProperty("业务ID")
    private Long billId;

    @ApiModelProperty("业务名称（客户名称、供货商名称等）")
    private String billName;

    @ApiModelProperty("业务对象序号")
    private Integer businessSort;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

    @ApiModelProperty("所属组织id")
    private Long orgId;
}
