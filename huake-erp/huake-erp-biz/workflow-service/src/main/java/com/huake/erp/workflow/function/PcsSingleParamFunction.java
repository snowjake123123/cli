package com.huake.erp.workflow.function;

import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;

/**
 * 流程内置触发方法函数接口
 *
 * @param <T> 参数
 * @author wangkai
 * @since 2023-07-04
 */
public interface PcsSingleParamFunction<T> extends PcsEventFunction {
    /**
     * @param t 参数
     * @return 返回值
     */
    PcsBizEventResult get(T t);
}
