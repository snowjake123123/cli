package com.huake.erp.model.system.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

/**
 * 合同批量状态操作请求。
 *
 * @author sunxk
 * @since 2026-10-28
 */
@Data
public class SysContractOperationReqVo {
    @NotEmpty(message = "{NotEmpty.SysContractOperationReqVo.idList}")
    @ApiModelProperty(value = "合同ID集合", required = true)
    private List<@NotNull Long> idList;
}
