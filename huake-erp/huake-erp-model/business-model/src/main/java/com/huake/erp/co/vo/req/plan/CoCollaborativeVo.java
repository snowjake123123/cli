package com.huake.erp.co.vo.req.plan;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * @author zhangfan
 * @since 2024-03-27
 **/
@Data
@ApiModel(description = "协同办公绑定关系入参")
public class CoCollaborativeVo {

    /**
     * 当前对象主id
     */
    @ApiModelProperty("当前对象主id")
    @NotNull(message = "{NotNull.CoCollaborativeVo.objectId}")
    private Long objectId;
    /**
     * 当前对象id类型(1:会议 2:计划 3:任务)
     */
    @ApiModelProperty("当前对象id类型(1:会议 2:计划 3:任务)")
    @NotNull(message = "{NotNull.CoCollaborativeVo.objectType}")
    private Integer objectType;
    /**
     * 关联id
     */
    @ApiModelProperty("关联id")
    @NotNull(message = "{NotNull.CoCollaborativeVo.relationId}")
    private Long relationId;
    /**
     * 关联id类型(1:会议 2:计划 3:任务 4:目标)
     */
    @ApiModelProperty("关联id类型(1:会议 2:计划 3:任务)")
    @NotNull(message = "{NotNull.CoCollaborativeVo.relationType}")
    private Integer relationType;


}
