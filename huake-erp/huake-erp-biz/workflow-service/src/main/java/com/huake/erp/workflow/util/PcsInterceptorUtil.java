package com.huake.erp.workflow.util;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.text.StrPool;
import cn.hutool.core.util.ClassUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.aliyun.oss.common.utils.StringUtils;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.PcsErrorCode;
import com.huake.erp.model.workflow.entity.PcsHiEvent;
import com.huake.erp.model.workflow.entity.PcsHiExecution;
import com.huake.erp.model.workflow.entity.PcsHiFormData;
import com.huake.erp.model.workflow.vo.dto.PcsBizEventResult;
import com.huake.erp.workflow.service.PcsHiEventService;
import com.huake.erp.workflow.service.PcsHiFormDataService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 拦截器工具
 *
 * @author wangkai
 * @since 2023-07-05
 */
@Component
public class PcsInterceptorUtil {

    @Resource
    private PcsHiFormDataService hiFormDataService;

    @Resource
    private PcsHiEventService hiEventService;

    /**
     * 执行拦截器
     *
     * @param execution 流程运行实例
     */
    @Transactional(rollbackFor = Exception.class)
    public void executeInterceptor(PcsHiExecution execution) {
        List<PcsHiEvent> interceptors = hiEventService.listInterceptorForExecution(execution.getId());
        for (PcsHiEvent interceptor : interceptors) {
            if (Objects.isNull(interceptor)) {
                continue;
            }
            List<PcsHiFormData> params = getFormDataList(interceptor);
            Object beanClass = SpringUtil.getBean(interceptor.getBeanName());
            Method method = getMethod(params, beanClass, interceptor);
            execute(beanClass, method, params, interceptor, execution.getFormId());
        }
    }

    /**
     * 查询参数
     *
     * @param interceptor 配置
     * @return 参数
     */
    public List<PcsHiFormData> getFormDataList(PcsHiEvent interceptor) {
        if (StringUtils.isNullOrEmpty(interceptor.getVariables())) {
            return new ArrayList<>();
        }
        List<PcsHiFormData> formDataList = hiFormDataService.getByExecutionId(interceptor.getExecutionId());
        return formDataList.stream()
                .filter(fd -> Arrays.asList(interceptor.getVariables().split(StrPool.COMMA)).contains(fd.getFCol()))
                .toList();
    }

    /**
     * 获取方法
     *
     * @param params      方法参数
     * @param beanClass   bean对象
     * @param interceptor 拦截器对象
     * @return 方法对象
     */
    public Method getMethod(List<PcsHiFormData> params, Object beanClass, PcsHiEvent interceptor) {
        Method method;
        if (CharSequenceUtil.isNotBlank(interceptor.getVariables()) && CollUtil.isNotEmpty(params)) {
            List<String> pms = Arrays.asList(interceptor.getVariables().split(StrPool.COMMA));
            Class<?>[] paramTypes = new Class[pms.size()];
            AtomicInteger ptIndex = new AtomicInteger(0);
            pms.forEach(p -> {
                if (p.equals("formId")) {
                    paramTypes[ptIndex.getAndIncrement()] = Long.class;
                } else {
                    PcsHiFormData fd = params.stream().filter(pm -> pm.getFCol().equals(p)).findFirst().orElse(null);
                    if (fd == null) {
                        throw new ServiceException(PcsErrorCode.E2122);
                    }
                    paramTypes[ptIndex.getAndIncrement()] = ClassUtil.loadClass(fd.getFType());
                }
            });
            method = ReflectUtil.getMethod(beanClass.getClass(), interceptor.getMethodName(), paramTypes);
        } else {
            method = ReflectUtil.getMethod(beanClass.getClass(), interceptor.getMethodName());
        }
        if (Objects.isNull(method)) {
            throw new ServiceException(PcsErrorCode.E2121);
        }
        return method;
    }


    /**
     * 执行方法
     *
     * @param beanClass    bean对象
     * @param method       方法名
     * @param formDataList 业务数据
     */
    @Transactional(rollbackFor = Exception.class)
    public void execute(Object beanClass,
                        Method method,
                        List<PcsHiFormData> formDataList,
                        PcsHiEvent interceptor,
                        Long formId) {
        if (CharSequenceUtil.isNotBlank(interceptor.getVariables()) && CollUtil.isNotEmpty(formDataList)) {
            List<String> pms = Arrays.asList(interceptor.getVariables().split(StrPool.COMMA));
            Object[] params = getParams(pms, formId, formDataList);
            PcsBizEventResult rs = ReflectUtil.invoke(beanClass, method, params);
            if (!rs.isResult()) {
                throw new ServiceException(rs.errorCode(), rs.getArgs());
            }
            return;
        }
        PcsBizEventResult rs = ReflectUtil.invoke(beanClass, method);
        if (!rs.isResult()) {
            throw new ServiceException(rs.errorCode(), rs.getArgs());
        }
    }

    /**
     * 组装方法参数
     *
     * @param pms          变量名
     * @param formId       表单ID
     * @param formDataList 表单数据
     * @return 参数
     */
    public Object[] getParams(List<String> pms, Long formId, List<PcsHiFormData> formDataList) {
        Object[] params = new Object[pms.size()];
        AtomicInteger ptIndex = new AtomicInteger(0);
        pms.forEach(p -> {
            if (p.equals("formId")) {
                params[ptIndex.getAndIncrement()] = formId;
            } else {
                PcsHiFormData fd = formDataList.stream().filter(pm -> pm.getFCol().equals(p))
                        .findFirst().orElse(null);
                if (fd == null) {
                    throw new ServiceException(PcsErrorCode.E2122);
                }
                if (Objects.nonNull(fd.getFType())) {
                    params[ptIndex.getAndIncrement()] = Convert.convert(
                            ClassUtil.loadClass(fd.getFType()), fd.getFVal());
                } else {
                    params[ptIndex.getAndIncrement()] = fd.getFVal();
                }
            }
        });
        return params;
    }
}
