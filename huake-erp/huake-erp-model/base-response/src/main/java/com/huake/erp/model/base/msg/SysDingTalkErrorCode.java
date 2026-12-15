package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 钉钉对接相关错误码 16900-16999
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/sysdingtalk.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/sysdingtalk_en.properties
 *
 * @author lwk
 * @since 2026-07-22
 */
public interface SysDingTalkErrorCode extends BaseErrorCode {

    ErrorCodeModel DINGTALK_BINDING_NOT_CONFIGURED = new ErrorCodeModel(16900, "当前组织未配置钉钉");
    ErrorCodeModel DINGTALK_BINDING_NOT_ACTIVE = new ErrorCodeModel(16901, "钉钉组织绑定未生效");
    ErrorCodeModel DINGTALK_CORP_ALREADY_BOUND = new ErrorCodeModel(16902, "该钉钉企业已被绑定");
    ErrorCodeModel DINGTALK_ORG_ALREADY_BOUND = new ErrorCodeModel(16903, "该久火组织已有有效绑定");
    ErrorCodeModel DINGTALK_CREDENTIAL_INVALID = new ErrorCodeModel(16904, "钉钉凭证(Client ID/Client Secret)无效");
    ErrorCodeModel DINGTALK_TOKEN_UNAVAILABLE = new ErrorCodeModel(16907, "无法获取钉钉访问凭证");
    ErrorCodeModel DINGTALK_API_FAILED = new ErrorCodeModel(16908, "钉钉接口调用失败");
    ErrorCodeModel DINGTALK_SYNC_RUNNING = new ErrorCodeModel(16909, "通讯录正在同步");
    ErrorCodeModel DINGTALK_SYNC_FAILED = new ErrorCodeModel(16910, "通讯录同步失败");
    ErrorCodeModel DINGTALK_MEMBER_NOT_FOUND = new ErrorCodeModel(16911, "钉钉成员不存在");
    ErrorCodeModel DINGTALK_MEMBER_INACTIVE = new ErrorCodeModel(16912, "钉钉成员已失效");
    ErrorCodeModel DINGTALK_USER_BINDING_CONFLICT = new ErrorCodeModel(16914, "钉钉成员或久火用户已被匹配");
    ErrorCodeModel DINGTALK_USER_NOT_BOUND = new ErrorCodeModel(16915, "钉钉用户尚未匹配久火账号");
    ErrorCodeModel DINGTALK_OAUTH_STATE_INVALID = new ErrorCodeModel(16916, "登录状态无效或已过期");
    ErrorCodeModel DINGTALK_OAUTH_CODE_FAILED = new ErrorCodeModel(16917, "钉钉授权码交换失败");
    ErrorCodeModel DINGTALK_LOGIN_TICKET_INVALID = new ErrorCodeModel(16919, "登录票据无效或已消费");
    ErrorCodeModel DINGTALK_API_NO_AUTH = new ErrorCodeModel(16920, "钉钉权限未授权");
    ErrorCodeModel DINGTALK_NOT_QUERY_DEPT = new ErrorCodeModel(16921, "未找到钉钉部门");
    ErrorCodeModel DINGTALK_INVALID_PARAMETER = new ErrorCodeModel(16922, "钉钉接口无效参数");
    ErrorCodeModel DINGTALK_SYSTEM_BUSY = new ErrorCodeModel(16923, "钉钉系统繁忙");

    @Override
    void empty();
}
