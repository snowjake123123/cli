package com.huake.erp.co.vo.resp.plan;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 计划关联项数量返回数据
 *
 * @author lw
 * @date 2025/06/23
 */
@Data
@ApiModel(value = "CoPlanRelatedCountRespVo", description = "计划关联项数量返回数据")
public class CoPlanRelatedCountRespVo {
    /**
     * 动态评论
     */
    @ApiModelProperty("动态评论")
    private Long commentNum = 0L;

    /**
     * 子计划
     */
    @ApiModelProperty("子计划")
    private Long subPlanNum = 0L;
    /**
     * 任务
     */
    @ApiModelProperty("任务")
    private Long taskNum = 0L;
    /**
     * 会议
     */
    @ApiModelProperty("会议")
    private Long conferenceNum = 0L;

    /**
     * 附件
     */
    @ApiModelProperty("附件")
    private Long fileNum = 0L;

    /**
     * 关键结果
     */
    @ApiModelProperty("关键结果")
    private Long keyResultNum = 0L;
}
