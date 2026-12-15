package com.huake.erp.crm.aspect;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ClassUtil;
import cn.hutool.core.util.ReflectUtil;
import com.google.common.collect.Lists;
import com.huake.erp.common.tools.annotation.CrmWriteEs;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.crm.service.es.CrmCustomerEsService;
import com.huake.erp.crm.vo.resp.CrmCustomerInsertRespVo;
import com.huake.erp.model.base.enums.CrmOperateEsTypeEnum;
import com.huake.erp.model.base.msg.CustomerErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 客户操作日志切面接入
 *
 * @author heyangyang
 * @since 2023-03-17
 */
@Component
@Aspect
@Slf4j
@Getter
public class CrmWriteEsAspect {

    @Resource
    private CrmCustomerEsService crmCustomerEsService;

    /**
     * 是否开启了es查询，默认为false关闭
     */
    @Value("${huake.elasticsearch.enabled:false}")
    private boolean esEnabled;
    /**
     * 切点设置
     */
    @Pointcut("@annotation(com.huake.erp.common.tools.annotation.CrmWriteEs)")
    public void logPointCut() {

    }

    /**
     * 客户操作记录
     *
     * @param point 切入点
     */
    @AfterReturning(value = "logPointCut()", returning = "obj")
    public void operateCrmEs(JoinPoint point, Object obj) throws ServiceException {
        // 判断是否开启es查询
        if (!esEnabled) {
            return;
        }
        // 操作类型
        MethodSignature signature = (MethodSignature) point.getSignature();
        // 获取入参
        Object[] args = point.getArgs();
        // 获取方法与注解
        Method method = signature.getMethod();
        CrmWriteEs operation = method.getAnnotation(CrmWriteEs.class);
        CrmOperateEsTypeEnum crmOperateEsTypeEnum = operation.operateType();
        int fieldIndex = operation.fieldIndex();
        String fieldName = operation.fieldName();
        Class<?> fieldType = operation.fieldType();
        Class<?> fieldClass = operation.fieldClass();
        log.info("客户同步ES切面，操作类型：{}，字段名称：{}，字段类型：{}，方法：{}，入参：{}，返回结果：{}",
                crmOperateEsTypeEnum, fieldName, fieldClass, method.getName(), args, obj);
        if (Objects.nonNull(obj) && obj instanceof BaseResult baseResult) {
            if (baseResult.getCode() != 200) {
                log.info("方法：{}---执行失败，结果：{}，客户无须同步ES", method.getName(), baseResult);
                return;
            }
        }
        switch (crmOperateEsTypeEnum) {
            case ADD -> handlerAdd(obj);
            case EDIT -> handlerEdit(args, fieldName, fieldClass, "receiveCustomer".equals(method.getName()));
            case DEL -> handlerDel(args, fieldIndex, fieldName, fieldType, fieldClass);
            case MERGE -> handlerMerge(args, fieldIndex, fieldName, fieldType, fieldClass);
            default -> log.error("客户数据同步ES失败，未找到对应操作类型！");
        }
    }

    /**
     * 处理新增客户数据同步ES
     *
     * @param args
     * @param fieldName
     * @param fieldClass 字段类
     */
    private void handlerMerge(Object[] args, int fieldIndex, String fieldName, Class<?> fieldType, Class<?> fieldClass) throws ServiceException {
        Object customerObj = args[0];
        // 入参为空时无客户可同步，直接跳过，避免切面NPE拖垮业务事务
        if (Objects.isNull(customerObj)) {
            return;
        }
        Object mergedCustomerId = ReflectUtil.getFieldValue(customerObj, "mergedCustomerId");
        Object retainCustomerId = ReflectUtil.getFieldValue(customerObj, "retainCustomerId");
        if (Objects.isNull(mergedCustomerId) || Objects.isNull(retainCustomerId)) {
            log.error("客户数据同步ES失败，合并客户操作参数错误！");
            return;
        }
        List<Long> customerIds = Lists.newArrayList((Long) mergedCustomerId, (Long) retainCustomerId);
        crmCustomerEsService.updateCustomerToEs(customerIds);
    }

    /**
     * 处理删除客户数据同步ES
     *
     * @param args
     * @param fieldName
     * @param fieldClass
     */
    private void handlerDel(Object[] args, int fieldIndex, String fieldName, Class<?> fieldType, Class<?> fieldClass) throws ServiceException {
        List<Long> customerIds = getCustomerIds(args, fieldName, fieldClass);
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        crmCustomerEsService.deleteIdForEs(customerIds);
    }

    /**
     * 处理编辑客户数据同步ES
     *
     * @param args
     * @param fieldName
     * @param fieldClass
     */
    private void handlerEdit(Object[] args, String fieldName, Class<?> fieldClass, boolean immediate) throws ServiceException {
        List<Long> customerIds = getCustomerIds(args, fieldName, fieldClass);
        if (CollUtil.isEmpty(customerIds)) {
            return;
        }
        crmCustomerEsService.updateCustomerToEs(customerIds, immediate);
    }


    /**
     * 处理新增客户数据同步ES
     *
     * @param obj
     */
    private void handlerAdd(Object obj) throws ServiceException {
        // 获取返回值
        if (obj instanceof BaseResult baseResult) {
            if (baseResult.getData() instanceof CrmCustomerInsertRespVo crmCustomerInsertRespVo) {
                crmCustomerEsService.buildAndSaveCustomerToEs(crmCustomerInsertRespVo.getCustomerId());
            } else {
                log.error("客户数据同步ES失败，新增客户返回值类型错误！");
            }
        } else {
            log.error("客户数据同步ES失败，新增客户返回值类型错误！");
        }
    }

    /**
     * 获取客户id
     *
     * @param args
     * @param fieldName
     * @param fieldClass 字段类型
     * @return 客户id集合
     */
    private List<Long> getCustomerIds(Object[] args, String fieldName, Class<?> fieldClass) {
        Object customerObj = args[0];
        // 入参为空（如散客单无客户id）时无客户可同步，直接跳过，避免切面NPE拖垮业务事务
        if (Objects.isNull(customerObj)) {
            return Collections.emptyList();
        }
        if (Objects.isNull(fieldClass) || Object.class.equals(fieldClass)) {
            if (customerObj instanceof List) {
                return tranCustomer(customerObj);
            } else {
                Object o = customerObj;
                // 客户id在路径上
                if (!(ClassUtil.isBasicType(customerObj.getClass()) || customerObj.getClass() == Long.class)) {
                    o = getCustomerIdField(customerObj, fieldName);
                }
                if (Objects.nonNull(o)) {
                    if (o instanceof List) {
                        return tranCustomer(o);
                    }
                    return Lists.newArrayList((Long) o);
                }
            }
        } else {
            Field[] fields = ReflectUtil.getFields(customerObj.getClass(), field -> field.getType().isAssignableFrom(fieldClass));
            if (fields == null || fields.length == 0) {
                throw new ServiceException(CustomerErrorCode.E26713, fieldClass.getSimpleName());
            }
            Object fieldValue = ReflectUtil.getFieldValue(customerObj, fields[0]);
            Object o = getCustomerIdField(fieldValue, fieldName);
            if (Objects.nonNull(o)) {
                if (o instanceof List) {
                    return tranCustomer(o);
                }
                return Lists.newArrayList((Long) o);
            }
        }
        return Collections.emptyList();
    }

    public static Object getCustomerIdField(Object obj, String fieldName) {
        //判断是否有TableId注解,有即为主键
        Field[] fields = ReflectUtil.getFields(obj.getClass(), field -> field.getName().equalsIgnoreCase(fieldName));
        //通过hutool工具包BeanUtil工具将实体类转换为Map
        Map<String, Object> newMap = BeanUtil.beanToMap(obj);
        if (fields.length > 0) {
            return newMap.get(fields[0].getName());
        }
        return null;
    }

    /**
     * 类型转换
     *
     * @param o 需要转换的数据
     * @return 客户id
     */
    private List<Long> tranCustomer(Object o) {
        List<Long> customerIds = Lists.newArrayList();
        for (Object o1 : (List) o) {
            if (o1 instanceof Long) {
                customerIds.add((Long) o1);
            }
        }
        return customerIds;
    }
}
