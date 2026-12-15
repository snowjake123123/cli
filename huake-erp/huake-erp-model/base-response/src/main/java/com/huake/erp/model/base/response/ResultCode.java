package com.huake.erp.model.base.response;

import com.huake.erp.model.base.msg.CommonErrorCode;
import lombok.AllArgsConstructor;
import lombok.Getter;


/**
 * HTTP 状态码枚举 业务异常请参考 {@link CommonErrorCode}
 *
 * 新增状态码时，以数字状态码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/result.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/result_en.properties
 *
 * @author xiaokang
 * @since 2022-11-01
 */
@Getter
@AllArgsConstructor
public enum ResultCode implements IResultCode {

    /**
     * 操作成功
     */
    SUCCESS(200, "success"),

    /**
     * 参数错误
     */
    PARAM_MISS(400, "您输入的参数格式不合法，请核对后再提交"),

    /**
     * 请求未授权
     */
    UN_AUTHORIZED(401, "请求未授权"),


    /**
     * 请求方法不被允许
     */
    METHOD_NOT_ALLOWED(405, "请求方法不被允许（GET/POST 错误）"),

    /**
     * 服务器异常
     */
    INTERNAL_SERVER_ERROR(500, "服务异常");


    /**
     * code编码
     */
    final int code;
    /**
     * 中文信息描述
     */
    final String message;

}
