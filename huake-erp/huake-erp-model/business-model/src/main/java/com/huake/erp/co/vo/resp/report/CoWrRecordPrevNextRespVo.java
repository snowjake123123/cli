package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-报告上一条/下一条返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordPrevNextRespVo", description = "工作报告中心-报告上一条/下一条返回数据")
public class CoWrRecordPrevNextRespVo implements Serializable {

    @ApiModelProperty("目标报告ID")
    private Long recordId;

    @ApiModelProperty("目标报告在结果集中的序号（从1开始）")
    private Integer index;

    @ApiModelProperty("结果集总数")
    private Integer total;
}
