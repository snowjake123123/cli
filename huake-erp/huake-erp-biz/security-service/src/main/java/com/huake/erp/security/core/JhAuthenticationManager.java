package com.huake.erp.security.core;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.ProviderManager;

import java.util.List;

/**
 * 通过AuthenticationProviders列表迭代身份验证请求。
 * 通常依次尝试AuthenticationProviders，直到其中一个提供非空响应。非空响应表示提供者有权决定身份验证请求，
 * 并且不会尝试其他提供者。如果后续提供者成功地对请求进行身份验证，则忽略先前的身份验证异常，并使用成功的身份验证。
 *
 * @author Liuzy
 * @since 2023-06-27
 */
public class JhAuthenticationManager extends ProviderManager {

    private List<AuthenticationProvider> providers;

    public JhAuthenticationManager(List<AuthenticationProvider> providers) {
        super(providers);
        this.providers = providers;
    }

    @Override
    public List<AuthenticationProvider> getProviders() {
        return providers;
    }

    public void setProviders(List<AuthenticationProvider> providers) {
        this.providers = providers;
    }


}
