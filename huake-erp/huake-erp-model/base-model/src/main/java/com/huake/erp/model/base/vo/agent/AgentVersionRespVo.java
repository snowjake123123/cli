package com.huake.erp.model.base.vo.agent;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI Agent CLI 版本信息
 *
 * @author kian
 * @since 2026-10-20
 */
@Getter
@Setter
@ToString
@ApiModel(value = "AgentVersionRespVo", description = "AI Agent CLI 版本信息")
public class AgentVersionRespVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty("最低支持版本")
    private String minSupportedVersion;

    @ApiModelProperty("最新版本")
    private String latestVersion;

    @ApiModelProperty("下载地址")
    private String downloadUrl;
}
