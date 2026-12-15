package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 查询 ERP 组织当前企微绑定请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class OrgBindCurrentReqVo {

    @ApiModelProperty(value = "ERP组织ID", required = true)
    @NotNull(message = "{NotNull.OrgBindCurrentReqVo.orgId}")
    private Long orgId;
}
