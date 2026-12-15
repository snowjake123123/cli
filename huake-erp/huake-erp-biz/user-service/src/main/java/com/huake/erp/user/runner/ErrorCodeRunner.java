package com.huake.erp.user.runner;

import cn.hutool.core.map.MapUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.model.base.msg.DuplicateErrorCodeScanner;
import com.huake.erp.model.base.msg.ErrorCodeChecker;
import com.huake.erp.model.base.response.ErrorCodeModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 错误码重复启动检查器
 *
 * @author xiaokang
 * @since 2024-07-15
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ErrorCodeRunner implements BeanPostProcessor {

    private boolean scan = false;

    @Override
    public Object postProcessBeforeInitialization(Object bean, String beanName) {
        if (!scan) {
            Map<Integer, List<ErrorCodeModel>> map = DuplicateErrorCodeScanner.scan();
            if (MapUtil.isNotEmpty(map)) {
                log.error("error code has duplicate! map:{}", map);
                throw new RuntimeException("error code has duplicate! server startup failed");
            }
            // 执行检查:检查错误码是否在配置文件中有存在
            try {
                ErrorCodeChecker.checkErrorCodeCoverage();
            } catch (Exception e) {
                throw new ServiceException(e);
            }
            scan = true;
        }
        return bean;
    }

}
