package com.huake.erp.co.vo.req.plan;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * @author zhangfan
 * @since 2024-04-01
 **/
@Data
@ApiModel(value = "CoPlanCommentVo", description = "计划管理保存入参")
public class CoPlanCommentVo {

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
     * 评论关联人员信息
     */
    @ApiModelProperty("评论关联人员信息")
    private List<Long> userIds;

}
