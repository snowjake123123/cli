package com.huake.erp.i18n.convert;

import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.Map;

/**
 * 国际化数据转换
 *
 * @author heyangyang
 * @since 2025-09-25
 */

@Component
public class NamedParamMessageSource {

    private final MessageSource messageSource;


    // 注入Spring的MessageSource（已配置国际化）
    public NamedParamMessageSource(MessageSource messageSource) {
        this.messageSource = messageSource;
    }


    /**
     * 解析带命名参数的国际化消息
     *
     * @param code   国际化键（如followed_up_reason.type1）
     * @param params 命名参数Map（如{status: "未成交客户", days: 45}）
     * @param locale 语言环境
     * @return 解析后的消息
     */
    public String getMessage(String code, Map<String, Object> params, Locale locale) {
        // 1. 获取原始模板（如"{status}，{days}天无跟进"）
        String template = messageSource.getMessage(code, null, locale);

        // 2. 替换命名参数为MessageFormat的位置参数（{0}、{1}）
        // 例如将"{status}，{days}天无跟进"转为"{0}，{1}天无跟进"
        String[] paramNames = params.keySet().toArray(new String[0]);
        String formattedTemplate = template;
        for (int i = 0; i < paramNames.length; i++) {
            formattedTemplate = formattedTemplate.replace("{" + paramNames[i] + "}", "{" + i + "}");
        }

        // 3. 按顺序提取参数值，用MessageFormat格式化
        Object[] paramValues = new Object[paramNames.length];
        for (int i = 0; i < paramNames.length; i++) {
            paramValues[i] = params.get(paramNames[i]);
        }
        return MessageFormat.format(formattedTemplate, paramValues);
    }

}
