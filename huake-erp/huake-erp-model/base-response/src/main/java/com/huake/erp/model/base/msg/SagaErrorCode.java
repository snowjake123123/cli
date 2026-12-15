package com.huake.erp.model.base.msg;

import com.huake.erp.model.base.response.ErrorCodeModel;

/**
 * 通用 Saga 协调错误码。
 *
 * <p>该错误码不绑定 WMS，供跨微服务事务登记、执行、补偿和修复使用。</p>
 *
 * <p>号段 44960 - 44969；44941 - 44945 已由 {@link WmsErrorCode} 的 WMS Saga 错误码占用，禁止复用。</p>
 *
 * 新增错误码时，以数字错误码为 key，同步配置中英文文案：
 * 中文：huake-erp-starter/src/main/resources/i18n/error-code/saga.properties
 * 英文：huake-erp-starter/src/main/resources/i18n/error-code/saga_en.properties
 *
 * @author 杨海生
 * @since 2026-08-25
 */
public interface SagaErrorCode extends BaseErrorCode {

    /**
     * 活动业务事件冲突。
     */
    ErrorCodeModel ACTIVE_CONFLICT = new ErrorCodeModel(44965, "业务事件存在进行中的 Saga 操作，请稍后再试");

    /**
     * 本地步骤处理器未注册。
     */
    ErrorCodeModel HANDLER_NOT_FOUND = new ErrorCodeModel(44966, "Saga 步骤处理器未注册，请联系管理员");

    /**
     * 业务事件已受理并处理中。
     */
    ErrorCodeModel PROCESSING = new ErrorCodeModel(44967, "业务事件已受理，事务正在处理中，请稍后查看结果");

    /**
     * 事务等待代码修复或人工处理。
     */
    ErrorCodeModel REPAIR_REQUIRED = new ErrorCodeModel(44968, "事务等待修复并自动重试，请联系管理员");

    /**
     * Saga 定义不完整。
     */
    ErrorCodeModel DEFINITION_INVALID = new ErrorCodeModel(44969, "Saga 流程定义不完整或不一致，请联系管理员");

    /** 参与者动作未接入。 */
    ErrorCodeModel ACTION_UNSUPPORTED = new ErrorCodeModel(44960, "参与服务动作未接入，请联系管理员");

    /** 步骤类型未接入。 */
    ErrorCodeModel STEP_TYPE_UNSUPPORTED = new ErrorCodeModel(44961, "Saga 步骤类型未接入，请联系管理员");

    /** 固化请求损坏或缺失。 */
    ErrorCodeModel REQUEST_INVALID = new ErrorCodeModel(44962, "Saga 固化请求缺失或摘要不一致，请联系管理员");

    /** 参与服务未注册。 */
    ErrorCodeModel PARTICIPANT_NOT_FOUND = new ErrorCodeModel(44963, "Saga 参与服务未注册，请联系管理员");

    /** 补偿路由未注册。 */
    ErrorCodeModel COMPENSATION_UNSUPPORTED = new ErrorCodeModel(44964, "Saga 补偿路由未接入，请联系管理员");
}
