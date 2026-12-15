package com.huake.erp.hr.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import javax.validation.constraints.NotNull;
import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈关联项查询入参（未关联候选分页 / 已关联列表共用）
 *
 * @author 杨海生
 * @since 2026-09-18
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkRelationPageReqVo", description = "面谈关联项查询入参")
public class HrTalkRelationPageReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 面谈任务id
     */
    @NotNull(message = "{NotNull.HrTalkRelationPageReqVo.talkId}")
    @ApiModelProperty("面谈任务id")
    private Long talkId;

    /**
     * 关联类型: 1 工作任务 2 工作计划 3 会议记录
     */
    @NotNull(message = "{NotNull.HrTalkRelationPageReqVo.relationType}")
    @ApiModelProperty("关联类型: 1 工作任务 2 工作计划 3 会议记录")
    private Integer relationType;

    /**
     * 关键字（编号/标题模糊匹配，仅未关联候选使用）
     */
    @ApiModelProperty("关键字（编号/标题模糊匹配，仅未关联候选使用）")
    private String keyword;

    /**
     * 页码（未关联候选用）
     */
    @ApiModelProperty("页码")
    private Integer pageNum;

    /**
     * 每页条数（未关联候选用）
     */
    @ApiModelProperty("每页条数")
    private Integer pageSize;
}
