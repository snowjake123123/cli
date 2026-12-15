package com.huake.erp.model.workflow.entity;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.util.Date;

/**
 * (PcsFlowParamSetting)实体类
 *
 * @author kimi
 * @since 2024-10-24
 */
@Setter
@Getter
@ToString(callSuper = true)
@TableName(value = "pcs_flow_param_setting")
@ApiModel(value = "PcsFlowParamSetting", description = "-实体类")
public class PcsFlowParamSetting {
    private static final long serialVersionUID = -83251411542312818L;
    /**
     * 主键
     */
    @ApiModelProperty("主键")
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    /**
     * 是否同意同一个审批人自动通过
     */
    @ApiModelProperty("是否同意同一个审批人自动通过")
    private Boolean isAgreeSameAutoPasses;
    /**
     * 流程管理员
     */
    @ApiModelProperty("流程管理员")
    private Long flowAdmin;

    @TableField(exist = false)
    private String flowAdminName;
    /**
     * 转交后审批通过是否结束流程
     */
    @ApiModelProperty("转交后审批通过是否结束流程")
    private Boolean isForwardAfterOver;
    /**
     * 组织id
     */
    @ApiModelProperty("组织id")
    private Long orgId;
    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    private Long tenantId;
    /**
     * 创建人
     */
    @ApiModelProperty("创建人")
    private Long createBy;
    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    private Date createTime;
    /**
     * 最后更新人
     */
    @ApiModelProperty("最后更新人")
    private Long updateBy;
    /**
     * 最后更新时间
     */
    @ApiModelProperty("最后更新时间")
    private Date updateTime;

}

