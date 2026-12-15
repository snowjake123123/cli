package com.huake.erp.co.vo.resp.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 工作报告中心-周期区间返回数据
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrPeriodRangeVo", description = "工作报告中心-周期区间返回数据")
public class CoWrPeriodRangeVo implements Serializable {

    @ApiModelProperty("周期开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date periodStart;

    @ApiModelProperty("周期结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date periodEnd;

    @ApiModelProperty("规范化周期标识")
    private String periodKey;
}
