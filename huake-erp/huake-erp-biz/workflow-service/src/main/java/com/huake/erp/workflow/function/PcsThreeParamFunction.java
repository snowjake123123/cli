package com.huake.erp.workflow.function;

import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;

/**
 * 流程内置触发方法函数接口
 *
 * @param <T1> 参数1
 * @param <T2> 参数2
 * @param <T3> 参数3
 * @author wangkai
 * @since 2023-07-04
 */
public interface PcsThreeParamFunction<T1, T2, T3> extends PcsEventFunction {
    /**
     * @param t1 参数1
     * @param t2 参数2
     * @param t3 参数3
     * @return 返回值
     */
    PcsBizEventResult get(T1 t1, T2 t2, T3 t3);
}
