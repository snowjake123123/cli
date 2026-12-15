package com.huake.erp.crm.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;

/**
 * 客户合并关系表实体类
 */
@Getter
@Setter
@TableName("crm_merge_relation")
@ApiModel(value = "CrmMergeRelation对象", description = "客户合并关系表")
public class CrmMergeRelation {

    @ApiModelProperty(value = "主键id")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty(value = "被删客户id")
    @TableField("customer_id")
    private Long customerId;

    @ApiModelProperty(value = "保留客户id")
    @TableField("retain_customer_Id")
    private Long retainCustomerId;

    @ApiModelProperty(value = "保留客户编码")
    @TableField("retain_customer_code")
    private String retainCustomerCode;

    @ApiModelProperty(value = "保留客户名称")
    @TableField("retain_customer_name")
    private String retainCustomerName;

    @ApiModelProperty(value = "原因")
    private String reason;

    @ApiModelProperty(value = "创建时间")
    @TableField("create_date")
    private Date createDate;

    @ApiModelProperty(value = "创建人id")
    @TableField("create_by")
    private Long createBy;

    @ApiModelProperty(value = "组织id")
    @TableField("org_id")
    private Long orgId;

    @ApiModelProperty(value = "租户id")
    @TableField("tenant_id")
    private Long tenantId;
}
