package com.huake.erp.workflow.function;

import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;

/**
 * 流程内置触发方法函数接口
 *
 * @param <T1> 参数1
 * @param <T2> 参数2
 * @author wangkai
 * @since 2023-07-04
 */
public interface PcsDualParamFunction<T1, T2> extends PcsEventFunction {

    /**
     * @param t1 参数1
     * @param t2 参数2
     * @return 返回值
     */
    PcsBizEventResult get(T1 t1, T2 t2);
}
