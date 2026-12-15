package com.huake.erp.hr.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 面谈关联项数量统计（页签徽标，同会议 relatedCount 口径）
 *
 * @author 杨海生
 * @since 2026-09-18
 */
@Getter
@Setter
@ToString
@ApiModel(value = "HrTalkRelationCountRespVo", description = "面谈关联项数量统计")
public class HrTalkRelationCountRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 动态评论
     */
    @ApiModelProperty("动态评论")
    private Long commentNum = 0L;

    /**
     * 工作任务
     */
    @ApiModelProperty("工作任务")
    private Long taskNum = 0L;

    /**
     * 工作计划
     */
    @ApiModelProperty("工作计划")
    private Long planNum = 0L;

    /**
     * 会议记录
     */
    @ApiModelProperty("会议记录")
    private Long conferenceNum = 0L;

    /**
     * 附件
     */
    @ApiModelProperty("附件")
    private Long fileNum = 0L;
}
