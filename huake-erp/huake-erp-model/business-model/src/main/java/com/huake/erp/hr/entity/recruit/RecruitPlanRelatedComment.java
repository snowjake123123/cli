package com.huake.erp.hr.entity.recruit;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 招聘计划相关评论信息
 *
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-26
 */
@Getter
@Setter
@ToString(callSuper = true)
@TableName("recruit_plan_related_comment")
@ApiModel("招聘计划相关评论信息表")
public class RecruitPlanRelatedComment implements Serializable {

    @Serial
    private static final long serialVersionUID = 6858815875822686957L;

    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @ApiModelProperty("主键id")
    private Long id;

    @TableField("recruit_plan_id")
    @ApiModelProperty("招聘计划id")
    private Long recruitPlanId;

    @TableField("content")
    @ApiModelProperty("评论内容")
    private String content;

    @TableField("org_id")
    @ApiModelProperty("组织id")
    private Long orgId;

    @TableField("avatar_id")
    @ApiModelProperty("头像id")
    private String avatarId;

    @TableField("avatar_path")
    @ApiModelProperty("头像路径")
    private String avatarPath;

    @TableField("create_by")
    @ApiModelProperty("创建人")
    private Long createBy;

    @TableField("create_name")
    @ApiModelProperty("创建人姓名")
    private String createName;

    @TableField("create_time")
    @ApiModelProperty("创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

}
