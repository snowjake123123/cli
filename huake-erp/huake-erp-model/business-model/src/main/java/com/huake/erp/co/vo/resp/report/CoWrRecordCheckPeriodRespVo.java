package com.huake.erp.co.vo.resp.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-周期重复校验返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordCheckPeriodRespVo", description = "工作报告中心-周期重复校验返回数据")
public class CoWrRecordCheckPeriodRespVo implements Serializable {

    @ApiModelProperty("该周期是否已存在报告")
    private Boolean duplicated;

    @ApiModelProperty("已存在报告ID")
    private Long recordId;

    @ApiModelProperty("已存在报告编号")
    private String code;

    @ApiModelProperty("已存在报告名称")
    private String title;
}
