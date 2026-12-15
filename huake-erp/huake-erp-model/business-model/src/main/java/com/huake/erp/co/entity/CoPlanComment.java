package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serial;
import java.util.Date;
import java.util.List;

/**
 * 计划评论表
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Data
@TableName("co_plan_comment")
@ApiModel(value = "CoPlanComment对象", description = "计划评论表")
public class CoPlanComment {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 评论信息id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("评论信息id")
    private Long id;

    /**
     * 计划id
     */
    @ApiModelProperty("计划id")
    private Long planId;

    /**
     * 内容类型 1：动态 2：评论
     */
    @ApiModelProperty("内容类型 1：动态 2：评论")
    private Integer commentType;

    /**
     * 评论内容
     */
    @ApiModelProperty("评论内容")
    private String content;

    /**
     * 父级评论id
     */
    @ApiModelProperty("父级评论id")
    private Long parentId;

    /**
     * 该次计划关联人员
     */
    @TableField(exist = false)
    @ApiModelProperty("该次计划关联人员")
    private List<Long> userIds;

    /**
     * 创建时间
     */
    @ApiModelProperty("创建时间")
    @TableField(fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /**
     * 创建人
     */
    @ApiModelProperty("创建人")
    @TableField(fill = FieldFill.INSERT)
    private Long createBy;

    /**
     * 创建人名称
     */
    @TableField(exist = false)
    @ApiModelProperty("创建人名称")
    private String createName;

    /**
     * 租户id
     */
    @ApiModelProperty("租户id")
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;

}
