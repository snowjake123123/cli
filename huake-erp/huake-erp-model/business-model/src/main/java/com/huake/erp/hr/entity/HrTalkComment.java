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
 * 面谈动态评论表（GGXM-2771 重构 R-04：评论不受任务状态影响，仅本人可删除，不写入操作记录）
 *
 * @author 杨海生
 * @since 2026-09-14
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("hr_talk_comment")
@ApiModel(value = "HrTalkComment对象", description = "面谈动态评论表")
public class HrTalkComment extends BaseModel {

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
     * 评论人账号id
     */
    @TableField("user_id")
    @ApiModelProperty("评论人账号id")
    private Long userId;

    /**
     * 评论人姓名冗余
     */
    @TableField("user_name")
    @ApiModelProperty("评论人姓名冗余")
    private String userName;

    /**
     * 内容类型: 1 动态 2 评论（同协同 commentType 口径，动态为系统记录不可回复/删除）
     */
    @TableField("comment_type")
    @ApiModelProperty("内容类型: 1 动态 2 评论")
    private Integer commentType;

    /**
     * 父级评论id（回复挂载，被回复删除时级联删除）
     */
    @TableField("parent_id")
    @ApiModelProperty("父级评论id")
    private Long parentId;

    /**
     * 评论内容
     */
    @TableField("content")
    @ApiModelProperty("评论内容")
    private String content;

    /**
     * 组织id
     */
    @TableField("org_id")
    @ApiModelProperty("组织ID")
    private Long orgId;
}
