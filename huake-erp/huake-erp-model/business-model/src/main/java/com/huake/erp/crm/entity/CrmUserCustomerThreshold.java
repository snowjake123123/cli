package com.huake.erp.crm.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.constants.NumberConstants;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * 用户库容(CrmUserCustomerThreshold)实体类
 *
 * @author kimi
 * @since 2023-10-27
 */
@Setter
@Getter
@ToString
@TableName(value = "crm_user_customer_threshold")
@ApiModel(value = "CrmUserCustomerThreshold", description = "用户库容-实体类")
public class CrmUserCustomerThreshold implements Serializable {
    private static final long serialVersionUID = -89437320854488850L;
    /**
     * 主键
     */
    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 用户id
     */
    @ApiModelProperty("用户id")
    @NotNull(message = "{NotNull.CrmUserCustomerThreshold.userId}")
    private Long userId;
    /**
     * 用户的真实姓名
     */
    @ApiModelProperty("用户的真实姓名")
    @TableField(exist = false)
    private String realName;

    /**
     * 用户英文名
     */
    @ApiModelProperty("用户英文名")
    @TableField(exist = false)
    private String userEnName;
    /**
     * 用户所属部门名称集合
     */
    @ApiModelProperty("用户所属部门名称集合")
    @TableField(exist = false)
    private String deptNames;

    @ApiModelProperty("用户所属角色ids")
    @TableField(exist = false)
    private String roleIds;
    /**
     * 客户建档阈值
     */
    @ApiModelProperty("客户分管阈值")
    @Max(value = NumberConstants.NINE_HUNDRED_AND_NINETY_NINE, message = "{Max.CrmUserCustomerThreshold.customerFilingThreshold}")
    @Min(value = NumberConstants.ZERO, message = "{Min.CrmUserCustomerThreshold.customerFilingThreshold}")
    private Integer customerFilingThreshold;
    /**
     * 未成交客户阈值
     */
    @ApiModelProperty("未成交客户阈值")
    @Max(value = NumberConstants.NINE_HUNDRED_AND_NINETY_NINE, message = "{Max.CrmUserCustomerThreshold.uncompletedCustomerThreshold}")
    @Min(value = NumberConstants.ZERO, message = "{Min.CrmUserCustomerThreshold.uncompletedCustomerThreshold}")
    private Integer uncompletedCustomerThreshold;
    /**
     * 成交客户阈值
     */
    @ApiModelProperty("成交客户阈值")
    @Max(value = NumberConstants.NINE_HUNDRED_AND_NINETY_NINE, message = "{Max.CrmUserCustomerThreshold.transactionCustomerThreshold}")
    @Min(value = NumberConstants.ZERO, message = "{Min.CrmUserCustomerThreshold.transactionCustomerThreshold}")
    private Integer transactionCustomerThreshold;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id", hidden = true)
    private Long tenantId;
}

