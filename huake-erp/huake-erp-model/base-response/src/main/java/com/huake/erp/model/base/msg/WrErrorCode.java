package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 工作报告中心（93042 ~ 93075）
 *
 * @author 苗朝府
 * @since 2026-10-20
 */
public interface WrErrorCode extends BaseErrorCode {

    /**
     * 93042 未匹配到适用规则
     */
    ErrorCodeModel WR_RULE_REQUIRED = new ErrorCodeModel(93042, "当前人员与周期没有适用规则，请联系组织管理者。");

    /**
     * 93043 适用范围为空
     */
    ErrorCodeModel WR_SCOPE_REQUIRED = new ErrorCodeModel(93043, "适用范围需至少选择部门、岗位、角色或人员中的一项。");

    /**
     * 93044 规则冲突
     */
    ErrorCodeModel WR_RULE_CONFLICT = new ErrorCodeModel(93044, "{0}，已命中{1}规则！");

    /**
     * 93045 同人同类型同周期重复
     */
    ErrorCodeModel WR_DUPLICATE = new ErrorCodeModel(93045, "该人员、类型和周期已有报告，请定位既有记录。");

    /**
     * 93046 已提交不可直接修改
     */
    ErrorCodeModel WR_WITHDRAW_FIRST = new ErrorCodeModel(93046, "请先撤回后，再修改！");

    /**
     * 93047 启用态规则不可修改
     */
    ErrorCodeModel WR_RULE_ENABLE_NOT_EDIT = new ErrorCodeModel(93047, "启用状态的规则不可修改，请先停用");

    /**
     * 93048 启用态规则不可删除
     */
    ErrorCodeModel WR_RULE_ENABLE_NOT_DELETE = new ErrorCodeModel(93048, "启用状态的规则不可删除，请先停用。");

    /**
     * 93049 模板被报告引用
     */
    ErrorCodeModel WR_TEMPLATE_REFERENCED = new ErrorCodeModel(93049, "该模板已被报告引用，无法删除");

    /**
     * 93050 规则名称重复
     */
    ErrorCodeModel WR_RULE_NAME_EXISTS = new ErrorCodeModel(93050, "规则名称已存在，请更换");

    /**
     * 93051 状态不允许该操作
     */
    ErrorCodeModel WR_STATUS_NOT_ALLOW = new ErrorCodeModel(93051, "当前状态无法执行该操作");

    /**
     * 93052 无查看权限
     */
    ErrorCodeModel WR_NO_VIEW_PERMISSION = new ErrorCodeModel(93052, "您无权查看该报告");

    /**
     * 93053 非责任审阅人
     */
    ErrorCodeModel WR_ONLY_REVIEWER = new ErrorCodeModel(93053, "仅责任审阅人可执行该操作");

    /**
     * 93054 退回原因校验
     */
    ErrorCodeModel WR_RETURN_REASON_INVALID = new ErrorCodeModel(93054, "退回原因必填且不超过 100 字");

    /**
     * 93055 审阅意见过长
     */
    ErrorCodeModel WR_REVIEW_OPINION_TOO_LONG = new ErrorCodeModel(93055, "审阅意见不能超过 100 字");

    /**
     * 93056 评论长度校验
     */
    ErrorCodeModel WR_COMMENT_LENGTH_INVALID = new ErrorCodeModel(93056, "评论内容长度为 1～2000 字");

    /**
     * 93057 已归档只读
     */
    ErrorCodeModel WR_ARCHIVED_READ_ONLY = new ErrorCodeModel(93057, "已归档记录只读");

    /**
     * 93058 解除归档原因必填
     */
    ErrorCodeModel WR_UNARCHIVE_REASON_REQUIRED = new ErrorCodeModel(93058, "解除归档必须填写原因");

    /**
     * 93059 汇报链指定对象不完整
     */
    ErrorCodeModel WR_CHAIN_TARGET_REQUIRED = new ErrorCodeModel(93059, "请完整选择指定人员或指定岗位");

    /**
     * 93060 主文件格式为空
     */
    ErrorCodeModel WR_FILE_TYPE_REQUIRED = new ErrorCodeModel(93060, "请至少保留一种主文件格式");

    /**
     * 93061 文件格式或大小不合法
     */
    ErrorCodeModel WR_FILE_LIMIT = new ErrorCodeModel(93061, "文件格式不支持 / 文件超过 {0} MB");

    /**
     * 93063 字段值范围不合法
     */
    ErrorCodeModel WR_FIELD_VALUE_INVALID = new ErrorCodeModel(93063, "百分比需在 0～100 / 评分需在 0～5 / 数值最多 4 位小数");

    /**
     * 93064 模板字段超限
     */
    ErrorCodeModel WR_FIELD_OVER_LIMIT = new ErrorCodeModel(93064, "模板字段最多 30 个");

    /**
     * 93065 启用校验未通过
     */
    ErrorCodeModel WR_ENABLE_VALIDATE_FAIL = new ErrorCodeModel(93065, "规则/模板启用校验未通过：{0}");

    /**
     * 93066 汇报链无法解析
     */
    ErrorCodeModel WR_CHAIN_UNRESOLVABLE = new ErrorCodeModel(93066, "汇报链无法解析：{0}");

    /**
     * 93067 功能未开通
     */
    ErrorCodeModel WR_FUNCTION_NOT_ENABLED = new ErrorCodeModel(93067, "功能未开通");

    /**
     * 93068 无可导出数据
     */
    ErrorCodeModel WR_EXPORT_EMPTY = new ErrorCodeModel(93068, "当前范围无可导出数据");

    /**
     * 93069 仅汇报人可操作
     */
    ErrorCodeModel WR_ONLY_REPORTER = new ErrorCodeModel(93069, "仅汇报人可执行该操作");

    /**
     * 93070 模板报告类型不可改
     */
    ErrorCodeModel WR_TEMPLATE_TYPE_IMMUTABLE = new ErrorCodeModel(93070, "模板报告类型保存后不可修改");

    /**
     * 93071 模板字段为空
     */
    ErrorCodeModel WR_FIELD_EMPTY = new ErrorCodeModel(93071, "请至少添加一个字段");

    /**
     * 93072 字段名称未填写
     */
    ErrorCodeModel WR_FIELD_LABEL_REQUIRED = new ErrorCodeModel(93072, "第{0}行字段名称不能为空");

    /**
     * 93073 字段名称重复
     */
    ErrorCodeModel WR_FIELD_LABEL_DUPLICATE = new ErrorCodeModel(93073, "字段名称【{0}】重复，请修改");

    /**
     * 93074 启用态模板不可删除
     */
    ErrorCodeModel WR_TEMPLATE_ENABLE_NOT_DELETE = new ErrorCodeModel(93074, "启用状态的模板不可删除，请先停用");

    /**
     * 93075 已审阅不能退回
     */
    ErrorCodeModel WR_ALREADY_REVIEWED = new ErrorCodeModel(93075, "已审阅的报告不能退回");

    /**
     * 空方法
     */
    void empty();

}
