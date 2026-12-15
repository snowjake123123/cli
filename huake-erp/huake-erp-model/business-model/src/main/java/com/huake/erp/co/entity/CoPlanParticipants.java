package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 计划参与人关联表
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Data
@TableName("co_plan_participants")
@ApiModel(value = "CoPlanParticipants对象", description = "计划参与人关联表")
public class CoPlanParticipants implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 计划参与人关联id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("计划参与人关联id")
    @NotNull(groups = {UpdateGroup.class}, message = "{NotNull.CoPlanParticipants.id}")
    private Long id;

    /**
     * 计划id
     */
    @ApiModelProperty("计划id")
    private Long planId;

    /**
     * 参与人id
     */
    @ApiModelProperty("参与人id")
    private Long userId;

    /**
     * 参与人/或者负责人名称
     */
    @ApiModelProperty("参与人名称")
    @TableField(exist = false)
    private String userName;

    /**
     * 参与人类型 0：参与人 1：抄送人 2负责人
     */
    @ApiModelProperty("参与人类型 0：参与人 1：抄送人 2负责人")
    private Integer type;

    @ApiModelProperty("组织id")
    private Long orgId;

    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

}
