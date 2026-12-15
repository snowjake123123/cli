package com.huake.erp.security.property;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * huake epr security 配置类
 *
 * @author Liuzy
 * @since 2023-06-30
 */
@ConfigurationProperties(prefix = "huake.security")
@EnableConfigurationProperties
@Component
@Getter
@Setter
public class HuakeRedisProperties {
    // 登录无操作过期时间
    private Long accessTokenTimeToLive;
    // 是否开启重复登录强制下线
    private Boolean isOpenDuplicateLoginWarning;
    // 重复登录警告时间
    private Long duplicateLoginWarningTimeToLive;
}
