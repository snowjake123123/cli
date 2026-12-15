package com.huake.erp.system.aspect;


import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.ObjectAndFieldUtils;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.annotation.EditBase;
import com.huake.erp.model.base.annotation.EditDataId;
import com.huake.erp.model.base.annotation.SysBatchEdit;
import com.huake.erp.model.base.annotation.SysEdit;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.system.service.SysEditRecordService;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * 修改记录使用spring event异步入库
 *
 * @author kimi
 * @since 2023-02-13
 */
@Aspect
@Slf4j
@Component
@EnableAspectJAutoProxy(exposeProxy = true)
public class SysEditRecordAspect {

    @Resource
    private SysEditRecordService sysEditRecordService;
    @Resource
    private ThreadPoolTaskExecutor threadPoolTaskExecutor;

    /**
     * 拦截修改详情方法
     *
     * @param point   切入点
     * @param sysEdit 修改详情注解
     * @return Object
     */
    @Around("@annotation(sysEdit)")
    @SneakyThrows
    public Object around(ProceedingJoinPoint point, SysEdit sysEdit) {
        log.info("Enter the single point operation to modify the record section,Args:{}", point.getArgs());
        // 先从参数中获取新的
        EditBase newObj = (EditBase) point.getArgs()[1];
        // 拿到主键id。再从缓存中获取旧的
        SecurityUserInfo user = SecurityUtil.getUser();
        Long mId = (Long) ObjectAndFieldUtils
                .getAnnotationFirstField(sysEdit.cla(), newObj, EditDataId.class);

        //  查询旧数据
        var beanService = SpringUtil.getBean(sysEdit.beanClass());
        EditBase oldObj = ReflectUtil.invoke(beanService, sysEdit.method(), mId);
        if (Objects.isNull(oldObj)) {
            throw new ServiceException(AdminErrorCode.E16675);
        }
        Object result = point.proceed();
        if (result instanceof BaseResult<?> proceed && !proceed.isSuccess()) {
            return proceed;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        //执行插入
        threadPoolTaskExecutor.execute(() -> {
            try {
                UserLocaleContextHolder.setLocale(locale);
                sysEditRecordService.insert(oldObj, newObj, sysEdit.cla(),
                        sysEdit, user);
            } finally {
                UserLocaleContextHolder.clear();
            }
        });
        return result;
    }

    /**
     * 拦截批量修改详情方法
     *
     * @param point        切入点
     * @param sysBatchEdit 修改详情注解
     * @return Object
     */
    @Around("@annotation(sysBatchEdit)")
    @SneakyThrows
    public Object aroundBatch(ProceedingJoinPoint point, SysBatchEdit sysBatchEdit) {
        log.info("----------进入批量操作修改记录切面-----------");
        // 先从参数中获取idList
        List<?> idList = (List<?>) point.getArgs()[0];
        SecurityUserInfo user = SecurityUtil.getUser();
        var serviceBean = SpringUtil.getBean(sysBatchEdit.beanClass());
        List<EditBase> oldList = ReflectUtil.invoke(serviceBean, sysBatchEdit.method(), idList);
        if (CollUtil.isEmpty(oldList)) {
            throw new ServiceException(AdminErrorCode.E16675);
        }
        Object result = point.proceed();
        if (result instanceof BaseResult<?> proceed && (!proceed.isSuccess())) {
            return proceed;
        }
        Locale locale = UserLocaleContextHolder.getLocale();
        //执行插入
        threadPoolTaskExecutor.execute(() -> {
            Object obj = point.getArgs()[1];
            try {
                UserLocaleContextHolder.setLocale(locale);
                sysEditRecordService.insertList(oldList, obj, sysBatchEdit, user);
            } finally {
                UserLocaleContextHolder.clear();
            }
        });
        return result;
    }

}
