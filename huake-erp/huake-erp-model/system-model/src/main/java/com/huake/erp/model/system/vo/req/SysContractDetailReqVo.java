package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 合同详情请求。
 *
 * @author sunxk
 * @since 2026-10-28
 */
@Data
public class SysContractDetailReqVo {
    @NotNull(message = "{NotNull.SysContractDetailReqVo.contractId}")
    @ApiModelProperty(value = "合同ID", required = true)
    private Long contractId;
}
