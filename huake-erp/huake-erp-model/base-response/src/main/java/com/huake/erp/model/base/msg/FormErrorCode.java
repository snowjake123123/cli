package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;
/**
 * 自定义表单模块异常错误码枚举
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/form.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/form_en.properties
 *
 * @author 杨海生
 * @since 2026-03-12
 */

public interface FormErrorCode extends BaseErrorCode {

    ErrorCodeModel CUSTOM_FORM_CATALOG_NOT_EXIST = new ErrorCodeModel(16780, "表单分类不存在");
    ErrorCodeModel CUSTOM_FORM_CATALOG_NAME_REPEAT = new ErrorCodeModel(16781, "表单分类名称重复");
    ErrorCodeModel CUSTOM_FORM_CATALOG_NAME_EN_REPEAT = new ErrorCodeModel(16782, "表单分类英文名称重复");
    ErrorCodeModel CUSTOM_FORM_CATALOG_USED_CAN_NOT_DELETE = new ErrorCodeModel(16783, "表单分类已被使用，不能删除");
    ErrorCodeModel CUSTOM_FORM_CATALOG_DELETE_IDS_EMPTY = new ErrorCodeModel(16784, "请选择需要删除的表单分类");
    ErrorCodeModel CUSTOM_FORM_NOT_EXIST = new ErrorCodeModel(16785, "表单不存在");
    ErrorCodeModel CUSTOM_FORM_NAME_EMPTY = new ErrorCodeModel(16786, "表单名称不能为空");
    ErrorCodeModel CUSTOM_FORM_NAME_TOO_LONG = new ErrorCodeModel(16787, "表单名称长度不能超过50个字符");
    ErrorCodeModel CUSTOM_FORM_DESCRIPTION_TOO_LONG = new ErrorCodeModel(16788, "表单描述长度不能超过200个字符");
    ErrorCodeModel CUSTOM_FORM_STARTER_SCOPE_EMPTY = new ErrorCodeModel(16789, "请选择谁可以发起");
    ErrorCodeModel CUSTOM_FORM_MAINTAINER_SCOPE_EMPTY = new ErrorCodeModel(16790, "请选择谁可以维护");
    ErrorCodeModel CUSTOM_FORM_STATUS_CAN_NOT_DELETE = new ErrorCodeModel(16791, "启用状态的表单，不能删除");
    ErrorCodeModel CUSTOM_FORM_USED_CAN_NOT_DELETE = new ErrorCodeModel(16792, "该表单已被申请单引用，不能删除");
    ErrorCodeModel CUSTOM_FORM_USED_CAN_NOT_DISABLE = new ErrorCodeModel(16793, "该表单已被申请单引用，不能关闭");
    ErrorCodeModel CUSTOM_FORM_APPROVAL_REQUIRED = new ErrorCodeModel(16794, "启用前请先完成审批流程配置");
    ErrorCodeModel CUSTOM_FORM_WORKFLOW_SAVE_FAIL = new ErrorCodeModel(16795, "审批流程保存失败");
    ErrorCodeModel CUSTOM_FORM_WORKFLOW_PUBLISH_FAIL = new ErrorCodeModel(16796, "审批流程发布失败");
    ErrorCodeModel CUSTOM_FORM_STATUS_INVALID = new ErrorCodeModel(16797, "表单状态不合法");
    ErrorCodeModel CUSTOM_FORM_SCOPE_TYPE_INVALID = new ErrorCodeModel(16798, "权限类型不合法");
    ErrorCodeModel CUSTOM_FORM_DELETE_ID_EMPTY = new ErrorCodeModel(16799, "请选择需要删除的表单");
    ErrorCodeModel CUSTOM_FORM_APPLY_NOT_EXIST = new ErrorCodeModel(16800, "申请单不存在");
    ErrorCodeModel CUSTOM_FORM_APPLY_FORM_ID_EMPTY = new ErrorCodeModel(16801, "请选择表单");
    ErrorCodeModel CUSTOM_FORM_APPLY_DATA_EMPTY = new ErrorCodeModel(16802, "表单数据不能为空");
    ErrorCodeModel CUSTOM_FORM_APPLY_NO_STARTER_AUTH = new ErrorCodeModel(16803, "您没有该表单的发起权限");
    ErrorCodeModel CUSTOM_FORM_APPLY_SAVE_FORBID = new ErrorCodeModel(16804, "仅申请人及其上级可保存，且执行中、已完成的表单不能保存");
    ErrorCodeModel CUSTOM_FORM_APPLY_DELETE_FORBID = new ErrorCodeModel(16805, "执行中、已完成的表单，不能删除");
    ErrorCodeModel CUSTOM_FORM_APPLY_DELETE_AUTH_FORBID = new ErrorCodeModel(16806, "仅申请人及其上级可以删除");
    ErrorCodeModel CUSTOM_FORM_APPLY_SUBMIT_FORBID = new ErrorCodeModel(16807, "仅申请人及其上级可提交，且当前状态不允许提交");
    ErrorCodeModel CUSTOM_FORM_APPLY_HISTORY_NOT_EXIST = new ErrorCodeModel(16808, "表单历史不存在");
    ErrorCodeModel CUSTOM_FORM_APPLY_DELETE_IDS_EMPTY = new ErrorCodeModel(16809, "请选择需要删除的申请单");
    ErrorCodeModel CUSTOM_FORM_APPLY_CANCEL_SUBMIT_FORBID = new ErrorCodeModel(16810, "仅申请人及其上级可取消提交，且当前状态需为审批中");
    ErrorCodeModel CUSTOM_FORM_NO_MAINTAINER_AUTH = new ErrorCodeModel(16811, "您没有该表单的维护权限");
    ErrorCodeModel CUSTOM_FORM_CATALOG_DEFAULT_CAN_NOT_MODIFY = new ErrorCodeModel(16812, "系统内置分类不允许修改");
    ErrorCodeModel CUSTOM_FORM_CATALOG_DEFAULT_CAN_NOT_DELETE = new ErrorCodeModel(16813, "系统内置分类不允许删除");
    ErrorCodeModel CUSTOM_FORM_NO_STARTER_AUTH = new ErrorCodeModel(16814, "您没有该表单发起权限，请联系管理员配置！");
    ErrorCodeModel CUSTOM_FORM_CLOSED_CAN_NOT_START = new ErrorCodeModel(16815, "该表单已关闭，无法发起！");
    ErrorCodeModel CUSTOM_FORM_APPLY_OPERATING = new ErrorCodeModel(16816, "申请单正在处理中，请稍后再试");
    ErrorCodeModel CUSTOM_FORM_APPLY_DATA_ERROR = new ErrorCodeModel(16819, "申请单数据异常，无法打印");

    @Override
    void empty();
}
