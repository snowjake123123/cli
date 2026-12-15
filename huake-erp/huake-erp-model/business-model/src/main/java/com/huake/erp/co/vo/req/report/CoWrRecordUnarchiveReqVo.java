package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-报告解除归档参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordUnarchiveReqVo", description = "工作报告中心-报告解除归档参数")
public class CoWrRecordUnarchiveReqVo implements Serializable {

    @ApiModelProperty("报告ID")
    private Long recordId;

    @ApiModelProperty("解除归档原因")
    private String reason;
}
