package com.huake.erp.co.vo.req.report;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 工作报告中心-项目方案实施状态更新参数
 *
 * @author 苗朝府
 * @since 2026-11-03
 */
@Setter
@Getter
@ToString
@ApiModel(value = "CoWrProjectImplStatusReqVo", description = "工作报告中心-项目方案实施状态更新参数")
public class CoWrProjectImplStatusReqVo implements Serializable {

    @ApiModelProperty("项目方案ID")
    private Long projectId;

    @ApiModelProperty("实施状态 1未开始 2进行中 3已完成 4已终止")
    private Integer implStatus;

    @ApiModelProperty("实际开始日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualStartDate;

    @ApiModelProperty("实际结束日期")
    @JsonFormat(pattern = "yyyy-MM-dd", timezone = "GMT+8")
    private Date actualEndDate;

    @ApiModelProperty("操作原因（≤500，非必填）")
    private String reason;
}
