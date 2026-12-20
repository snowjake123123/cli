package com.huake.erp.common.config.agent.risk;

import cn.hutool.core.text.CharSequenceUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.config.agent.AgentAudit;
import com.huake.erp.common.config.agent.AgentRequestContext;
import com.huake.erp.common.config.agent.AgentRiskMeter;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.model.base.constants.AgentCons;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.model.base.vo.agent.AgentPageRespVo;
import com.huake.erp.security.model.SimpleUserInfo;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Agent 详情/列表风控计量切面（GGXM-7458）。
 *
 * <p>权限切面（HIGHEST+110）通过后执行（本切面 HIGHEST+120），无权限请求不产生风控计数：</p>
 * <ul>
 *   <li>DETAIL：业务方法执行前按归一键（{@code 类型:主档案ID}）调用 jh-risk，命中限额/锁定直接返回错误，不查库；</li>
 *   <li>LIST：先执行查询，再按返回记录的不同档案 ID 调用 jh-risk 去重计量；若达日额被拒，
 *       用统一错误结果替换列表数据返回（不向 CLI 输出新增名录）。</li>
 * </ul>
 *
 * <p>模块未在 jh-risk 配置或限额为 0 时，jh-risk 返回不受控（allowed=true），本切面无感放行。
 * 档案 ID 提取失败、jh-risk 拒绝计量参数（PARAM_INVALID）、风控调用异常与身份缺失均属于“无法确认额度”，
 * 按 fail-closed 拒绝（{@code agent.risk.fail-closed=false} 时才降级放行并告警），不得把未知状态当作正常允许。</p>
 *
 * @author 苗朝府
 * @since 2026-12-15
 */
@Slf4j
@Aspect
@Order(Ordered.HIGHEST_PRECEDENCE + 120)
public class AgentRiskMeterAspect {

    private static final String METRIC_DETAIL = "DETAIL";
    private static final String METRIC_LIST = "LIST";

    private static final String REASON_BLOCKED = "BLOCKED";
    private static final String REASON_RISK_UNAVAILABLE = "RISK_UNAVAILABLE";
    private static final String REASON_PARAM_INVALID = "PARAM_INVALID";

    /** 入参/记录中可作为档案 ID 的字段，按顺序取第一个 */
    private static final List<String> ID_KEYS = List.of("id", "customerId", "pdId", "supplierId", "mailId");

    /** 合并检索结果的两个结果集键：分别取档案 ID 计量 */
    private static final List<String> SPLIT_LIST_KEYS = List.of("team", "pool");

    private final AgentRiskMeterClient meterClient;

    private final boolean failClosed;

    public AgentRiskMeterAspect(AgentRiskMeterClient meterClient, boolean failClosed) {
        this.meterClient = meterClient;
        this.failClosed = failClosed;
    }

    /**
     * 环绕计量。
     *
     * @param pjp   连接点
     * @param meter 注解配置
     * @return 业务结果或风控错误结果
     * @throws Throwable 业务异常原样抛出
     */
    @Around("@annotation(meter)")
    public Object meter(ProceedingJoinPoint pjp, AgentRiskMeter meter) throws Throwable {
        MethodSignature signature = (MethodSignature) pjp.getSignature();
        AgentAudit audit = signature.getMethod().getAnnotation(AgentAudit.class);
        String archiveType = resolveArchiveType(meter, audit);
        String webPath = resolveWebPath(meter);

        if (meter.value() == AgentRiskMeter.Metric.DETAIL) {
            return handleDetail(pjp, meter, archiveType, webPath);
        }
        return handleList(pjp, meter, archiveType, webPath);
    }

    private Object handleDetail(ProceedingJoinPoint pjp, AgentRiskMeter meter,
                                String archiveType, String webPath) throws Throwable {
        String archiveId = extractIdFromArgs(pjp.getArgs(), meter.idField());
        if (CharSequenceUtil.isBlank(archiveId)) {
            // GGXM-7458 RISK-03：无法提取档案 ID 时无法确认该档案额度，按 fail-closed 拒绝，不静默放行
            log.error("[agent-risk] DETAIL 未能提取档案ID，failClosed={}, type={}, path={}",
                    failClosed, archiveType, webPath);
            return failClosed ? unavailableResult() : pjp.proceed();
        }
        String archiveKey = archiveType + ":" + archiveId;
        SimpleUserInfo user = currentUser();
        if (!isComplete(user)) {
            return onIdentityMissing(pjp, archiveKey);
        }

        AgentRiskMeterClient.Decision decision;
        try {
            decision = meterClient.meter(user, METRIC_DETAIL, webPath, archiveKey, null, null);
        } catch (Exception e) {
            log.warn("[agent-risk] DETAIL 计量异常，failClosed={}, key={}", failClosed, archiveKey, e);
            if (failClosed) {
                return unavailableResult();
            }
            return pjp.proceed();
        }

        if (decision.isAllowed()) {
            return pjp.proceed();
        }
        if (REASON_PARAM_INVALID.equals(decision.getReason())) {
            // GGXM-7458 RISK-03：风控拒绝计量参数说明本次无法确认额度，按 fail-closed 处理
            log.error("[agent-risk] DETAIL 计量参数被拒，failClosed={}, key={}, msg={}",
                    failClosed, archiveKey, decision.getMessage());
            return failClosed ? unavailableResult() : pjp.proceed();
        }
        log.warn("[agent-risk] DETAIL 被风控拒绝，key={}, reason={}, msg={}",
                archiveKey, decision.getReason(), decision.getMessage());
        return deniedResult(decision);
    }

    private Object handleList(ProceedingJoinPoint pjp, AgentRiskMeter meter,
                              String archiveType, String webPath) throws Throwable {
        // 列表需依据实际返回 ID 去重，先执行业务查询；被风控拒绝时不向前端输出数据。
        Object result = pjp.proceed();
        if (!(result instanceof BaseResult<?> baseResult) || !baseResult.isSuccess()
                || baseResult.getData() == null) {
            return result;
        }

        List<String> archiveIds = extractListIds(baseResult.getData(), meter.listIdField());
        if (archiveIds.isEmpty()) {
            return result;
        }

        SimpleUserInfo user = currentUser();
        if (!isComplete(user)) {
            if (failClosed) {
                log.warn("[agent-risk] LIST 身份缺失且 failClosed，替换列表结果。type={}", archiveType);
                return unavailableResult();
            }
            return result;
        }

        AgentRiskMeterClient.Decision decision;
        try {
            decision = meterClient.meter(user, METRIC_LIST, webPath, null, archiveIds, null);
        } catch (Exception e) {
            log.warn("[agent-risk] LIST 计量异常，failClosed={}, type={}, size={}",
                    failClosed, archiveType, archiveIds.size(), e);
            if (failClosed) {
                return unavailableResult();
            }
            return result;
        }

        if (decision.isAllowed()) {
            return result;
        }
        if (REASON_PARAM_INVALID.equals(decision.getReason())) {
            // GGXM-7458 RISK-03：参数被拒时本次列表未完成计量，fail-closed 不返回本批名录
            log.error("[agent-risk] LIST 计量参数被拒，failClosed={}, path={}, msg={}",
                    failClosed, webPath, decision.getMessage());
            return failClosed ? unavailableResult() : result;
        }
        log.warn("[agent-risk] LIST 被风控拒绝，type={}, path={}, reason={}, msg={}",
                archiveType, webPath, decision.getReason(), decision.getMessage());
        return deniedResult(decision);
    }

    private Object onIdentityMissing(ProceedingJoinPoint pjp, String archiveKey) throws Throwable {
        log.warn("[agent-risk] DETAIL 身份缺失，failClosed={}, key={}", failClosed, archiveKey);
        if (failClosed) {
            return unavailableResult();
        }
        return pjp.proceed();
    }

    /**
     * 将风控拒绝判定转换为统一错误结果（HTTP 仍为 200，CLI 按 body code 处理，与业务异常响应一致）。
     */
    private BaseResult<?> deniedResult(AgentRiskMeterClient.Decision decision) {
        String message = decision.getMessage();
        if (REASON_BLOCKED.equals(decision.getReason())) {
            return BaseResult.ofFail(AgentErrorCode.RISK_BLOCKED.getCode(),
                    CharSequenceUtil.blankToDefault(message, AgentErrorCode.RISK_BLOCKED.getMessage()));
        }
        if (REASON_RISK_UNAVAILABLE.equals(decision.getReason())) {
            return unavailableResult();
        }
        return BaseResult.ofFail(AgentErrorCode.RISK_RATE_LIMITED.getCode(),
                CharSequenceUtil.blankToDefault(message, AgentErrorCode.RISK_RATE_LIMITED.getMessage()));
    }

    private BaseResult<?> unavailableResult() {
        return BaseResult.ofFail(AgentErrorCode.RISK_UNAVAILABLE.getCode(),
                AgentErrorCode.RISK_UNAVAILABLE.getMessage());
    }

    private String resolveArchiveType(AgentRiskMeter meter, AgentAudit audit) {
        String type = meter.archiveType();
        if (CharSequenceUtil.isBlank(type) && audit != null) {
            type = audit.targetType();
        }
        if (CharSequenceUtil.isBlank(type)) {
            type = "unknown";
        }
        return type.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * 解析传给 jh-risk 的逻辑路径：注解优先，否则去掉 contextPath 与 /agent 前缀，
     * 使 {@code /agent/crm/customer/detail} 归一为与网页风控同源的 {@code /crm/customer/detail}。
     */
    private String resolveWebPath(AgentRiskMeter meter) {
        if (CharSequenceUtil.isNotBlank(meter.webPath())) {
            return meter.webPath().trim();
        }
        HttpServletRequest request = AgentRequestContext.currentRequest();
        if (request == null) {
            return null;
        }
        String uri = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (CharSequenceUtil.isNotBlank(contextPath) && uri != null && uri.startsWith(contextPath)) {
            uri = uri.substring(contextPath.length());
        }
        if (uri != null && uri.startsWith(AgentCons.AGENT_ROOT)) {
            uri = uri.substring(AgentCons.AGENT_ROOT.length());
        }
        if (CharSequenceUtil.isBlank(uri)) {
            return "/";
        }
        if (!uri.startsWith("/")) {
            uri = "/" + uri;
        }
        return uri;
    }

    private String extractIdFromArgs(Object[] args, String explicitField) {
        if (args == null) {
            return null;
        }
        for (Object arg : args) {
            if (arg == null || arg instanceof ServletRequest || arg instanceof ServletResponse) {
                continue;
            }
            Object json = JSON.toJSON(arg);
            if (!(json instanceof JSONObject jsonObject)) {
                continue;
            }
            String id = firstId(jsonObject, explicitField);
            if (CharSequenceUtil.isNotBlank(id)) {
                return id;
            }
        }
        return null;
    }

    private List<String> extractListIds(Object data, String explicitField) {
        List<Object> records = new ArrayList<>();
        if (data instanceof AgentPageRespVo<?> page && page.getList() != null) {
            records.addAll(page.getList());
        } else if (data instanceof List<?> list) {
            records.addAll(list);
        } else {
            Object json = JSON.toJSON(data);
            if (json instanceof JSONObject jsonObject) {
                JSONArray array = firstArray(jsonObject, "list", "records", "rows");
                if (array != null) {
                    records.addAll(array);
                } else {
                    // GGXM-7458 RQ-09：合并检索按来源拆成 team/pool 两个结果集，两个都要计量
                    for (String key : SPLIT_LIST_KEYS) {
                        JSONArray part = jsonObject.getJSONArray(key);
                        if (part != null) {
                            records.addAll(part);
                        }
                    }
                }
            }
        }

        Set<String> ids = new LinkedHashSet<>();
        for (Object record : records) {
            if (record == null) {
                continue;
            }
            Object json = JSON.toJSON(record);
            if (json instanceof JSONObject jsonObject) {
                String id = firstId(jsonObject, explicitField);
                if (CharSequenceUtil.isNotBlank(id)) {
                    ids.add(id);
                }
            }
        }
        return new ArrayList<>(ids);
    }

    private JSONArray firstArray(JSONObject jsonObject, String... keys) {
        for (String key : keys) {
            JSONArray array = jsonObject.getJSONArray(key);
            if (array != null) {
                return array;
            }
        }
        return null;
    }

    private String firstId(JSONObject jsonObject, String explicitField) {
        List<String> keys = new ArrayList<>();
        if (CharSequenceUtil.isNotBlank(explicitField)) {
            keys.add(explicitField.trim());
        }
        keys.addAll(ID_KEYS);
        for (String key : keys) {
            Object value = jsonObject.get(key);
            if (value == null) {
                continue;
            }
            String text = String.valueOf(value).trim();
            if (CharSequenceUtil.isNotBlank(text) && !"0".equals(text)) {
                return text;
            }
        }
        return null;
    }

    /**
     * 当前已认证的归属用户；单测可覆写以注入固定身份。
     *
     * @return 轻量用户信息
     */
    protected SimpleUserInfo currentUser() {
        try {
            return SecurityUtil.getSimpleUser();
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isComplete(SimpleUserInfo user) {
        return user != null && user.getUserId() != null && user.getTenantId() != null && user.getOrgId() != null;
    }
}
