package com.huake.erp.co.entity.report;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 工作报告中心-模板适用范围明细
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@TableName("co_wr_template_scope")
@ApiModel(value = "CoWrTemplateScope对象", description = "工作报告中心-模板适用范围明细")
@Setter
@Getter
public class CoWrTemplateScope extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 范围ID
     */
    @TableId(value = "scope_id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("范围ID")
    private Long scopeId;

    /**
     * 模板ID
     */
    @ApiModelProperty("模板ID")
    private Long templateId;

    /**
     * 组织ID
     */
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 范围类型：1部门 2岗位 3角色 4人员
     */
    @ApiModelProperty("范围类型 1部门 2岗位 3角色 4人员")
    private Integer scopeType;

    /**
     * 范围对象ID
     */
    @ApiModelProperty("范围对象ID")
    private Long targetId;

    /**
     * 范围对象名称
     */
    @ApiModelProperty("范围对象名称")
    private String targetName;
}
