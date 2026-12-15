package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotBlank;

/**
 * 确认预览会话请求。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmPreviewIdReqVo {
    @NotBlank(message = "{NotBlank.HrAttConfirmPreviewIdReqVo.previewId}")
    @ApiModelProperty(value = "预览会话ID", required = true)
    private String previewId;
}
