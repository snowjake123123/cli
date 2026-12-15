package com.huake.erp.hr.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.huake.erp.model.base.model.BaseModel;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;

/**
 * 面谈规则适用范围子表
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_talk_rule_scope")
@ApiModel(value = "HrTalkRuleScope对象", description = "面谈规则适用范围子表")
public class HrTalkRuleScope extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 规则id
     */
    @TableField("rule_id")
    @ApiModelProperty("规则id")
    private Long ruleId;

    /**
     * 范围类型: 1 部门 2 岗位 3 员工
     */
    @TableField("scope_type")
    @ApiModelProperty("范围类型: 1 部门 2 岗位 3 员工")
    private Integer scopeType;

    /**
     * 部门/岗位id或员工档案id
     */
    @TableField("scope_id")
    @ApiModelProperty("部门/岗位id或员工档案id")
    private Long scopeId;

    /**
     * 名称冗余
     */
    @TableField("scope_name")
    @ApiModelProperty("名称冗余")
    private String scopeName;

    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
