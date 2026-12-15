package com.huake.erp.wecom.dto;

import lombok.Getter;

/**
 * 单个企微异步同步任务的执行汇总。
 *
 * @author sunxk
 * @since 2026-08-04
 */
@Getter
public class WecomSyncExecutionResult {

    private final int totalCount;
    private int successCount;
    private int failCount;
    private String errorCode;
    private String errorMessage;

    public WecomSyncExecutionResult(int totalCount) {
        this.totalCount = totalCount;
    }

    public static WecomSyncExecutionResult success(int successCount) {
        WecomSyncExecutionResult result = new WecomSyncExecutionResult(successCount);
        result.successCount = successCount;
        return result;
    }

    public void increaseSuccess() {
        successCount++;
    }

    public void recordFailure(String code, String message) {
        failCount++;
        errorCode = code;
        errorMessage = message;
    }
}
