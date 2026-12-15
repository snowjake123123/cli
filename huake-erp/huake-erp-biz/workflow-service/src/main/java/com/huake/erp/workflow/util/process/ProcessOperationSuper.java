package com.huake.erp.workflow.util.process;

import cn.hutool.core.collection.CollUtil;
import com.alibaba.ttl.TransmittableThreadLocal;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
import com.huake.erp.common.tools.util.ColumnUtil;
import com.huake.erp.model.workflow.entity.PcsHiEvent;
import com.huake.erp.model.workflow.enums.PcsBizEventEnum;
import com.huake.erp.model.workflow.enums.PcsFlowStateEnum;
import com.huake.erp.model.workflow.enums.PcsHiTriggerEnum;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitFlowStateParam;
import com.huake.erp.model.workflow.vo.dto.PcsSubmitParam;
import com.huake.erp.workflow.function.PcsSingleParamFunction;

import java.util.LinkedList;
import java.util.List;

/**
 * 流程操作基类
 *
 * @param <E> 子类泛型
 * @author wangkai
 * @since 2023-07-05
 */
public abstract sealed class ProcessOperationSuper<E extends ProcessOperationSuper<E>> permits ProcessOperation {
    protected static final TransmittableThreadLocal<PcsSubmitParam> PARAMS = new TransmittableThreadLocal<>();

    @SuppressWarnings({"unchecked", "varargs"})
    protected E self() {
        return (E) this;
    }

    /**
     * set property
     *
     * @return ProcessOperationSuper
     */
    private PcsSubmitParam getParam() {
        PcsSubmitParam p = PARAMS.get();
        if (p == null) {
            p = new PcsSubmitParam();
            PARAMS.set(p);
        }
        return p;
    }

    /**
     * 创建流程参数
     *
     * @param p PcsSubmitParam
     * @return E
     */
    public E createProcess(PcsSubmitParam p) {
        PARAMS.set(p);
        return self();
    }

    /**
     * 设置自动回调审核通过方法
     *
     * @param autoAgreeIfNoApprove 当单据未开启审核时，是否自动回调审核通过方法
     * @return E
     */
    public E setAutoAgreeIfNoApprove(boolean autoAgreeIfNoApprove) {
        getParam().setAutoAgreeIfNoApprove(autoAgreeIfNoApprove);
        return self();
    }

    /**
     * 设置自动更新业务表单的流程状态
     *
     * @param autoUpdateBizFormFlowState 当单据未开启审核时，自动更新业务表单的流程状态
     * @return E
     */
    public E setAutoUpdateBizFormFlowState(boolean autoUpdateBizFormFlowState) {
        getParam().setAutoUpdateBizFormFlowState(autoUpdateBizFormFlowState);
        return self();
    }

    /**
     * 设置业务表审核状态字段
     *
     * @param fn 参数
     * @return E
     */
    public <T, R> E setStateColumn(SFunction<T, ? extends R> fn) {
        Class<?> entityClass = ColumnUtil.getClass(fn);
        TableName tn = entityClass.getAnnotation(TableName.class);
        String tableName = tn.value();
        String column = ColumnUtil.getFieldNameToUnderlineCase(fn);
        String pkId = ColumnUtil.getPkIdToUnderlineCase(entityClass);
        PcsSubmitFlowStateParam flowStateParam = new PcsSubmitFlowStateParam();
        flowStateParam.setTableName(tableName);
        flowStateParam.setFlowStateColumn(column);
        flowStateParam.setFlowStateValue(PcsFlowStateEnum.EMPTY.getCode());
        flowStateParam.setPkIdColumn(pkId);
        flowStateParam.setPkIdValue(getParam().getFormId());
        getParam().setFlowStateParam(flowStateParam);
        return self();
    }

    /**
     * 设置发起用户
     *
     * @param userId 发起人ID
     * @return E
     */
    public E setUserId(Long userId) {
        getParam().setUserId(userId);
        return self();
    }

    /**
     * 添加内置触发器
     *
     * @param triggerType 触发类型
     * @param function    触发方法
     * @param <T>         参数
     * @return E
     */
    public <T> E addTrigger(PcsHiTriggerEnum triggerType, PcsSingleParamFunction<T> function) {
        PcsHiEvent trigger = function.getEvent();
        trigger.setType(PcsBizEventEnum.TRIGGER.getCode());
        trigger.setTriggerType(triggerType.getCode());
        List<PcsHiEvent> eventList = CollUtil.defaultIfEmpty(getParam().getEventList(), new LinkedList<>());
        eventList.add(trigger);
        getParam().setEventList(eventList);
        return self();
    }

//    /**
//     * 添加内置拦截器
//     *
//     * @param function 拦截方法
//     * @param fns      参数
//     * @param <T>      拦截方法-参数泛型
//     * @param <V>      参数-从属对象泛型
//     * @param <N>      参数-泛型
//     * @return E
//     */
//    @SafeVarargs
//    public final <T, V, N> E addInterceptor(PcsSingleParamFunction<T> function,
//                                            SFunction<V, N>... fns) {
//        return addEvent(function, fns);
//    }
//
//    /**
//     * 添加内置拦截器
//     *
//     * @param function 拦截方法
//     * @param fns      参数
//     * @param <T1>     拦截方法-参数1泛型
//     * @param <T2>     拦截方法-参数2泛型
//     * @param <V>      参数-从属对象泛型
//     * @param <N>      参数-泛型
//     * @return E
//     */
//    @SafeVarargs
//    public final <T1, T2, V, N> E addInterceptor(PcsDualParamFunction<T1, T2> function,
//                                                 SFunction<V, N>... fns) {
//        return addEvent(function, fns);
//    }
//
//    /**
//     * 添加内置拦截器
//     *
//     * @param function 拦截方法
//     * @param fns      参数
//     * @param <T1>     拦截方法-参数1泛型
//     * @param <T2>     拦截方法-参数2泛型
//     * @param <T3>     拦截方法-参数3泛型
//     * @param <V>      参数-从属对象泛型
//     * @param <N>      参数-泛型
//     * @return E
//     */
//    @SafeVarargs
//    public final <T1, T2, T3, V, N> E addInterceptor(PcsThreeParamFunction<T1, T2, T3> function,
//                                                     SFunction<V, N>... fns) {
//        return addEvent(function, fns);
//    }
//
//    /**
//     * 添加内置拦截器
//     *
//     * @param function 拦截方法
//     * @param fns      参数
//     * @param <T1>     拦截方法-参数1泛型
//     * @param <T2>     拦截方法-参数2泛型
//     * @param <T3>     拦截方法-参数3泛型
//     * @param <T4>     拦截方法-参数4泛型
//     * @param <V>      参数-从属对象泛型
//     * @param <N>      参数-泛型
//     * @return E
//     */
//    @SafeVarargs
//    public final <T1, T2, T3, T4, V, N> E addInterceptor(PcsFourParamFunction<T1, T2, T3, T4> function,
//                                                         SFunction<V, N>... fns) {
//        return addEvent(function, fns);
//    }
//
//    /**
//     * 添加内置拦截器
//     *
//     * @param function 拦截方法
//     * @param fns      参数
//     * @param <V>      参数-从属对象泛型
//     * @param <N>      参数-泛型
//     * @return E
//     */
//    @SafeVarargs
//    private <V, N> E addEvent(PcsEventFunction function, SFunction<V, N>... fns) {
//        List<String> paramList = ColumnUtil.getFieldNames(fns);
//        PcsHiEvent interceptor = function.getEvent();
//        interceptor.setType(PcsBizEventEnum.INTERCEPTOR.getCode());
//        interceptor.setVariables(CollUtil.join(paramList, StrPool.COMMA));
//        List<PcsHiEvent> eventList = CollUtil.defaultIfEmpty(getParam().getEventList(), new LinkedList<>());
//        eventList.add(interceptor);
//        getParam().setEventList(eventList);
//        return self();
//    }

}
