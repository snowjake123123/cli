package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-项目方案左侧分类数量
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrProjectCountRespVo", description = "工作报告中心-项目方案左侧分类数量")
public class CoWrProjectCountRespVo implements Serializable {

    @ApiModelProperty("全部")
    private Long totalNum;

    @ApiModelProperty("草稿")
    private Long draftNum;

    @ApiModelProperty("审批中")
    private Long pendingNum;

    @ApiModelProperty("审批通过")
    private Long approvedNum;

    @ApiModelProperty("审批驳回")
    private Long rejectedNum;

    @ApiModelProperty("实施-未开始")
    private Long notStartNum;

    @ApiModelProperty("实施-进行中")
    private Long inProgressNum;

    @ApiModelProperty("实施-已完成")
    private Long completedNum;

    @ApiModelProperty("实施-已终止")
    private Long terminatedNum;
}
