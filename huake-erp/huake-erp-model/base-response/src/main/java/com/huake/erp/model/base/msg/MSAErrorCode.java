package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 微服务错误码（47000 ~ 47199）
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/msa.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/msa_en.properties
 *
 * @author kimi
 * @since 2025-12-12
 **/
public interface MSAErrorCode extends BaseErrorCode {

    ErrorCodeModel FEIGN_INTERCEPTOR_USER_EMPTY = new ErrorCodeModel(47000, "Feign拦截器传递认证信息失败，用户信息为空");


    /**
     * 空方法
     */
    @Override
    void empty();
}
