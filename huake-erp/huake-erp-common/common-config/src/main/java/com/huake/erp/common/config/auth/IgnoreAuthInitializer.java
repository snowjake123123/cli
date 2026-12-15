package com.huake.erp.common.config.auth;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.core.Ordered;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * IgnoreAuth注解初始化器
 * 在Spring容器启动完成后自动扫描@IgnoreAuth注解并初始化忽略路径
 *
 * @author xiaokang
 * @since 2025-01-15
 */
@Slf4j
@Component
public class IgnoreAuthInitializer implements ApplicationContextAware, ApplicationListener<ContextRefreshedEvent>, Ordered {

    @Autowired
    private IgnoreAuthPath ignoreAuthPath;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        log.debug("IgnoreAuthInitializer 获取到 ApplicationContext");
    }

    @Override
    @Async
    public void onApplicationEvent(ContextRefreshedEvent event) {
        // 只在根容器启动完成时执行，避免重复执行
        if (event.getApplicationContext().getParent() == null) {
            log.info("Spring容器启动完成，开始初始化IgnoreAuth路径...");
            initializeIgnoreAuthPaths();
        }
    }

    /**
     * 初始化忽略认证路径
     */
    private void initializeIgnoreAuthPaths() {
        try {
            long startTime = System.currentTimeMillis();

            // 触发路径收集
            ignoreAuthPath.collectAllIgnorePaths();

            long endTime = System.currentTimeMillis();

            log.info("IgnoreAuth路径初始化完成，耗时: {}ms", endTime - startTime);
            log.info("路径统计: {}", ignoreAuthPath.getStatistics());

            // 打印所有忽略路径（调试用）
            if (log.isDebugEnabled()) {
                log.debug("所有忽略认证路径: {}", ignoreAuthPath.getAllIgnorePaths());
            }

        } catch (Exception e) {
            log.error("初始化IgnoreAuth路径时发生错误", e);
        }
    }

    @Override
    public int getOrder() {
        // 设置较低的优先级，确保在其他组件初始化后执行
        return Ordered.LOWEST_PRECEDENCE - 100;
    }
}
