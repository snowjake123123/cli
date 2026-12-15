package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 自动撤回失败重试请求。
 *
 * @author sunxk
 * @since 2026-10-14
 */
@Getter
@Setter
public class HrAttConfirmChangeReqVo {
    @NotNull(message = "{NotNull.HrAttConfirmChangeReqVo.changeId}")
    @ApiModelProperty("变化记录ID")
    private Long changeId;
}
