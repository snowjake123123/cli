package com.huake.erp.common.config.agent.desens;

import com.huake.erp.model.base.agent.desens.AgentDesensSwitch;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Configuration;

/**
 * Agent/CLI 返回数据脱敏配置桥接（GGXM-7458）。
 *
 * <p>脱敏默认开启且独立于风控开关 {@code agent.risk.enabled}：即使风控接入关闭，
 * CLI 出口脱敏与写回占位防护仍生效。配置项 {@code agent.desens.enabled=false} 可应急关闭。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
@Configuration
@ConditionalOnClass(name = "org.springframework.web.servlet.config.annotation.WebMvcConfigurer")
public class AgentDesensConfig {

    /**
     * 构造时将配置中心开关同步到底层静态开关。
     *
     * @param enabled 是否启用 Agent 出口脱敏，默认 true
     */
    public AgentDesensConfig(@Value("${agent.desens.enabled:true}") boolean enabled) {
        AgentDesensSwitch.setEnabled(enabled);
    }
}
