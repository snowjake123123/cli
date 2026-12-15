package com.huake.erp.common.config.agent.risk;

import com.huake.erp.model.base.constants.AgentCons;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Agent CLI 风控接入装配（GGXM-7458）。
 *
 * <p>默认关闭（{@code agent.risk.enabled=false}）。开启后注册：</p>
 * <ul>
 *   <li>{@link AgentRiskFrequencyInterceptor}：{@code /agent/**} 员工级频率冷却与用户锁；</li>
 *   <li>{@link AgentRiskMeterAspect}：{@code @AgentRiskMeter} 详情/列表档案计量切面。</li>
 * </ul>
 *
 * <p>不影响网页端既有风控过滤器；未标注 {@code @AgentRiskMeter} 的接口不做档案计量。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
@Configuration
@ConditionalOnClass(WebMvcConfigurer.class)
@ConditionalOnProperty(prefix = "agent.risk", name = "enabled", havingValue = "true")
public class AgentRiskWebConfig implements WebMvcConfigurer {

    /** jh-risk 地址：agent.risk.base-url 优先，回退既有 jh-risk.base-url，再由客户端兜底 k8s 内网 */
    @Value("${agent.risk.base-url:${jh-risk.base-url:}}")
    private String baseUrl;

    /** 调用超时毫秒（连接/读取分别计时） */
    @Value("${agent.risk.timeout-ms:800}")
    private int timeoutMs;

    /** 服务间共享密钥：优先 agent.risk.inner-secret，回退 risk.inner.secret */
    @Value("${agent.risk.inner-secret:${risk.inner.secret:}}")
    private String innerSecret;

    /** 风控异常/身份缺失时是否 fail-closed 拒绝敏感请求，默认开启 */
    @Value("${agent.risk.fail-closed:true}")
    private boolean failClosed;

    @Bean
    public AgentRiskMeterClient agentRiskMeterClient() {
        return new AgentRiskMeterClient(baseUrl, timeoutMs, innerSecret);
    }

    @Bean
    public AgentRiskMeterAspect agentRiskMeterAspect(AgentRiskMeterClient client) {
        return new AgentRiskMeterAspect(client, failClosed);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new AgentRiskFrequencyInterceptor(agentRiskMeterClient(), failClosed))
                .addPathPatterns(AgentCons.AGENT_ROOT + "/**")
                .order(0);
    }
}
