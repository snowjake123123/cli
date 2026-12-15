package com.huake.erp.hr.vo.req.attendance;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.util.Date;

/**
 * 加班申请试算参数。
 *
 * @author xiaokang
 * @since 2026-09-30
 */
@Getter
@Setter
@ApiModel("加班申请试算参数")
public class HrAttOvertimePreviewReqVo {

    @NotNull(message = "{NotNull.HrAttOvertimePreviewReqVo.startTime}")
    @ApiModelProperty("加班开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date startTime;

    @NotNull(message = "{NotNull.HrAttOvertimePreviewReqVo.endTime}")
    @ApiModelProperty("加班结束时间，晚于开始时间，30 分钟步长")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm", timezone = "GMT+8")
    private Date endTime;

    @ApiModelProperty("申请部门ID，加班规则匹配的部门维度起点；不传时按员工档案主部门")
    private Long deptId;

    @ApiModelProperty("加班补偿选择：1加班费 2转调休；仅规则结算方式为『员工申请时选择』时传入用于预估调休额度")
    private Integer settleType;
}
