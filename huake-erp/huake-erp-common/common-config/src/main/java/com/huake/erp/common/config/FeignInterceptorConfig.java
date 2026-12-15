package com.huake.erp.common.config;

import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.annotation.IgnoreAuth;
import com.huake.erp.model.base.constants.CommonConstants;
import com.huake.erp.model.base.constants.SecurityCons;
import com.huake.erp.model.base.enums.ClientTypeEnum;
import com.huake.erp.model.base.msg.MSAErrorCode;
import com.huake.erp.model.base.vo.SecurityCurrentUser;
import com.huake.erp.security.model.SecurityUserInfo;
import feign.MethodMetadata;
import feign.RequestInterceptor;
import feign.RequestTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Feign请求拦截器配置
 * 用于在微服务间调用时传递认证信息
 *
 * @author 杨海生
 * @since 2025-08-12
 */
@Slf4j
@Configuration
@ConditionalOnClass(RequestInterceptor.class)
public class FeignInterceptorConfig {

    private static final String GATEWAY_TOKEN_HEADER = "X-Token";

    @Value("${huake.wms.service-name:jh-wms-biz}")
    private String wmsServiceName;

    /**
     * 判断当前请求是否允许通过
     *
     * @param template 请求模板
     * @return 是否允许通过
     */
    private static boolean ignoreInterceptor(RequestTemplate template) {
        // 先判断方法是否有 IgnoreAuth 如果有直接放行
        MethodMetadata metadata = template.methodMetadata();
        if (metadata != null) {
            // 取 DeclaringClass 和 Method
            try {
                Class<?> targetType = metadata.targetType();
                String methodName = metadata.method().getName();
                Class<?>[] paramTypes = metadata.method().getParameterTypes();
                Method method = targetType.getMethod(methodName, paramTypes);

                // 如果方法或类上有 @IgnoreAuth，直接放行
                if (method.isAnnotationPresent(IgnoreAuth.class) || targetType.isAnnotationPresent(IgnoreAuth.class)) {
                    return true;
                }
            } catch (Exception e) {
                log.warn("Feign拦截器检查 IgnoreAuth 注解失败: {}", e.getMessage());
            }
        }
        return false;
    }

    /**
     * 传递当前用户、组织及租户信息；调用WMS时使用内部服务凭证。
     *
     * @return Feign请求拦截器
     */
    @Bean
    public RequestInterceptor requestInterceptor() {
        return template -> {
            HttpServletRequest request = null;
            try {
                request = ((ServletRequestAttributes) (RequestContextHolder.currentRequestAttributes())).getRequest();
                template.header(CommonConstants.MENU_KEY, request.getHeader(CommonConstants.MENU_KEY));
            } catch (IllegalStateException e) {

            }
            // 标记当前请求为Feign请求
            template.header(SecurityCons.FEIGN_REQUEST, SecurityCons.FEIGN_REQUEST_VALUE);
            template.header(CommonConstants.CLIENT_TYPE, ClientTypeEnum.feign.name());
//            Map<String, String> headers = ServletUtil.getHeaderMap(request);
            // 填充到 Feign 请求中
//            headers.forEach((name, value) -> {
//                if (name.equalsIgnoreCase(SecurityCons.FEIGN_REQUEST)) {
//                    template.header(name, value);
//                }
//            });
            String url = template.request().url();
            SecurityUserInfo user = null;
            try {
                user = SecurityUtil.getUser();
            } catch (Exception e) {
                log.debug("Feign拦截器传递认证信息失败 uri = {}", url);
            }
            // 当前 HTTP 请求凭证代表本次调用，必须优先于可能已过期的用户上下文凭证。
            String accessToken = resolveRequestAccessToken(request);
            if (StrUtil.isBlank(accessToken) && user != null) {
                accessToken = user.getAccessToken();
            }
            if (user == null && request != null
                    && StrUtil.isNotBlank(request.getHeader(SecurityCons.AUTHORIZATION))) {
                try {
                    // 当前请求凭证有效但线程上下文缺失时，重新从请求凭证加载用户信息。
                    user = SecurityUtil.getUser(request);
                } catch (Exception exception) {
                    log.debug("Feign拦截器根据当前请求凭证加载用户信息失败 uri = {}", url);
                }
            }
            boolean wmsRequest = template.feignTarget() != null
                    && wmsServiceName.equals(template.feignTarget().name());
            // 将当前用户、组织及租户信息放入请求头传给WMS，调用时使用内部服务凭证，不再转发用户Token。
            if (wmsRequest) {
                template.removeHeader(SecurityCons.AUTHORIZATION);
                template.removeHeader(GATEWAY_TOKEN_HEADER);
                accessToken = null;
                String language = request == null ? null : request.getHeader(CommonConstants.X_LANGUAGE);
                if (StrUtil.isBlank(language) && user != null) {
                    language = user.getLang();
                }
                if (StrUtil.isNotBlank(language)) {
                    template.header(CommonConstants.X_LANGUAGE, language);
                }
            }
            // 上下文用户无访问凭证说明是后台任务按单据构造的业务身份（如 Saga 恢复按
            // 单据登记人构造），此时不得借用当前请求的登录凭证调用下游：登录凭证属于
            // 另一个组织/租户时会覆盖单据身份，下游按组织校验（如 WMS validateOrg）
            // 必然拒绝跨组织单据。必须清空凭证，走内部服务凭证 + SecurityCurrentUser 头。
            if (user != null && StrUtil.isBlank(user.getAccessToken())
                    && StrUtil.isNotBlank(accessToken)) {
                accessToken = null;
            }

            if (CharSequenceUtil.isBlank(accessToken)) {
                if (!wmsRequest && ignoreInterceptor(template)) {
                    return;
                }
                if (user == null) {
                    log.error("Feign拦截器传递认证信息失败，缺少有效访问凭证 uri = {}", url);
                    throw new ServiceException(MSAErrorCode.FEIGN_INTERCEPTOR_USER_EMPTY);
                }
                // 调用WMS或后台任务没有在线用户Token时，使用内部服务凭证；当前用户、组织及租户信息由下方请求头传递。
                applyInternalServiceToken(template);
            } else {
                // 确保 token 包含 Bearer 前缀，禁止使用失效的硬编码占位凭证。
                if (!accessToken.regionMatches(true, 0, SecurityCons.TOKEN_PREFIX, 0,
                        SecurityCons.TOKEN_PREFIX.length())) {
                    accessToken = SecurityCons.TOKEN_PREFIX + accessToken;
                }
                template.header(SecurityCons.AUTHORIZATION, accessToken);
            }

            // 获取当前用户信息并进行详细的异常处理
            try {
                SecurityCurrentUser currentUser = user.getCurrentUser();
                if (currentUser != null) {
                    String userJson = JSONObject.toJSONString(currentUser);
                    if (CharSequenceUtil.isNotBlank(userJson)) {
                        String encodedUser = Base64.getEncoder().encodeToString(userJson.getBytes(StandardCharsets.UTF_8));
                        template.header(SecurityCons.SECURITY_CURRENT_USER, encodedUser);
                        log.debug("Feign拦截器传递认证信息成功，用户ID: {}", currentUser.getUserId());
                    } else {
                        log.error("Feign拦截器传递认证信息失败，用户信息JSON序列化为空");
                    }
                } else {
                    log.error("Feign拦截器传递认证信息失败，getCurrentUser()返回null");
                }
            } catch (Exception userException) {
                log.error("Feign拦截器获取当前用户信息失败", userException);
            }
        };
    }

    /**
     * 读取当前请求的访问凭证。
     *
     * @param request 当前 HTTP 请求
     * @return 带或不带 Bearer 前缀的访问凭证；不存在时返回 null
     */
    private String resolveRequestAccessToken(HttpServletRequest request) {
        if (request == null) {
            return null;
        }
        String authorization = request.getHeader(SecurityCons.AUTHORIZATION);
        if (StrUtil.isNotBlank(authorization)) {
            return authorization;
        }
        String gatewayToken = request.getHeader(GATEWAY_TOKEN_HEADER);
        if (StrUtil.isNotBlank(gatewayToken)) {
            return gatewayToken;
        }
        return null;
    }

    /**
     * 附加内置内部服务凭证头。
     *
     * <p>该头对 ERP 服务是惰性的（服务间仍按 {@code Feign-Request} +
     * {@code SecurityCurrentUser} 头模式认证），由 WMS 令牌校验器消费并按
     * 用户上下文头建立租户、组织和操作人。</p>
     *
     * @param template 请求模板
     */
    private void applyInternalServiceToken(RequestTemplate template) {
        template.header(SecurityCons.INTERNAL_SERVICE_AUTH, SecurityCons.INTERNAL_SERVICE_TOKEN);
    }
}
