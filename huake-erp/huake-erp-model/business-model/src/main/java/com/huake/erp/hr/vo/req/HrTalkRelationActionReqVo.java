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
 * 面谈关联项绑定/解绑入参（即时生效，同会议 rative 口径）
 *
 * @author 杨海生
 * @since 2026-09-18
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkRelationActionReqVo", description = "面谈关联项绑定/解绑入参")
public class HrTalkRelationActionReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 面谈任务id
     */
    @NotNull(message = "{NotNull.HrTalkRelationActionReqVo.talkId}")
    @ApiModelProperty("面谈任务id")
    private Long talkId;

    /**
     * 关联类型: 1 工作任务 2 工作计划 3 会议记录
     */
    @NotNull(message = "{NotNull.HrTalkRelationActionReqVo.relationType}")
    @ApiModelProperty("关联类型: 1 工作任务 2 工作计划 3 会议记录")
    private Integer relationType;

    /**
     * 关联对象id（任务/计划/会议主键）
     */
    @NotNull(message = "{NotNull.HrTalkRelationActionReqVo.relationId}")
    @ApiModelProperty("关联对象id")
    private Long relationId;
}
