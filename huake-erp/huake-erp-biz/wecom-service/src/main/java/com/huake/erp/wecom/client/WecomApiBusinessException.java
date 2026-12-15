package com.huake.erp.wecom.client;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.WecomErrorCode;
import lombok.Getter;

import java.io.Serial;

/**
 * 企业微信业务错误及已脱敏的接口调用上下文。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
public class WecomApiBusinessException extends ServiceException {

    @Serial
    private static final long serialVersionUID = -540421605762826277L;

    private final String apiName;
    private final String apiPath;
    private final String safeUrl;
    private final String errorCode;
    private final String errorMessage;

    public WecomApiBusinessException(String apiName, String apiPath,
                                     String safeUrl, String errorCode,
                                     String errorMessage) {
        super(WecomErrorCode.API_CALL_FAILED);
        this.apiName = apiName;
        this.apiPath = apiPath;
        this.safeUrl = safeUrl;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }
}
