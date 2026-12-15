package com.huake.erp.workflow.function;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.ArrayUtil;
import cn.hutool.core.util.ClassUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.workflow.entity.PcsHiEvent;

import java.io.Serializable;
import java.lang.invoke.SerializedLambda;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * 流程内置事件函数接口
 *
 * @param <T> T
 * @author wangkai
 * @since 2023-07-04
 */
public interface PcsEventFunction<T> extends Serializable {

    private SerializedLambda getSerializedLambda() throws NoSuchMethodException,
            InvocationTargetException, IllegalAccessException {
        Method write = this.getClass().getDeclaredMethod("writeReplace");
        ReflectUtil.setAccessible(write);
        return (SerializedLambda) write.invoke(this);
    }

    /**
     * 获取Classname
     *
     * @return beanName
     */
    default String getClassName() {
        try {
            return getSerializedLambda().getImplClass();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取Spring bean
     *
     * @return beanName
     */
    default String getBeanName() {
        try {
            String clsName = getClassName();
            Class<T> cls = ClassUtil.loadClass(clsName);
            String[] beans = SpringUtil.getBeanNamesForType(cls);
            if (ArrayUtil.isEmpty(beans)) {
                return null;
            }
            return beans[0];
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取方法名称
     *
     * @return methodName
     */
    default String getMethodName() {
        try {
            return getSerializedLambda().getImplMethodName();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 获取触发对象
     *
     * @return className:bean:method
     */
    default PcsHiEvent getEvent() {
        String className = getClassName();
        String beanName = getBeanName();
        String methodName = getMethodName();
        if (CharSequenceUtil.isBlank(beanName)) {
            throw new ServiceException(PcsErrorCode.E4224);
        }
        if (CharSequenceUtil.isBlank(methodName)) {
            throw new ServiceException(PcsErrorCode.E4225);
        }
        PcsHiEvent event = new PcsHiEvent();
        event.setClassName(className);
        event.setBeanName(beanName);
        event.setMethodName(methodName);
        return event;
    }
}
