package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.i18n.I18nParam;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 任务评论表
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Data
@TableName(value = "co_task_comment", autoResultMap = true)
@ApiModel(value = "CoTaskComment对象", description = "任务评论表")
public class CoTaskComment implements Serializable {

    @Serial
    private static final long serialVersionUID = -1250115558262795599L;

    /**
     * 评论信息id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("评论信息id")
    @NotNull(message = "{NotNull.CoTaskComment.id}", groups = {UpdateGroup.class})
    private Long id;

    /**
     * 任务id
     */
    @ApiModelProperty("任务id")
    private Long taskId;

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
     * 动态内容国际化参数
     */
    @TableField(value = "content_i18n", typeHandler = JacksonTypeHandler.class)
    private I18nParam contentI18n;

    /**
     * 父级评论id
     */
    @ApiModelProperty("父级评论id")
    private Long parentId;

    /**
     * 该次任务关联人员
     */
    @TableField(exist = false)
    @ApiModelProperty("该次任务关联人员")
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
     * 租户id
     */
    @ApiModelProperty("租户id")
    @TableField(fill = FieldFill.INSERT)
    private Long tenantId;


    /**
     * 创建人名称
     */
    @TableField(exist = false)
    @ApiModelProperty("创建人名称")
    private String createName;
}
