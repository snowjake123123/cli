package com.huake.erp.mail.error;

import com.huake.erp.model.base.msg.BaseErrorCode;
import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 用户相关错误码 12000-12999
 *
 * @author xiaokang
 * @since 2022-12-06
 */
public interface AuthErrorCode extends BaseErrorCode {


    ErrorCodeModel CERTIFICATE_EXPIRE = new ErrorCodeModel(10007, "用户凭证已过期");

}
