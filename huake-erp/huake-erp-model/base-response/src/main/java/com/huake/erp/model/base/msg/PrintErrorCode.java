package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 新版打印（ql-print）错误码
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/print.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/print_en.properties
 *
 * @author kian
 * @since 2026-11-02
 */
public interface PrintErrorCode extends BaseErrorCode {

    ErrorCodeModel QL_PRINT_NOT_CONFIGURED = new ErrorCodeModel(18400, "新版打印服务未配置");
    ErrorCodeModel QL_PRINT_UNAVAILABLE = new ErrorCodeModel(18401, "新版打印服务暂时不可用，请稍后再试");
    ErrorCodeModel QL_PRINT_ERROR = new ErrorCodeModel(18402, "打印服务返回：{0}");
    ErrorCodeModel PRINT_DOC_NOT_SUPPORTED = new ErrorCodeModel(18403, "这个单据还没有接入新版打印");
    ErrorCodeModel PRINT_NO_PERMISSION = new ErrorCodeModel(18404, "没有这个单据的打印权限");
    ErrorCodeModel PRINT_TEMPLATE_NO_PERMISSION = new ErrorCodeModel(18405, "没有这个单据的打印模板权限");
    ErrorCodeModel PRINT_DOC_NOT_FOUND = new ErrorCodeModel(18406, "单据不存在");
    ErrorCodeModel PRINT_DOC_NO_DATA_PERMISSION = new ErrorCodeModel(18407, "这张单据不在你的数据权限内");
    ErrorCodeModel PRINT_DATA_TOO_LARGE = new ErrorCodeModel(18408, "单据数据过大，请分批打印");
    ErrorCodeModel PRINT_NEXT_INVALID = new ErrorCodeModel(18409, "打印页面地址不正确");
    ErrorCodeModel PRINT_SIGNATURE_INVALID = new ErrorCodeModel(18410, "打印服务签名校验失败");
    ErrorCodeModel PRINT_SINGLE_ONLY = new ErrorCodeModel(18411, "打印预览一次只能预览一张单据，多张请用批量打印");
}
