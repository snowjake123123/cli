package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈关联对象展示项（详情页展示编码与标题，点击跳转对方详情）
 *
 * @author 杨海生
 * @since 2026-09-05
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkRelationRespVo", description = "面谈关联对象展示项")
public class HrTalkRelationRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 关联类型: 1 工作任务 2 工作计划 3 会议记录
     */
    @ApiModelProperty("关联类型: 1 工作任务 2 工作计划 3 会议记录")
    private Integer relationType;

    /**
     * 关联类型名称
     */
    @ApiModelProperty("关联类型名称")
    private String relationTypeName;

    /**
     * 关联对象id
     */
    @ApiModelProperty("关联对象id")
    private Long relationId;

    /**
     * 关联对象编码
     */
    @ApiModelProperty("关联对象编码")
    private String relationCode;

    /**
     * 关联对象标题
     */
    @ApiModelProperty("关联对象标题")
    private String relationTitle;

    /**
     * 关联对象状态: 任务/计划为 state，会议为 status，与关联类型对应
     */
    @ApiModelProperty("关联对象状态: 任务/计划为 state，会议为 status，与关联类型对应")
    private Integer relationState;

    /**
     * 任务/计划优先级id（关联任务、关联计划展示用）
     */
    @ApiModelProperty("任务/计划优先级id（关联任务、关联计划展示用）")
    private Long priorityLevelId;

    /**
     * 会议类型名称（关联会议展示用）
     */
    @ApiModelProperty("会议类型名称（关联会议展示用）")
    private String conferenceTypeName;

    /**
     * 负责人姓名（关联任务、关联计划展示用，取参与人主责）
     */
    @ApiModelProperty("负责人姓名（关联任务、关联计划展示用）")
    private String mainName;
}
