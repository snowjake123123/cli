package com.huake.erp.edm.marketing.lead.aggregation.service;

import cn.hutool.core.util.StrUtil;
import feign.FeignException;
import feign.RetryableException;
import org.springframework.stereotype.Service;

import java.net.ConnectException;
import java.net.NoRouteToHostException;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 线索聚合导入失败原因处理服务
 *
 * @author 杨海生
 * @since 2026-07-06
 */
@Service
public class MarketingLeadAggregationFailReasonService {

    private static final String DEFAULT_DISPLAY_FAIL_REASON = "导入失败，请联系管理员";
    private static final String DATA_TOO_LONG_DISPLAY_REASON_TEMPLATE = "%s长度超出限制，请联系管理员";
    private static final Pattern DATA_TOO_LONG_COLUMN_PATTERN =
            Pattern.compile("Data\\s+too\\s+long\\s+for\\s+column\\s+'([^']+)'", Pattern.CASE_INSENSITIVE);
    private static final Set<Integer> RETRYABLE_HTTP_STATUS_CODES = Set.of(408, 502, 503, 504);
    private static final List<String> TECHNICAL_ERROR_MARKERS = List.of(
            "### Error",
            "SQL:",
            "nested exception",
            "Exception",
            "Data truncation"
    );

    public boolean isNonRetryable(Throwable ex) {
        return StrUtil.isNotBlank(resolveDataTooLongColumn(resolveThrowableMessage(ex)));
    }

    /**
     * 判断是否为可通过 MQ 延迟重试恢复的暂时性远程调用异常。
     *
     * @param ex 异常
     * @return 是否为暂时性远程调用异常
     */
    public boolean isTransientRemoteException(Throwable ex) {
        Throwable cause = ex;
        while (Objects.nonNull(cause)) {
            // Feign 已收到 HTTP 响应时以状态码白名单为准，避免将 429、普通 500 等错误扩大重试。
            if (cause instanceof FeignException) {
                return isRetryableFeignException((FeignException) cause);
            }
            if (isTransientNetworkException(cause)) {
                return true;
            }
            Throwable nextCause = cause.getCause();
            if (nextCause == cause) {
                break;
            }
            cause = nextCause;
        }
        return false;
    }

    public String buildRawFailReason(Throwable ex) {
        if (Objects.isNull(ex)) {
            return DEFAULT_DISPLAY_FAIL_REASON;
        }
        String message = firstNonBlankMessage(ex);
        if (StrUtil.isNotBlank(message)) {
            return message;
        }
        return ex.toString();
    }

    public String resolveDisplayFailReason(String rawFailReason) {
        if (StrUtil.isBlank(rawFailReason)) {
            return rawFailReason;
        }
        String columnName = resolveDataTooLongColumn(rawFailReason);
        if (StrUtil.isNotBlank(columnName)) {
            return String.format(DATA_TOO_LONG_DISPLAY_REASON_TEMPLATE, columnName);
        }
        if (containsTechnicalError(rawFailReason)) {
            return DEFAULT_DISPLAY_FAIL_REASON;
        }
        return rawFailReason;
    }

    private String resolveDataTooLongColumn(String message) {
        if (StrUtil.isBlank(message)) {
            return null;
        }
        Matcher matcher = DATA_TOO_LONG_COLUMN_PATTERN.matcher(message);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private boolean isTransientNetworkException(Throwable cause) {
        return cause instanceof ConnectException
                || cause instanceof NoRouteToHostException
                || cause instanceof SocketTimeoutException
                || cause instanceof SocketException
                || cause instanceof UnknownHostException
                || cause instanceof TimeoutException;
    }

    private boolean isRetryableFeignException(FeignException feignException) {
        int status = feignException.status();
        if (status > 0) {
            return RETRYABLE_HTTP_STATUS_CODES.contains(status);
        }
        return feignException instanceof RetryableException;
    }

    private String resolveThrowableMessage(Throwable ex) {
        if (Objects.isNull(ex)) {
            return null;
        }
        StringBuilder builder = new StringBuilder();
        Throwable cause = ex;
        while (Objects.nonNull(cause)) {
            appendMessage(builder, cause.getMessage());
            cause = cause.getCause();
        }
        return builder.toString();
    }

    private void appendMessage(StringBuilder builder, String message) {
        if (StrUtil.isBlank(message)) {
            return;
        }
        if (builder.length() > 0) {
            builder.append('\n');
        }
        builder.append(message);
    }

    private String firstNonBlankMessage(Throwable ex) {
        Throwable cause = ex;
        while (Objects.nonNull(cause)) {
            if (StrUtil.isNotBlank(cause.getMessage())) {
                return cause.getMessage();
            }
            cause = cause.getCause();
        }
        return null;
    }

    private boolean containsTechnicalError(String rawFailReason) {
        for (String marker : TECHNICAL_ERROR_MARKERS) {
            if (StrUtil.containsIgnoreCase(rawFailReason, marker)) {
                return true;
            }
        }
        return false;
    }
}
