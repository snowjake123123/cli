package com.huake.erp.saga;

import com.alibaba.fastjson2.JSON;
import lombok.Getter;

/**
 * 远程写调用结果载体，携带结果分类、成功结果 JSON 或稳定错误信息。
 *
 * @author 杨海生
 * @since 2026-08-18
 */
@Getter
public final class RemoteStepResult {

    /**
     * 结果分类。
     */
    private final RemoteStepOutcome outcome;

    /**
     * 远程成功结果完整 JSON，仅 SUCCESS 时有值。
     */
    private final String resultPayloadJson;

    /**
     * 稳定错误码，REJECTED 或 PENDING 时记录。
     */
    private final String errorCode;

    /**
     * 错误提示，超长由落库方截断。
     */
    private final String errorMessage;

    /**
     * 查询恢复时返回的 参与服务操作状态；同步响应未查询状态时为空。
     */
    private final Integer wmsOperationStatus;

    private RemoteStepResult(RemoteStepOutcome outcome, String resultPayloadJson,
                                     String errorCode, String errorMessage, Integer wmsOperationStatus) {
        this.outcome = outcome;
        this.resultPayloadJson = resultPayloadJson;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.wmsOperationStatus = wmsOperationStatus;
    }

    /**
     * 构造成功结果
     *
     * @param data WMS 动作返回数据
     * @return 成功结果载体
     */
    public static RemoteStepResult success(Object data) {
        return new RemoteStepResult(RemoteStepOutcome.SUCCESS,
                data == null ? null : JSON.toJSONString(data), null, null, null);
    }

    /**
     * 构造查询恢复得到的成功结果。
     *
     * @param data WMS 动作返回数据
     * @param wmsOperationStatus 参与服务操作状态
     * @return 成功结果载体
     */
    public static RemoteStepResult success(Object data, Integer wmsOperationStatus) {
        return new RemoteStepResult(RemoteStepOutcome.SUCCESS,
                data == null ? null : JSON.toJSONString(data), null, null, wmsOperationStatus);
    }

    /**
     * 构造明确拒绝结果
     *
     * @param errorCode 稳定错误码
     * @param errorMessage 错误提示
     * @return 拒绝结果载体
     */
    public static RemoteStepResult rejected(String errorCode, String errorMessage) {
        return rejected(errorCode, errorMessage, null);
    }

    /**
     * 构造查询恢复得到的明确拒绝结果。
     *
     * @param errorCode 稳定错误码
     * @param errorMessage 错误提示
     * @param wmsOperationStatus 参与服务操作状态
     * @return 拒绝结果载体
     */
    public static RemoteStepResult rejected(String errorCode, String errorMessage,
                                                    Integer wmsOperationStatus) {
        return new RemoteStepResult(RemoteStepOutcome.REJECTED, null,
                errorCode, errorMessage, wmsOperationStatus);
    }

    /**
     * 构造必须人工介入的终止结果。
     *
     * @param errorCode 稳定错误码
     * @param errorMessage 错误提示
     * @param wmsOperationStatus 参与服务操作状态
     * @return 人工处理结果载体
     */
    public static RemoteStepResult intervention(String errorCode, String errorMessage,
                                                        Integer wmsOperationStatus) {
        return new RemoteStepResult(RemoteStepOutcome.REQUIRES_INTERVENTION, null,
                errorCode, errorMessage, wmsOperationStatus);
    }

    /**
     * 构造结果未知载体，保持处理中等待恢复
     *
     * @param errorCode 最后错误码
     * @param errorMessage 最后错误提示
     * @return 未知结果载体
     */
    public static RemoteStepResult pending(String errorCode, String errorMessage) {
        return pending(errorCode, errorMessage, null);
    }

    /**
     * 构造查询恢复得到的结果未知载体。
     *
     * @param errorCode 最后错误码
     * @param errorMessage 最后错误提示
     * @param wmsOperationStatus 参与服务操作状态
     * @return 未知结果载体
     */
    public static RemoteStepResult pending(String errorCode, String errorMessage,
                                                   Integer wmsOperationStatus) {
        return new RemoteStepResult(RemoteStepOutcome.PENDING, null,
                errorCode, errorMessage, wmsOperationStatus);
    }
}
