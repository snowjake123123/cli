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
 * 面谈模板表
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_talk_template")
@ApiModel(value = "HrTalkTemplate对象", description = "面谈模板表")
public class HrTalkTemplate extends BaseModel {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键ID")
    private Long id;

    /**
     * 模板名称（限长50，不判重）
     */
    @TableField("template_name")
    @ApiModelProperty("模板名称(限长50,不判重)")
    private String templateName;

    /**
     * 面谈场景: 1-11 同 HrTalkSceneEnum
     */
    @TableField("scene")
    @ApiModelProperty("面谈场景: 1-11 同 HrTalkSceneEnum")
    private Integer scene;

    /**
     * 面谈提纲JSON数组[{"title":"提纲≤100","description":"说明≤300"}]，按添加顺序编号
     */
    @TableField("outlines")
    @ApiModelProperty("面谈提纲JSON数组,按添加顺序编号")
    private String outlines;

    /**
     * 启用状态: 1 启用 2 禁用
     */
    @TableField("enable_status")
    @ApiModelProperty("启用状态: 1 启用 2 禁用")
    private Integer enableStatus;

    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;

    /**
     * 创建人姓名冗余（真实列，遮蔽 BaseModel 的非持久化 createName）
     */
    @TableField("create_name")
    @ApiModelProperty("创建人姓名冗余")
    private String createName;
}
