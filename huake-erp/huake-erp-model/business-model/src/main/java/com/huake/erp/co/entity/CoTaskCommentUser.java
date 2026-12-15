package com.huake.erp.co.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.huake.erp.model.base.validation.UpdateGroup;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.util.Date;

/**
 * 评论动态关联人员表
 *
 * @author zhangfan
 * @since 2024-03-27
 */
@Data
@TableName("co_task_comment_user")
@ApiModel(value = "CoTaskCommentUser对象", description = "评论动态关联人员表")
public class CoTaskCommentUser {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * id
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("id")
    @NotNull(message = "{NotNull.CoTaskCommentUser.id}", groups = {UpdateGroup.class})
    private Long id;

    /**
     * 评论id
     */
    @ApiModelProperty("评论id")
    private Long commentId;

    /**
     * 评论关联人员id
     */
    @ApiModelProperty("评论关联人员id")
    private Long userId;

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

}
