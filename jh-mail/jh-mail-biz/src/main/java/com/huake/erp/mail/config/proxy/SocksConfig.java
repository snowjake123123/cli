package com.huake.erp.mail.config.proxy;

import lombok.Data;

/**
 * SOCKS 代理配置。
 *
 * @author 杨海生
 * @since 2025年11月14日
 */
@Data
public class SocksConfig {
    /**
     * SOCKS 代理主机
     */
    private String host;
    /**
     * SOCKS 代理端口
     */
    private int port;
    /**
     * SOCKS 认证用户名（可选）
     */
    private String username;
    /**
     * SOCKS 认证密码（可选）
     */
    private String password;
}
