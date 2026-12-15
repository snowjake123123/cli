package com.huake.erp.hr.vo.req.recruit;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * @author yuan.y
 * @version 1.0
 * @since 2024-09-29
 */
@Getter
@Setter
@ToString
@ApiModel("招聘计划-相关评论")
public class RecruitPlanRelatedCommentReqVo implements Serializable {
    @Serial
    private static final long serialVersionUID = -7686707930532600361L;

    @NotNull(message = "{NotNull.RecruitPlanRelatedCommentReqVo.recruitPlanId}")
    @ApiModelProperty("招聘计划id")
    private Long recruitPlanId;

    @NotBlank(message = "{NotBlank.RecruitPlanRelatedCommentReqVo.content}")
    @ApiModelProperty("评论内容")
    private String content;

    @ApiModelProperty("头像id")
    private String avatarId;

    @ApiModelProperty("头像路径")
    private String avatarPath;

}
