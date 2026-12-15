package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 查询企微组织功能配置请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class OrgConfigQueryReqVo {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.OrgConfigQueryReqVo.orgBindId}")
    private Long orgBindId;
}
