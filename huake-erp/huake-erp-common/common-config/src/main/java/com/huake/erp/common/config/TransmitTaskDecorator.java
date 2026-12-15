package com.huake.erp.common.config;

import cn.hutool.core.text.CharSequenceUtil;
import com.huake.erp.common.tools.util.HuakeTokenUtil;
import com.huake.erp.common.tools.util.ThreadTokenStoreStrategy;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskDecorator;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;

/**
 * 使用线程池的情况下负责上线文数据传递的装配器模式
 *
 * @author Liuzy
 * @since 2023-09-13
 */
@Slf4j
public class TransmitTaskDecorator implements TaskDecorator {

    /**
     * 执行线的装配器
     *
     * @param runnable the original {@code Runnable}
     * @return Runnable
     */
    @Override
    public Runnable decorate(@NonNull Runnable runnable) {
        try {
            String token = getCurrentThreadToken();
            return () -> {
                ThreadTokenStoreStrategy instance = ThreadTokenStoreStrategy.getInstance();
                try {
                    if (CharSequenceUtil.isNotBlank(token)) {
                        instance.setCurrentRequest(token);
                    }
                    runnable.run();
                } finally {
                    if (CharSequenceUtil.isNotBlank(token)) {
                        instance.clearContext();
                    }
                }
            };
        } catch (Exception e) {
            // 装配失败时降级为原样执行，不阻断任务提交
            log.error("线程池任务上下文传递装配异常，降级为原样执行", e);
            return runnable;
        }
    }

    private String getCurrentThreadToken() {
        try {
            HttpServletRequest request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
            return HuakeTokenUtil.getToken(request);
        } catch (Exception e) {
            return null;
        }
    }
}
