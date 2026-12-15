package com.huake.erp.security.agent;

import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.exception.AgentAccessException;

/**
 * AI Agent 异常 → 统一返回值
 *
 * @author kian
 * @since 2026-10-20
 */
public final class AgentResults {

    private AgentResults() {
    }

    /**
     * 将认证/授权异常转换为失败结果；带参数时保留参数供国际化替换
     *
     * @param e   异常
     * @param <R> 数据类型
     * @return 失败结果
     */
    public static <R> BaseResult<R> fail(AgentAccessException e) {
        if (e.getArgs() != null && e.getArgs().length > 0) {
            return BaseResult.ofFailWithArgs(e.getErrorCode(), e.getArgs());
        }
        return BaseResult.ofFail(e.getErrorCode());
    }
}
