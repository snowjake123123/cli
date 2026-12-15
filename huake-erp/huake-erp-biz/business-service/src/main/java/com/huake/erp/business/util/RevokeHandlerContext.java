package com.huake.erp.business.util;

import com.huake.erp.business.service.cancel.IOrderRevokeService;
import com.huake.erp.common.annotation.RevokeHandler;
import com.huake.erp.model.base.enums.BizSourceBillTypeEnum;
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
 * 订单撤回处理器上下文
 * <p>
 * 启动时扫描所有带 {@link RevokeHandler} 注解的 Bean，
 * 建立单据类型到处理器的映射，通过 {@link #getRevokeHandler(Integer)} 按单据类型获取处理器。
 * <p>
 * 参考 {@link com.huake.erp.business.util.ServiceTemplateContext} 的实现模式。
 *
 * @author heyangyang
 * @since 2025-06-25
 */
@Component
public class RevokeHandlerContext implements ApplicationContextAware {

    @Resource
    private ApplicationContext applicationContext;

    /**
     * 撤回处理器映射：单据类型 -> 处理器类
     */
    private static final Map<Integer, Class<?>> REVOKE_MAP = new HashMap<>();

    /**
     * 根据单据类型获取撤回处理器
     *
     * @param billType 单据类型
     * @return 撤回处理器，未找到时返回 null
     */
    public IOrderRevokeService getRevokeHandler(Integer billType) {
        Class<?> clazz = REVOKE_MAP.get(billType);
        if (clazz == null) {
            return null;
        }
        return (IOrderRevokeService) this.applicationContext.getBean(clazz);
    }

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
        // 遍历带有 RevokeHandler 注解的类
        Map<String, Object> beans = applicationContext.getBeansWithAnnotation(RevokeHandler.class);

        for (Object bean : beans.values()) {
            Class<?> clazz = bean.getClass();
            RevokeHandler annotation = clazz.getAnnotation(RevokeHandler.class);

            // 单个单据类型
            BizSourceBillTypeEnum billTypeEnum = annotation.billType();
            // 多个单据类型
            List<BizSourceBillTypeEnum> billTypeEnums = Arrays.stream(annotation.billTypes()).collect(Collectors.toList());
            // 单个单据类型处理
            if (!Objects.equals(billTypeEnum, BizSourceBillTypeEnum.NONE)) {
                billTypeEnums.add(billTypeEnum);
            }

            // 注册所有实现了 IOrderRevokeHandler 的处理器
            for (BizSourceBillTypeEnum typeEnum : billTypeEnums) {
                if (IOrderRevokeService.class.isAssignableFrom(clazz)) {
                    REVOKE_MAP.put(typeEnum.getValue(), clazz);
                }
            }
        }
    }
}
