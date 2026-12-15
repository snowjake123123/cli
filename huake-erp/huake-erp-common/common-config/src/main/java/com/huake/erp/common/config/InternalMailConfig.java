package com.huake.erp.common.config;

import cn.hutool.core.util.StrUtil;
import com.huake.erp.common.tools.crypto.HuakePasswordEncoder;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author lwk
 * @date 2025/09/26
 * @description 对内邮件配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "mail.notify.internal")
public class InternalMailConfig {
    private static final String PLACEHOLDER_PREFIX = "\\{\\{([a-zA-Z0-9_.]+)\\}\\}";
    public static final String CRM_CUSTOMER_CODE = "CRM_CUSTOMER_CODE";
    public static final String OPERATION = "OPERATION";
    public static final String EXCEPTION = "EXCEPTION";

    private Integer failCount;
    private Integer interval;
    private Boolean auth;
    private String account;
    private String password;
    private String host;
    private Integer port;
    private Boolean useSsl;
    private String sslType;
    private String from;
    private String[] to;
    private String subject;
    private String replayTo;
    private String content;

    public String decodePassword(HuakePasswordEncoder passwordEncoder) {
        if (StrUtil.isBlank(password)) {
            return password;
        }
        return passwordEncoder.decode(password);
    }

    public String convertContent(List<String> crmCustomerCodes, String operation, Exception e) {
        Map<String, String> dataMap = new HashMap<>();
        dataMap.put(CRM_CUSTOMER_CODE, String.join(", ", crmCustomerCodes));
        dataMap.put(OPERATION, operation);
        dataMap.put(EXCEPTION, e.getMessage());
        Pattern pattern = Pattern.compile(PLACEHOLDER_PREFIX);
        Matcher matcher = pattern.matcher(content);

        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String placeholder = matcher.group(1);
            String replacement = dataMap.get(placeholder);

            if (StrUtil.isEmpty(replacement)) {
                matcher.appendReplacement(sb, "");
            } else {
                matcher.appendReplacement(sb, replacement);
            }
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}
