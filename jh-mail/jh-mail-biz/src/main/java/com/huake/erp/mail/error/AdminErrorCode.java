package com.huake.erp.mail.error;

import com.huake.erp.model.base.msg.BaseErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * @author heyangyang
 * @since 2025-12-22
 */

public interface AdminErrorCode extends BaseErrorCode {
    ErrorCodeModel E16705 = new ErrorCodeModel(16705, "找不到帐户｛0｝的身份验证信息,帐户可能不存在或未启用同步");
    ErrorCodeModel E16706 = new ErrorCodeModel(16706, "{0}");
}
