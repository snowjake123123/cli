package com.huake.erp.wecom.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;

/**
 * 查询企微自建应用详情请求。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class CorpAppDetailReqVo {

    @ApiModelProperty(value = "企微应用配置ID", required = true)
    @NotNull(message = "{NotNull.CorpAppDetailReqVo.corpAppId}")
    private Long corpAppId;
}
