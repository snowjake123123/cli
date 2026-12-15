package com.huake.erp.model.edm.entity.umail;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 邮件营销-客群 实体类
 *
 * @author lwk
 * @since 2025-03-16
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName("edm_umail_customer_group")
@ApiModel(value = "EdmUmailCustomerGroup", description = "邮件营销-客群")
public class EdmUmailCustomerGroup implements Serializable {

    @Serial
    private static final long serialVersionUID = -7952236908152673715L;

    @ApiModelProperty("客群ID")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    @ApiModelProperty("客群名称")
    private String name;

    @ApiModelProperty("类型：1静态 2动态")
    private Integer type;

    @ApiModelProperty("描述")
    private String description;

    @ApiModelProperty("动态客群筛选条件（JSON格式）")
    private String filter;

    @ApiModelProperty("邮箱数量")
    private Integer emailCount;

    @ApiModelProperty("排重去重数量")
    private Integer duplicateCount;

    @ApiModelProperty("活动数量")
    private Integer campaignCount;

    @ApiModelProperty(value = "创建人", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    @ApiModelProperty(value = "创建时间", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新人", hidden = true)
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    @ApiModelProperty(value = "更新时间", hidden = true)
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private Date updateTime;

    @ApiModelProperty(value = "组织id")
    private Long orgId;

    @ApiModelProperty(value = "租户id", hidden = true)
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;
}
