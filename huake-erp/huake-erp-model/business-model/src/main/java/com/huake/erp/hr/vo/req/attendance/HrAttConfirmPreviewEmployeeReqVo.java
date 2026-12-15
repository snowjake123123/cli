package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * 预览阶段查询单人底稿明细。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmPreviewEmployeeReqVo {
    @NotBlank(message = "{NotBlank.HrAttConfirmPreviewEmployeeReqVo.previewId}")
    @ApiModelProperty(value = "预览会话ID", required = true)
    private String previewId;
    @NotNull(message = "{NotNull.HrAttConfirmPreviewEmployeeReqVo.employeeId}")
    @ApiModelProperty(value = "员工档案ID", required = true)
    private Long employeeId;
    @ApiModelProperty("当前修订令牌；不传时读取会话当前修订，传入时须与当前修订一致")
    private String revisionToken;
}
