package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-我的报告状态数量
 *
 * @author 苗朝府
 * @since 2026-10-21
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordCountRespVo", description = "工作报告中心-我的报告状态数量")
public class CoWrRecordCountRespVo implements Serializable {

    @ApiModelProperty("全部")
    private Long allNum = 0L;

    @ApiModelProperty("草稿（未提交）")
    private Long draftNum = 0L;

    @ApiModelProperty("已提交")
    private Long submittedNum = 0L;

    @ApiModelProperty("已审阅")
    private Long reviewedNum = 0L;

    @ApiModelProperty("已归档")
    private Long archivedNum = 0L;

    @ApiModelProperty("待办全部（团队报告）")
    private Long todoNum = 0L;

    @ApiModelProperty("待我审阅（团队报告）")
    private Long toReviewNum = 0L;

    @ApiModelProperty("待我阅读（团队报告）")
    private Long toReadNum = 0L;
}
