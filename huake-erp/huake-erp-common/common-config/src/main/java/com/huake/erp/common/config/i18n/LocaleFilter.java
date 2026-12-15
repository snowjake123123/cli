package com.huake.erp.common.config.i18n;

import com.huake.erp.model.base.constants.CommonConstants;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Locale;


/**
 * 国际化过滤器
 * 从请求头中获取 X-User-Lang 语言参数，设置到 ThreadLocal 中
 *
 * @author xiaokang
 * @since 2025-09-19
 */
@Slf4j
@Component
public class LocaleFilter extends OncePerRequestFilter {


    @Override
    protected void doFilterInternal(HttpServletRequest req,
                                    HttpServletResponse res,
                                    FilterChain chain) throws IOException, javax.servlet.ServletException {

        try {
            String headerLang = req.getHeader(CommonConstants.X_LANGUAGE);
            if (headerLang != null) {
                UserLocaleContextHolder.setLocale(Locale.forLanguageTag(headerLang));
//                log.info("LocaleFilter设置语言为: {}， 线程id：{}", headerLang, Thread.currentThread().getId());
            }
            chain.doFilter(req, res);
        } finally {
//            log.info("清除语言， 线程id：{}", Thread.currentThread().getId());
            UserLocaleContextHolder.clear();
        }
    }

}
