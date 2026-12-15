package com.huake.erp.security.config;

import com.huake.erp.common.config.agent.AgentRateLimiter;
import com.huake.erp.common.config.i18n.LocaleFilter;
import com.huake.erp.common.config.FeignAuthenticationFilter;
import com.huake.erp.common.config.auth.IgnoreAuthPath;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import com.huake.erp.security.core.CustomRolePermission;
import com.huake.erp.security.core.JhAccessDecisionManager;
import com.huake.erp.security.core.JhAuthenticationManager;
import com.huake.erp.security.core.JhAuthenticationProvider;
import com.huake.erp.security.core.JhPermissionEvaluator;
import com.huake.erp.security.entrypoint.HuakeTokenEntryPoint;
import com.huake.erp.security.agent.AgentAuthenticationFilter;
import com.huake.erp.security.agent.AgentTokenService;
import com.huake.erp.security.filter.HuakeFilterSecurityInterceptor;
import com.huake.erp.security.filter.HuakeSecurityMetadataSourceFilter;
import com.huake.erp.security.filter.LoggingFilter;
import com.huake.erp.security.filter.LoginFilter;
import com.huake.erp.security.filter.LoginThrottleFilter;
import com.huake.erp.security.filter.SwitchUserFilter;
import com.huake.erp.security.handler.AuthFailureHandler;
import com.huake.erp.security.handler.HuakeAccessDeniedHandler;
import com.huake.erp.security.handler.HuakeLogoutSuccessHandler;
import com.huake.erp.security.handler.SuccessHandler;
import com.huake.erp.security.property.HuakeRedisProperties;
import com.huake.erp.security.property.SecurityProperty;
import com.huake.erp.security.service.LoginAttemptService;
import com.huake.erp.security.service.LoginCaptchaService;
import com.huake.erp.security.service.SecurityResourceService;
import com.huake.erp.security.service.SecurityUserInfoService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.security.SecurityProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.expression.DefaultWebSecurityExpressionHandler;
import org.springframework.security.web.access.intercept.FilterSecurityInterceptor;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.preauth.AbstractPreAuthenticatedProcessingFilter;
import org.springframework.security.web.header.HeaderWriterFilter;
import org.springframework.web.filter.CorsFilter;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * The type Security configurer.
 *
 * @author Liuzy
 * @since 2023-05-16
 */
@Slf4j
@Configuration
@EnableWebSecurity
public class SecurityConfigurer {
    private final List<AuthenticationProvider> providers = new ArrayList<>(2);
    private final LoggingFilter loggingFilter = new LoggingFilter();
    @Resource
    private SecurityProperty property;
    @Resource
    private SecurityUserInfoService securityUserInfoService;
    @Resource
    private AuthFailureHandler failureHandler;
    @Resource
    private SecurityResourceService resourceService;
    @Resource
    private SuccessHandler successHandler;
    @Resource
    private JhPermissionEvaluator jhPermissionEvaluator;
    @Resource
    private HuakeRedisProperties huakeRedisProperties;
    @Resource
    private IgnoreAuthPath ignoreAuthPath;
    @Resource
    private CorsFilter corsFilter;
    @Resource
    private AgentTokenService agentTokenService;
    @Resource
    private AgentRateLimiter agentRateLimiter;
    @Resource
    private MessageSource messageSource;
    /** AI Agent CLI 最低支持版本，低于该版本返回 87010 */
    @Value("${agent.cli.min-version:}")
    private String agentCliMinVersion;

    /**
     * Password encoder password encoder.
     *
     * @return the password encoder
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new HuakePasswordEncoder(property.getRsa().getPrivateKey(), property.getRsa().getPublicKey());
    }


    // 注册RPC认证过滤器
    @Bean
    public FeignAuthenticationFilter rpcAuthenticationFilter() {
        return new FeignAuthenticationFilter(SecurityCons.FEIGN_REQUEST, SecurityCons.FEIGN_REQUEST_VALUE, SecurityCons.SECURITY_CURRENT_USER, ignoreAuthPath);
    }

    /**
     * Web security customizer web security customizer.
     *
     * @return the web security customizer
     */
    @Bean
    @Order(2)
    public WebSecurityCustomizer webSecurityCustomizer() {
        List<String> ignorePaths = new ArrayList<>(ignoreAuthPath.getAllIgnorePaths());
        return web -> web.ignoring().antMatchers(ignorePaths.toArray(new String[0]));
    }

    /**
     * 登录防爆破前置过滤器（账号锁定 + 人机验证）注册为<b>容器级 Servlet Filter</b>。
     *
     * <p><b>为什么不能用 Security 链的 addFilterBefore：</b>{@code /login} 在
     * {@code web.ignoring()} 忽略列表中（{@code RequestUrlIgnoreConfig} 首条），
     * Security 过滤器链对登录请求整体跳过，链内注册的任何 Filter 都不会执行——
     * 线上曾出现"Redis 已锁定但拦截不生效"即此原因。主服务的登录认证本身也是靠
     * {@code UsernamePasswordAuthenticationFilter}（@Bean → 容器级 Filter）在链外完成的。</p>
     *
     * <p>order 取 {@code SecurityProperties.DEFAULT_FILTER_ORDER - 10}，确保在
     * Spring Security 过滤器链与 UPAF 之前执行；命中锁定/验证码时直接写响应并终止链路。</p>
     *
     * @param attemptService 账号失败计数与阶梯锁定
     * @param captchaService 登录人机验证码
     * @param messageSource  i18n 文案
     * @return 过滤器注册
     */
    @Bean
    public FilterRegistrationBean<LoginThrottleFilter> loginThrottleFilterRegistration(
            LoginAttemptService attemptService, LoginCaptchaService captchaService, MessageSource messageSource) {
        FilterRegistrationBean<LoginThrottleFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new LoginThrottleFilter(attemptService, captchaService, messageSource));
        registration.addUrlPatterns("/*");
        registration.setOrder(SecurityProperties.DEFAULT_FILTER_ORDER - 10);
        registration.setName("loginThrottleFilter");
        return registration;
    }

    /**
     * 自定义resource httpFilterChain
     *
     * @param http {@link HttpSecurity}
     * @return {@link SecurityFilterChain}
     * @throws Exception 构建过程中以如果有些bean 已存在会抛出Exception 异常
     */
    @Bean
    SecurityFilterChain resourceFilterChain(HttpSecurity http) throws Exception {
        SecurityContextHolder.setStrategyName("com.huake.erp.security.strategy.HuakeContextHolderStrategy");
        // 仅加入 Spring Security 过滤链，不声明为 Filter Bean，避免 Servlet 容器重复注册。
        LoginFilter loginFilter = new LoginFilter(failureHandler);
        AgentAuthenticationFilter agentAuthenticationFilter =
                new AgentAuthenticationFilter(agentTokenService, agentRateLimiter, messageSource, agentCliMinVersion);

        // 异常处理
        http.exceptionHandling()
                .authenticationEntryPoint(authenticationEntryPoint())
                .accessDeniedHandler(accessDeniedHandler());

        // 会话、缓存、CORS、CSRF
        http.cors().disable()
                .csrf().disable()
                .sessionManagement().disable()
                .requestCache().disable()
                .anonymous().disable();

        // 用户信息服务
        http.userDetailsService(securityUserInfoService);

        // 过滤器链
        http.addFilterBefore(rpcAuthenticationFilter(), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(loginFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(agentAuthenticationFilter, LoginFilter.class)
                .addFilterAfter(switchUserFilter(), LoginFilter.class)
                .addFilterBefore(corsFilter, HeaderWriterFilter.class)
                .addFilterBefore(loggingFilter, AbstractPreAuthenticatedProcessingFilter.class)
                .addFilterAt(huakeFilterSecurityInterceptor(), FilterSecurityInterceptor.class)
                .addFilter(usernamePasswordAuthenticationFilter());

        // 登出配置
        http.logout(c -> c
                .logoutUrl("/logout")
                .logoutSuccessHandler(new HuakeLogoutSuccessHandler())
        );

        // 授权配置
        http.authorizeRequests(authorize -> authorize
                        .expressionHandler(webSecurityExpressionHandler())
//                .antMatchers(ignoreAuthPathCollector.getAllIgnorePaths().toArray(new String[0])).permitAll()
                        .anyRequest().authenticated()
        );

        return http.build();
    }

    /**
     * Access denied handler huake access denied handler.
     *
     * @return the huake access denied handler
     */
    @Bean
    public HuakeAccessDeniedHandler accessDeniedHandler() {
        return new HuakeAccessDeniedHandler();
    }

    /**
     * Huake filter security interceptor huake filter security interceptor.
     *
     * @return the huake filter security interceptor
     */
    @Bean
    public HuakeFilterSecurityInterceptor huakeFilterSecurityInterceptor() {
        HuakeSecurityMetadataSourceFilter filter = new HuakeSecurityMetadataSourceFilter();
        filter.setResourceService(resourceService);
        filter.setUrlPermissionEnabled(property.isUrlPermissionEnabled());

        return new HuakeFilterSecurityInterceptor(filter, accessDecisionManager());
    }

    /**
     * Switch user filter switch user filter.
     *
     * @return the switch user filter
     */
    @Bean
    public SwitchUserFilter switchUserFilter() {
        return new SwitchUserFilter(securityUserInfoService, successHandler);
    }

    @Bean
    public LocaleFilter localeFilter() {
        return new LocaleFilter();
    }

    private DefaultWebSecurityExpressionHandler webSecurityExpressionHandler() {
        DefaultWebSecurityExpressionHandler handler = new DefaultWebSecurityExpressionHandler();
        handler.setPermissionEvaluator(jhPermissionEvaluator);
        return handler;
    }

    /**
     * Username password authentication filter username password authentication filter.
     *
     * @return the username password authentication filter
     */
    @Bean
    public UsernamePasswordAuthenticationFilter usernamePasswordAuthenticationFilter() {
        UsernamePasswordAuthenticationFilter filter = new UsernamePasswordAuthenticationFilter(authenticationManager());
        filter.setAuthenticationSuccessHandler(successHandler);
        filter.setAuthenticationFailureHandler(failureHandler);
        return filter;
    }

    private JhAccessDecisionManager accessDecisionManager() {
        CustomRolePermission permission = new CustomRolePermission();
        return new JhAccessDecisionManager(permission);
    }

    /**
     * Authentication manager
     *
     * @return the authentication manager
     */
    @Bean
    public AuthenticationManager authenticationManager() {
        JhAuthenticationProvider provider = huaKeDaoAuthenticationProvider();
        providers.add(provider);
        return new JhAuthenticationManager(providers);
    }

    /**
     * Hua ke dao authentication provider hua ke dao authentication provider.
     *
     * @return the hua ke dao authentication provider
     */
    @Bean
    public JhAuthenticationProvider huaKeDaoAuthenticationProvider() {
        JhAuthenticationProvider provider = new JhAuthenticationProvider(passwordEncoder());
        provider.setUserDetailsService(securityUserInfoService);
        provider.setTimeToLive(huakeRedisProperties.getAccessTokenTimeToLive());
        return provider;
    }

    /**
     * Authentication entry point huake token entry point.
     *
     * @return the huake token entry point
     */
    @Bean
    public HuakeTokenEntryPoint authenticationEntryPoint() {
        return new HuakeTokenEntryPoint();
    }

}
