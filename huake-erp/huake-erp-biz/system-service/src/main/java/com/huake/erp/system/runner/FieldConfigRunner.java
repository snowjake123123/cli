package com.huake.erp.system.runner;

import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.system.util.FieldConfigChecker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 错误码重复启动检查器
 *
 * @author xiaokang
 * @since 2024-07-15
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class FieldConfigRunner implements BeanPostProcessor {

    private boolean scan = false;

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) {
        if (!scan) {
            try {
                FieldConfigChecker.checkFieldCoverage();
            } catch (Exception e) {
                throw new ServiceException(e);
            }
            scan = true;
        }
        return bean;
    }

}
