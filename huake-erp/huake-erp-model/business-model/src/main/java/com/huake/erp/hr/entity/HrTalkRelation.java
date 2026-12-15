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
 * 面谈关联对象表（单向关联，对方模块不反向展示）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_talk_relation")
@ApiModel(value = "HrTalkRelation对象", description = "面谈关联对象表")
public class HrTalkRelation extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 面谈任务id
     */
    @TableField("talk_id")
    @ApiModelProperty("面谈任务id")
    private Long talkId;

    /**
     * 关联类型: 1 工作任务 2 工作计划 3 会议记录
     */
    @TableField("relation_type")
    @ApiModelProperty("关联类型: 1 工作任务 2 工作计划 3 会议记录")
    private Integer relationType;

    /**
     * 关联对象id
     */
    @TableField("relation_id")
    @ApiModelProperty("关联对象id")
    private Long relationId;

    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
