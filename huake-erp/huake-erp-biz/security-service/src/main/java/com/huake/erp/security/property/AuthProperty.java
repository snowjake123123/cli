package com.huake.erp.security.property;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * 跨域单点登录域名
 *
 * @author wangkai
 * @since 2026-01-23
 */
@Data
@Configuration
public class AuthProperty {

    @Value("${auth_domain}")
    private String authDomain;

}
