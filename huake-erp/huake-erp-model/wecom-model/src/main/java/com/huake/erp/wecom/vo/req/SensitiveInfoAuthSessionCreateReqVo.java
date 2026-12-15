package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 创建企微敏感信息授权会话请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class SensitiveInfoAuthSessionCreateReqVo {

    @ApiModelProperty(value = "ERP组织企微绑定ID", required = true)
    @NotNull(message = "{NotNull.SensitiveInfoAuthSessionCreateReqVo.orgBindId}")
    private Long orgBindId;
}
