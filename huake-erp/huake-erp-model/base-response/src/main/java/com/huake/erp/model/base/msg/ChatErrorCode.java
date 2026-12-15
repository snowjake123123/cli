package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 微服务错误码（47200 ~ 47399）
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/chat.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/chat_en.properties
 *
 * @author kimi
 * @since 2025-12-12
 **/
public interface ChatErrorCode extends BaseErrorCode {

    ErrorCodeModel E47200 = new ErrorCodeModel(47200, "查询聊天记录失败：{0}");
    ErrorCodeModel E47201 = new ErrorCodeModel(47201, "查询聊天记录列表失败：{0}");
    ErrorCodeModel E47202 = new ErrorCodeModel(47202, "查询档案联系人失败：{0}");
    ErrorCodeModel E47203 = new ErrorCodeModel(47203, "查询WhatsApp账号失败：{0}");


    /**
     * 空方法
     */
    @Override
    void empty();
}
