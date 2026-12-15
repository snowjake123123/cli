package com.huake.erp.common.config.i18n;

import com.huake.erp.model.base.msg.ErrorCodeChecker;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.ReloadableResourceBundleMessageSource;
import org.springframework.web.servlet.LocaleResolver;

import java.io.IOException;


/**
 * 国际化配置
 *
 * @author xiaokang
 * @since 2025-09-19
 */
@Configuration
public class I18nConfig {

    @Bean
    public MessageSource messageSource() throws IOException {
        ReloadableResourceBundleMessageSource messageSource = new I18nMessageSource();
        // 与启动检查使用同一资源清单，避免新增错误码文件后遗漏加载。
        messageSource.setBasenames(ErrorCodeChecker.messageBasenames().stream()
                .map(name -> "classpath:" + name).toArray(String[]::new));
        messageSource.addBasenames("classpath:i18n/business/crm", "classpath:i18n/business/sys",
                "classpath:i18n/date", "classpath:i18n/common", "classpath:i18n/bill_type", "classpath:i18n/field",
                "classpath:i18n/field_change_log",
                "classpath:i18n/enum", "classpath:i18n/contants", "classpath:i18n/holiday", "classpath:i18n/business/hr");
        messageSource.setDefaultEncoding("UTF-8");
        messageSource.setCacheSeconds(3600);
        // 关闭“回退到系统默认语言”。本项目的资源文件默认文件即中文，若开启该回退，
        // 中文请求的候选顺序会变成 [xxx_zh, xxx_{系统语言}, xxx]，在系统语言为 en 的容器中
        // （如未设置 LANG 的 jdk 镜像）会先命中 xxx_en，导致中文界面出现英文文案。
        // 关闭后中文请求的候选顺序固定为 [xxx_zh, xxx]，未命中时直接回退到中文默认文件。
        messageSource.setFallbackToSystemLocale(false);
        return messageSource;
    }

    @Bean
    public LocaleResolver localeResolver() {
        return new UserLocaleResolver();
    }
}

