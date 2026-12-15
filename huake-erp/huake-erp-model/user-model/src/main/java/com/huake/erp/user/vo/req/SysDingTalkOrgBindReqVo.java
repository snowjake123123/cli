package com.huake.erp.user.vo.req;

import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 钉钉组织绑定请求VO
 *
 * @author lwk
 * @since 2026-07-22
 */
@Setter
@Getter
public class SysDingTalkOrgBindReqVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "钉钉应用Client ID", required = true)
    private String clientId;

    @ApiModelProperty(value = "钉钉应用Client Secret", required = true)
    private String clientSecret;

    @ApiModelProperty(value = "钉钉企业CorpId", required = true)
    private String corpId;
}
