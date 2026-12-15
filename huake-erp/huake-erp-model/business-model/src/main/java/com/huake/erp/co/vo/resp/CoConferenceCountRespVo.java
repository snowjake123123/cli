package com.huake.erp.co.vo.resp;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 会议关联项数量返回数据
 *
 * @author lw
 * @date 2024/10/29
 */
@Data
@ApiModel(value = "CoConferenceCountRespVo", description = "会议关联项数量返回数据")
public class CoConferenceCountRespVo {
    /**
     * 动态评论
     */
    @ApiModelProperty("动态评论")
    private Long commentNum = 0L;

    /**
     * 任务
     */
    @ApiModelProperty("任务")
    private Long taskNum = 0L;
    /**
     * 计划
     */
    @ApiModelProperty("计划")
    private Long planNum = 0L;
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
}
