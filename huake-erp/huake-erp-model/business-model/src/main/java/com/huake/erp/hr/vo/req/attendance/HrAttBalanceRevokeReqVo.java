package com.huake.erp.hr.vo.req.attendance;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;

/**
 * 撤回假期余额批次请求（仅手动发放且未使用、未冻结时可撤回，PRD 3.4.13.3）。
 *
 * @author lwk
 * @since 2026-09-09
 */
@Getter
@Setter
@ApiModel("撤回假期余额批次请求")
public class HrAttBalanceRevokeReqVo {

    /**
     * 余额批次ID
     */
    @NotNull(message = "{NotNull.HrAttBalanceRevokeReqVo.balanceId}")
    @ApiModelProperty("余额批次ID")
    private Long balanceId;

    /**
     * 撤回说明
     */
    @ApiModelProperty("撤回说明")
    private String remark;
}
