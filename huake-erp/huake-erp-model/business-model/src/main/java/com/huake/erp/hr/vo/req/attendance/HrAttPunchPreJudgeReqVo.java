package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * APP 打卡结果预判请求，仅判断首次或更新打卡的预期结果。
 *
 * @author lwk
 * @since 2026-10-18
 */
@Getter
@Setter
@ApiModel("APP打卡结果预判请求")
public class HrAttPunchPreJudgeReqVo {

    /**
     * 当前用户所选的有效应打卡节点，不接受其他人员的节点。
     */
    @NotNull(message = "{NotNull.HrAttPunchPreJudgeReqVo.nodeId}")
    @ApiModelProperty(value = "当前打卡节点ID", required = true)
    private Long nodeId;

    /**
     * 当前节点或人员日采用的考勤组版本主键，不是稳定组主档ID。
     */
    @NotNull(message = "{NotNull.HrAttPunchPreJudgeReqVo.groupVersionId}")
    @ApiModelProperty(value = "考勤组版本ID", required = true)
    private Long groupVersionId;


    /**
     * 本次手动操作：1首次打卡，2更新下班卡；预判时间取服务端当前时间。
     */
    @NotNull(message = "{NotNull.HrAttPunchPreJudgeReqVo.operateType}")
    @ApiModelProperty(value = "操作类型：1首次 2更新", required = true)
    private Integer operateType;
}
