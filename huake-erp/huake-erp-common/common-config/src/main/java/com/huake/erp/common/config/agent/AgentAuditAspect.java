package com.huake.erp.common.config.agent;

import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.agent.desens.AgentSensitiveValue;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.common.config.i18n.UserLocaleContextHolder;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.agent.AgentAuditLogDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.MessageSource;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;

/**
 * AI Agent 接口审计切面（最外层，权限拒绝、预览、确认、异常都会记录）
 *
 * @author kian
 * @since 2026-10-20
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
@Order(Ordered.HIGHEST_PRECEDENCE + 100)
public class AgentAuditAspect {

    /** 入参 JSON 最大保留长度 */
    private static final int MAX_DETAIL_LENGTH = 4000;

    /** 错误信息最大保留长度 */
    private static final int MAX_ERROR_LENGTH = 500;

    /** 目标名称最大保留长度 */
    private static final int MAX_NAME_LENGTH = 200;

    /** 需要脱敏的字段名关键字（小写匹配） */
    private static final List<String> SENSITIVE_KEYS = Arrays.asList("password", "pwd", "token", "apikey", "secret");

    /** 入参中可作为目标 ID 的字段，按顺序取第一个 */
    private static final List<String> TARGET_ID_KEYS = Arrays.asList("id", "customerId", "pdId", "supplierId", "mailId");

    private final ObjectProvider<AgentAuditWriter> writerProvider;

    private final MessageSource messageSource;

    /**
     * 记录审计
     *
     * @param joinPoint 切点
     * @param audit     注解
     * @return 业务结果
     * @throws Throwable 业务异常原样抛出
     */
    @Around("@annotation(audit)")
    public Object record(ProceedingJoinPoint joinPoint, AgentAudit audit) throws Throwable {
        long start = System.currentTimeMillis();
        String detail = safeDetail(joinPoint.getArgs());
        try {
            Object result = joinPoint.proceed();
            write(audit, joinPoint.getArgs(), detail, result, null, start);
            return result;
        } catch (Throwable throwable) {
            write(audit, joinPoint.getArgs(), detail, null, throwable, start);
            throw throwable;
        }
    }

    /**
     * 组装并写入审计；任何异常只记日志
     */
    private void write(AgentAudit audit, Object[] args, String detail, Object result, Throwable error, long start) {
        try {
            AgentAuditWriter writer = writerProvider.getIfAvailable();
            HttpServletRequest request = AgentRequestContext.currentRequest();
            if (writer == null || request == null) {
                return;
            }
            AgentAuditLogDto dto = new AgentAuditLogDto();
            fillUser(dto);
            dto.setTokenId(toLong(request.getAttribute(AgentCons.ATTR_TOKEN_ID)));
            dto.setTokenPrefix(toStr(request.getAttribute(AgentCons.ATTR_TOKEN_PREFIX)));
            dto.setAgentName(AgentRequestContext.agentName());
            dto.setClientId(AgentRequestContext.header(AgentCons.CLIENT_ID_HEADER));
            dto.setCliVersion(AgentRequestContext.header(AgentCons.CLI_VERSION_HEADER));
            dto.setTraceId(AgentRequestContext.traceId(request));
            dto.setUserPrompt(AgentRequestContext.userPrompt());
            dto.setClientIp(AgentRequestContext.clientIp(request));
            dto.setAction(audit.action());
            dto.setTargetType(CharSequenceUtil.emptyToNull(audit.targetType()));
            Object operation = request.getAttribute(AgentCons.ATTR_OPERATION);
            dto.setOperation(operation == null ? AgentCons.OPERATION_QUERY : String.valueOf(operation));
            Long targetId = toLong(request.getAttribute(AgentCons.ATTR_TARGET_ID));
            dto.setTargetId(targetId != null ? targetId : targetIdFromArgs(args));
            // GGXM-7458 D-06：审计目标名先按自由文本脱敏再截断，避免把联系人/邮箱写进审计
            dto.setTargetName(truncate(AgentSensitiveValue.cleanText(
                    toStr(request.getAttribute(AgentCons.ATTR_TARGET_NAME))), MAX_NAME_LENGTH));
            dto.setRequestDetail(detail);
            dto.setDurationMs((int) Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - start));
            if (error != null) {
                dto.setResult("FAIL");
                dto.setErrorMsg(truncate(error.getMessage(), MAX_ERROR_LENGTH));
            } else if (result instanceof BaseResult<?> baseResult
                    && baseResult.getCode() == AgentErrorCode.CONFIRM_REQUIRED.getCode()) {
                // 预览返回“需要确认”是正常流程，不计为失败
                dto.setResult("SUCCESS");
            } else if (result instanceof BaseResult<?> baseResult && !baseResult.isSuccess()) {
                dto.setResult("FAIL");
                dto.setErrorCode(baseResult.getCode());
                dto.setErrorMsg(truncate(failMessage(baseResult), MAX_ERROR_LENGTH));
            } else {
                dto.setResult("SUCCESS");
            }
            writer.write(dto);
        } catch (Exception e) {
            // 审计是旁路能力，不阻断业务；ERROR 日志用于告警
            log.error("AGENT_AUDIT_WRITE_FAIL action={}, error={}", audit.action(), e.getMessage(), e);
        }
    }

    /**
     * 失败提示原文：切面先于国际化响应处理执行，此时 msg 还是带占位符的模板，按与响应相同的口径填入参数
     */
    private String failMessage(BaseResult<?> result) {
        String key = CharSequenceUtil.blankToDefault(result.getI18nKey(), String.valueOf(result.getCode()));
        return messageSource.getMessage(key, result.getArgs(), result.getMsg(), UserLocaleContextHolder.getLocale());
    }

    /**
     * 填充当前用户；未认证时保持为空
     */
    private void fillUser(AgentAuditLogDto dto) {
        try {
            SecurityUserInfo user = SecurityUtil.getUser();
            if (user != null) {
                dto.setTenantId(user.getTenantId());
                dto.setOrgId(user.getOrgId());
                dto.setUserId(user.getUserId());
                dto.setUserName(user.getRealName());
                dto.setAccountId(user.getAccountId());
            }
        } catch (Exception ignored) {
            // 认证失败的请求没有用户上下文
        }
    }

    /**
     * 入参 JSON（脱敏、截断）
     */
    private String safeDetail(Object[] args) {
        try {
            List<Object> values = new ArrayList<>();
            for (Object arg : args) {
                if (arg == null || arg instanceof ServletRequest || arg instanceof ServletResponse) {
                    continue;
                }
                Object json = JSON.toJSON(arg);
                if (json instanceof JSONObject jsonObject) {
                    mask(jsonObject);
                }
                values.add(json);
            }
            String text = JSON.toJSONString(values.size() == 1 ? values.get(0) : values);
            return truncate(text, MAX_DETAIL_LENGTH);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 递归脱敏
     */
    private void mask(JSONObject jsonObject) {
        for (Map.Entry<String, Object> entry : jsonObject.entrySet()) {
            String key = entry.getKey().toLowerCase(Locale.ROOT);
            if (SENSITIVE_KEYS.stream().anyMatch(key::contains)) {
                entry.setValue("***");
            } else if (entry.getValue() instanceof JSONObject child) {
                mask(child);
            }
        }
    }

    /**
     * 从入参中取目标 ID
     */
    private Long targetIdFromArgs(Object[] args) {
        for (Object arg : args) {
            if (arg == null || arg instanceof ServletRequest || arg instanceof ServletResponse) {
                continue;
            }
            Object json = JSON.toJSON(arg);
            if (json instanceof JSONObject jsonObject) {
                for (String key : TARGET_ID_KEYS) {
                    Long value = toLong(jsonObject.get(key));
                    if (value != null) {
                        return value;
                    }
                }
            }
        }
        return null;
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && CharSequenceUtil.isNumeric(text)) {
            return Long.valueOf(text);
        }
        return null;
    }

    private String toStr(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String truncate(String text, int max) {
        if (text == null || text.length() <= max) {
            return text;
        }
        return text.substring(0, max);
    }
}
