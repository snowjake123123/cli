package com.huake.erp.common.config.mq;

import cn.hutool.core.collection.CollUtil;
import com.huake.erp.common.mq.interceptor.HuakeMessageInterceptor;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.user.constant.UserConstants;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.java.hook.MessageInterceptor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 用户上下文消息属性拦截器
 * 从消息属性中恢复用户上下文信息
 *
 * @author 杨海生
 * @since 2025-7-31
 */
@Slf4j
@Component
@ConditionalOnClass(MessageInterceptor.class)
@ConditionalOnProperty(name = "erp.mq.user.context.enabled", havingValue = "true", matchIfMissing = true)
public class UserContextMessagePropertyInterceptor implements HuakeMessageInterceptor {

    @Override
    public void beforeConsumeProperties(List<Map<String, String>> messageProperties) {
        if (messageProperties == null || messageProperties.isEmpty()) {
            return;
        }

        try {
            // 收集所有唯一的token
            Set<String> uniqueTokens = new HashSet<>();
            for (Map<String, String> properties : messageProperties) {
                if (properties == null || properties.isEmpty()) {
                    continue;
                }

                String token = properties.get(UserConstants.MESSAGE_TOKEN_PROPERTY);
                if (token != null && !token.isEmpty()) {
                    uniqueTokens.add(token);
                }
            }

            if (uniqueTokens.isEmpty()) {
                log.debug("所有消息中均未包含token信息，跳过用户信息预加载");
                return;
            }

            if (CollUtil.size(uniqueTokens) > 1) {
                log.warn("一次消费中token的数量超过了1个，tokens：{}", uniqueTokens);
                return;
            }

            SecurityUtil.setUser(uniqueTokens.iterator().next());

        } catch (Exception e) {
            log.warn("预加载用户信息失败", e);
        }
    }


    @Override
    public int getOrder() {
        return 100; // 较低优先级，让其他拦截器先处理
    }
}
