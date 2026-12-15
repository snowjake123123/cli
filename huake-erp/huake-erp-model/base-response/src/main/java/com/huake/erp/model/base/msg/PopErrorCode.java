package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 弹窗提醒 前端需要弹窗的特殊编码
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/pop.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/pop_en.properties
 *
 * @author heyangyang
 * @since 2023-11-22
 */

public interface PopErrorCode extends BaseErrorCode {

    /**
     * 范围 900 - 999
     */
    ErrorCodeModel PD_REPEAT = new ErrorCodeModel(901, "产品重复");
    ErrorCodeModel NO_COMMON_LANDING =
            new ErrorCodeModel(902, "首次登录用户，为了您的账号安全，请先设置您的常用登录地，点击确定后，系统会自动打开设置页面。");
    ErrorCodeModel CRM_DETAIL_NOT_AUTHORITY = new ErrorCodeModel(903, "您没有当前客户的查看权限");
    ErrorCodeModel DOCUMENT_WILL_NOT_AUTH_USER = new ErrorCodeModel(904, "不在编辑后的授权中，是否需要继续操作!");
    ErrorCodeModel SECURITY_POLICIES_OF_OTHER_ORGANIZATIONS_CANNOT_MODIFIED = new ErrorCodeModel(905, "修改失败：不可修改其他组织安全策略");
    ErrorCodeModel ELECTRONIC_SIGNATURE_NOT_SET = new ErrorCodeModel(906, "审批人{0}未设置电子签名，请提示审批人在久火APP-我的-签名设置中设置电子签名!");


    /**
     * 公共弹窗
     */
    ErrorCodeModel COMMON_POP_CONFIRM = new ErrorCodeModel(998, "公共弹窗：仅包含确认按钮");
    ErrorCodeModel COMMON_POP_CONFIRM_CANCEL = new ErrorCodeModel(999, "公共弹窗：包含确认、取消按钮");
}
