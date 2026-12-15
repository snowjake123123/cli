package com.huake.erp.co.vo.req.report;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 工作报告中心-报告退回参数
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrRecordReturnReqVo", description = "工作报告中心-报告退回参数")
public class CoWrRecordReturnReqVo implements Serializable {

    @ApiModelProperty("报告ID")
    private Long recordId;

    @ApiModelProperty("退回原因（≤100）")
    private String reason;
}
