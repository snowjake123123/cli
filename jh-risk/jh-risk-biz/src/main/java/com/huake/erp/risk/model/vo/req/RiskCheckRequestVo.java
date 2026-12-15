package com.huake.erp.risk.model.vo.req;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 风控判定请求VO（网关在转发前调用 jh-risk 的 /risk/check 使用）
 *
 * @author workbuddy
 * @since 2026-08-06
 */
@Setter
@Getter
@ToString
@ApiModel(value = "RiskCheckRequestVo", description = "风控-判定请求-网关调用")
public class RiskCheckRequestVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 透传的 token（可选，网关也可只通过 X-Token / Authorization 请求头传递）
     */
    @ApiModelProperty("用户token（可选，优先取请求头）")
    private String token;

    /**
     * 将被转发的请求路径（已剥离 /api 前缀，与主服务内部路径一致，如 /crm/customer/detail/123）
     */
    @ApiModelProperty("请求路径（已剥离/api前缀，如 /crm/customer/detail/123）")
    private String requestUri;

    /**
     * HTTP 方法 GET/POST 等
     */
    @ApiModelProperty("HTTP方法")
    private String method;

    /**
     * 受控模块ID(仅 verifyCaptcha 接口需要)
     */
    @ApiModelProperty("受控模块ID(verifyCaptcha 接口使用)")
    private Long moduleId;

    /**
     * 验证答案(verifyCaptcha 接口使用，滑块非空即可，图片验证为图中字符)
     */
    @ApiModelProperty("验证答案(verifyCaptcha 接口使用)")
    private String answer;
}
