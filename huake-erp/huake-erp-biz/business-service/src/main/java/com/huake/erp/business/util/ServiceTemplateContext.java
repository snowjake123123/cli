package com.huake.erp.business.util;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.huake.erp.common.annotation.PanoramaTemplateData;
import com.huake.erp.common.service.IOrderQueryService;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
import com.huake.erp.user.service.IPanoramaService;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 服务获取类
 *
 * @author heyangyang
 * @since 2025-09-05
 */

@Component
public class ServiceTemplateContext implements ApplicationContextAware {

    @Resource
    private ApplicationContext applicationContext;

    /**
     * 全景图列表
     */
    private static final Map<Integer, Class<?>> PANORAMA_MAP = new HashMap<>();

    /**
     * 查询服务列表
     */
    private static final Map<Integer, Class<?>> QUERY_MAP = new HashMap<>();

    /**
     * 公共查询的服务类
     */
    private static final Map<Integer, Class<?>> COMMMON_QUERY_MAP = new HashMap<>();

    /**
     * 获取业务数据源方法
     *
     * @param billType 单据类型
     * @return 数据源方法
     */
    public IPanoramaService getPanoramaService(Integer billType) {
        Class<?> clazz = PANORAMA_MAP.get(billType);
        if (clazz == null) {
            return null;
        }
        return (IPanoramaService) this.applicationContext.getBean(clazz);
    }

    /**
     * 获取存在性校验服务（不应为空）
     */
    public IOrderQueryService getOrderQueryService(Integer billType) {
        Class<?> clazz = QUERY_MAP.get(billType);
        if (clazz == null) {
            return null;
        }
        return (IOrderQueryService) applicationContext.getBean(clazz);
    }

    public ServiceImpl getCommonQueryService(Integer billType) {
        Class<?> clazz = COMMMON_QUERY_MAP.get(billType);
        if (clazz == null) {
            return null;
        }
        return (ServiceImpl) applicationContext.getBean(clazz);
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
        // 遍历带有PanoramaTemplateData注释的类
        Map<String, Object> beans = applicationContext.getBeansWithAnnotation(PanoramaTemplateData.class);

        for (Object bean : beans.values()) {
            Class<?> clazz = bean.getClass();
            PanoramaTemplateData annotation = clazz.getAnnotation(PanoramaTemplateData.class);

            // 单个单据类型数据
            BizSourceBillTypeEnum billTypeEnum = annotation.billType();
            // 多个单据类型处理
            List<BizSourceBillTypeEnum> billTypeEnums = Arrays.stream(annotation.billTypes()).collect(Collectors.toList());
            // 单个单据类型处理
            if (!Objects.equals(billTypeEnum, BizSourceBillTypeEnum.NONE)) {
                billTypeEnums.add(billTypeEnum);
            }

            for (BizSourceBillTypeEnum typeEnum : billTypeEnums) {
                // 【权限校验】只注册实现了 IPanoramaService 的
                if (IPanoramaService.class.isAssignableFrom(clazz)) {
                    PANORAMA_MAP.put(typeEnum.getValue(), clazz);
                }


                // 【存在性校验】要求所有带注解的类都应该实现 IOrderQueryService
                if (IOrderQueryService.class.isAssignableFrom(clazz)) {
                    QUERY_MAP.put(typeEnum.getValue(), clazz);
                }

                // 公共查询的服务类
                if (ServiceImpl.class.isAssignableFrom(clazz)) {
                    COMMMON_QUERY_MAP.put(typeEnum.getValue(), clazz);
                }
            }

        }
    }
}
