package com.huake.erp.security.aspect;


import cn.hutool.core.text.CharSequenceUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.huake.erp.common.redis.util.RedissonUtil;
import com.huake.erp.common.tools.exception.ServiceException;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.msg.AdminErrorCode;
import com.huake.erp.security.model.SimpleUserInfo;
import com.huake.erp.user.service.SysRepeatedLimitApiService;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.concurrent.TimeUnit;

import static com.huake.erp.model.base.constants.SecurityCons.MESSAGE_POLLING_REQUEST_MATCHER;


/**
 * 防重复提交切面
 *
 * @author qindaorong
 * @since 2024-04-13
 */
@Aspect
@Component
@Slf4j
public class SubmitLimitAspect {

    @Resource
    private SysRepeatedLimitApiService repeatedLimitApiService;

    /**
     * 拦截切面配置
     */
    @Pointcut("execution(* com.huake.erp.*.controller.*.*(..))")
    public void init() {
    }


    @Around("init()")
    public Object before(ProceedingJoinPoint point) throws Throwable {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        assert attributes != null;
        HttpServletRequest request = attributes.getRequest();
        Object[] args = point.getArgs();
        if (MESSAGE_POLLING_REQUEST_MATCHER.matches(request)) {
            // 消息轮询接口 直接放行
            return point.proceed(args);
        }
        // 接口请求地址 包含了项目根路径 ps: /api/message/polling
        String uri = request.getRequestURI();
        // 项目根路径
        String contentPath = SpringUtil.getProperty("server.servlet.context-path");
        if (CharSequenceUtil.isNotBlank(contentPath)) {
            uri = uri.replace(contentPath, "");
        }
        //判断是否需要拦截，从request中获得参数，uri
        if (Boolean.FALSE.equals(repeatedLimitApiService.containsUrl(uri))) {
            //不需要拦截的url直接通过
            return point.proceed(args);
        }

        SimpleUserInfo user = SecurityUtil.getSimpleUser();
        // 构造请求级分布式锁，避免请求执行超过5秒后锁提前失效。
        String key = this.createApiKey(user, uri);
        log.info("request key = {} timestamp = {}", key, System.currentTimeMillis());
        // 检查在过期时间内是否有过提交。如果没有则加锁放行，存在则直接返回重复提交。
        boolean tryLock = RedissonUtil.tryLock(key, 1, TimeUnit.SECONDS);
        if (tryLock) {
            try {
                return point.proceed(args);
            } finally {
                RedissonUtil.unlock(key);
            }
        }
        log.error("操作频率过快 uri = {} key = {}", uri, key);
        throw new ServiceException(AdminErrorCode.OPERATION_FREQUENCY_IS_TOO_HIGH);
    }


    private String createApiKey(SimpleUserInfo user, String urlStr) {
        return user.getUserId().toString().concat(":" + urlStr);
    }

}
