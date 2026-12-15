package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 按来源单据查询业务合同附件。
 *
 * @author sunxk
 * @since 2026-11-10
 */
@Data
public class SysContractFileListReqVo {
    @NotNull(message = "{NotNull.SysContractByBillReqVo.billId}")
    @ApiModelProperty(value = "来源单据ID", required = true)
    private Long billId;

    @ApiModelProperty("来源单据类型，用于区分不同类型的同ID单据")
    private Integer billType;
}
