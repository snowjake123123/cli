package com.huake.erp.hr.vo.resp.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

/**
 * 考勤申请操作响应。
 *
 * @author xiaokang
 * @since 2026-09-20
 */
@Getter
@Setter
@ApiModel("考勤申请操作响应")
public class HrAttApplyOperateRespVo {

    @ApiModelProperty("申请ID")
    private Long applyId;

    @ApiModelProperty("申请单号")
    private String billCode;

    @ApiModelProperty("业务状态")
    private Integer businessStatus;

    @ApiModelProperty("流程状态")
    private Integer flowStatus;

    @ApiModelProperty("流程实例instId")
    private Long instanceId;

    @ApiModelProperty("取消流程状态")
    private Integer cancelFlowStatus;

    @ApiModelProperty("取消流程实例instId")
    private Long cancelInstanceId;

    @ApiModelProperty("修改流程状态")
    private Integer modifyFlowStatus;

    @ApiModelProperty("修改流程实例instId")
    private Long modifyInstanceId;
}
