package com.huake.erp.wecom.vo.resp;

import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 企业微信CallbackConfigRespVo。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Data
public class CallbackConfigRespVo {
    /**
     * 企微数据回调URL。
     */
    @ApiModelProperty("企微数据回调URL")
    private String callbackUrl;
    /**
     * 企微回调校验Token，仅在本接口返回。
     */
    @ApiModelProperty("企微回调Token")
    private String callbackToken;
    /**
     * 企微回调加解密EncodingAESKey，仅在本接口返回。
     */
    @ApiModelProperty("企微回调EncodingAESKey")
    private String encodingAesKey;
    /**
     * 回调状态：0未配置、1待验证、2已验证、3验证失败。
     */
    @ApiModelProperty("回调状态：0未配置、1待验证、2已验证、3验证失败")
    private Integer callbackStatus;
}
