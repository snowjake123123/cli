package com.huake.erp.co.vo.req.task;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * @author zhangfan
 * @since 2024-04-01
 **/
@Data
@ApiModel(value = "CoTaskCommentVo", description = "任务评论入参")
public class CoTaskCommentVo {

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
