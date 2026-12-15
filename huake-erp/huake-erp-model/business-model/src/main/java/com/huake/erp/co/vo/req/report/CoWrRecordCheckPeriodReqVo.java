package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-周期重复校验参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordCheckPeriodReqVo", description = "工作报告中心-周期重复校验参数")
public class CoWrRecordCheckPeriodReqVo implements Serializable {

    @ApiModelProperty("报告类型 1日报 2周报 3月报 4季度复盘 5年度述职")
    private Integer reportType;

    @ApiModelProperty("汇报人ID")
    private Long reporterId;

    @ApiModelProperty("周期参数")
    private String periodParam;

    @ApiModelProperty("报告ID（编辑时排除自身）")
    private Long recordId;
}
