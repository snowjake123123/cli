package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 合同回收站清空请求。
 *
 * @author sunxk
 * @since 2026-11-09
 */
@Data
public class SysContractRecycleClearReqVo {
    @NotNull(message = "{NotNull.SysContractReqVo.contractType}")
    @ApiModelProperty(value = "合同类型：1行政合同、2业务合同、3商务合同", required = true)
    private Integer contractType;
}
