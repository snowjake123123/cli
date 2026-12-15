package com.huake.erp.wecom.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 新建或重置企微回调配置时临时持有的明文参数。
 *
 * <p>该对象只允许在内存中短暂使用，严禁输出至日志或接口响应。</p>
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
@AllArgsConstructor
public class CallbackMaterial {

    /**
     * 企微回调请求签名校验Token。
     */
    private final String token;

    /**
     * 企微回调报文加解密EncodingAESKey。
     */
    private final String encodingAesKey;
}
