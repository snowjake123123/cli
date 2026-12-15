package com.huake.erp.wecom.vo.resp;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.Date;

/**
 * 企业微信SensitiveInfoAuthSessionRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class SensitiveInfoAuthSessionRespVo {
    /**
     * 敏感信息授权会话ID，仅用于回调路径和状态追踪。
     */
    @ApiModelProperty("敏感信息授权会话ID")
    private String authSessionId;
    /**
     * 久火公开敏感信息授权入口地址。
     *
     * <p>前端将此URL渲染为二维码，成员使用企业微信扫码打开后，
     * 由久火入口跳转到企业微信原生敏感信息授权页；后端不直接生成二维码图片。</p>
     */
    @ApiModelProperty("久火敏感信息授权二维码内容URL")
    private String qrCodeUrl;
    /**
     * 会话过期时间。
     */
    @ApiModelProperty("会话过期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date expireTime;
}
