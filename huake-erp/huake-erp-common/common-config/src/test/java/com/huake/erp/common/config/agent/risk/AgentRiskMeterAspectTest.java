package com.huake.erp.common.config.agent.risk;

import com.alibaba.fastjson2.JSONObject;
import com.huake.erp.common.config.agent.AgentRiskMeter;
import com.huake.erp.model.base.msg.AgentErrorCode;
import com.huake.erp.model.base.response.BaseResult;
import com.huake.erp.security.model.SimpleUserInfo;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Agent 详情/列表风控切面（GGXM-7458 RISK-03/RISK-04）。
 *
 * <p>覆盖档案 ID 提取失败、PARAM_INVALID、锁定、超时与身份缺失按 fail-closed 处理，
 * 以及列表跨页/重复 ID 去重后按实际返回规模计量。</p>
 *
 * @author 苗朝府
 * @since 2026-12-16
 */
class AgentRiskMeterAspectTest {

    /**
     * 详情计量注解样例。
     */
    @AgentRiskMeter(value = AgentRiskMeter.Metric.DETAIL, archiveType = "customer", idField = "id")
    void detailEndpoint() {
    }

    /**
     * 列表计量注解样例。
     */
    @AgentRiskMeter(value = AgentRiskMeter.Metric.LIST, archiveType = "customer", listIdField = "id")
    void listEndpoint() {
    }

    @Test
    void detailWithoutArchiveIdFailsClosed() throws Throwable {
        AgentRiskMeter meter = annotation("detailEndpoint");
        AgentRiskMeterClient client = mock(AgentRiskMeterClient.class);
        ProceedingJoinPoint pjp = joinPoint(meter, new Object[]{Map.of("name", "ACME")});
        when(pjp.proceed()).thenReturn(BaseResult.ofSuccess("ok"));

        BaseResult<?> result = (BaseResult<?>) aspect(client, true, completeUser()).meter(pjp, meter);
        assertEquals(AgentErrorCode.RISK_UNAVAILABLE.getCode(), result.getCode());
        verify(pjp, never()).proceed();
    }

    @Test
    void detailParamInvalidFailsClosed() throws Throwable {
        AgentRiskMeter meter = annotation("detailEndpoint");
        AgentRiskMeterClient client = mock(AgentRiskMeterClient.class);
        ProceedingJoinPoint pjp = joinPoint(meter, new Object[]{Map.of("id", 101)});
        when(client.meter(any(), eq("DETAIL"), nullable(String.class), anyString(), isNull(), isNull()))
                .thenReturn(decision(false, "PARAM_INVALID", "缺少档案标识"));
        when(pjp.proceed()).thenReturn(BaseResult.ofSuccess("ok"));

        BaseResult<?> result = (BaseResult<?>) aspect(client, true, completeUser()).meter(pjp, meter);
        assertEquals(AgentErrorCode.RISK_UNAVAILABLE.getCode(), result.getCode());
        verify(pjp, never()).proceed();
    }

    @Test
    void detailBlockedReturnsRiskBlocked() throws Throwable {
        AgentRiskMeter meter = annotation("detailEndpoint");
        AgentRiskMeterClient client = mock(AgentRiskMeterClient.class);
        ProceedingJoinPoint pjp = joinPoint(meter, new Object[]{Map.of("id", 101)});
        when(client.meter(any(), eq("DETAIL"), nullable(String.class), eq("customer:101"), isNull(), isNull()))
                .thenReturn(decision(false, "BLOCKED", "今日额度已用完"));
        when(pjp.proceed()).thenReturn(BaseResult.ofSuccess("ok"));

        BaseResult<?> result = (BaseResult<?>) aspect(client, true, completeUser()).meter(pjp, meter);
        assertEquals(AgentErrorCode.RISK_BLOCKED.getCode(), result.getCode());
        verify(pjp, never()).proceed();
    }

    @Test
    void detailTimeoutFailsClosedUnlessConfiguredOpen() throws Throwable {
        AgentRiskMeter meter = annotation("detailEndpoint");
        AgentRiskMeterClient client = mock(AgentRiskMeterClient.class);
        ProceedingJoinPoint pjp = joinPoint(meter, new Object[]{Map.of("id", 101)});
        when(client.meter(any(), eq("DETAIL"), nullable(String.class), eq("customer:101"), isNull(), isNull()))
                .thenThrow(new AgentRiskMeterClient.RiskCallException("read timed out"));
        when(pjp.proceed()).thenReturn(BaseResult.ofSuccess("ok"));

        BaseResult<?> closed = (BaseResult<?>) aspect(client, true, completeUser()).meter(pjp, meter);
        assertEquals(AgentErrorCode.RISK_UNAVAILABLE.getCode(), closed.getCode());
        verify(pjp, never()).proceed();

        Object open = aspect(client, false, completeUser()).meter(pjp, meter);
        assertTrue(open instanceof BaseResult<?>);
        verify(pjp, times(1)).proceed();
    }

    @Test
    void listMetersDistinctArchiveIdsAcrossPages() throws Throwable {
        AgentRiskMeter meter = annotation("listEndpoint");
        AgentRiskMeterClient client = mock(AgentRiskMeterClient.class);
        ProceedingJoinPoint pjp = joinPoint(meter, new Object[]{Map.of("pageNum", 2)});
        BaseResult<Object> page = BaseResult.ofSuccess(List.of(
                Map.of("id", 101), Map.of("id", 101), Map.of("id", 102)));
        when(pjp.proceed()).thenReturn(page);
        when(client.meter(any(), eq("LIST"), nullable(String.class), isNull(), any(), isNull()))
                .thenReturn(decision(true, "PASS", null));

        aspect(client, true, completeUser()).meter(pjp, meter);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> ids = ArgumentCaptor.forClass(List.class);
        verify(client).meter(any(), eq("LIST"), nullable(String.class), isNull(), ids.capture(), isNull());
        assertEquals(List.of("101", "102"), ids.getValue());
    }

    @Test
    void listMetersIdsFromSplitTeamAndPoolResults() throws Throwable {
        AgentRiskMeter meter = annotation("listEndpoint");
        AgentRiskMeterClient client = mock(AgentRiskMeterClient.class);
        ProceedingJoinPoint pjp = joinPoint(meter, new Object[]{Map.of("pageNum", 1)});
        SplitSearchData data = new SplitSearchData(
                List.of(Map.of("customerId", 1001), Map.of("customerId", 1002)),
                List.of(Map.of("customerId", 1001), Map.of("customerId", 2002)));
        when(pjp.proceed()).thenReturn(BaseResult.ofSuccess(data));
        when(client.meter(any(), eq("LIST"), nullable(String.class), isNull(), any(), isNull()))
                .thenReturn(decision(true, "PASS", null));

        aspect(client, true, completeUser()).meter(pjp, meter);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<String>> ids = ArgumentCaptor.forClass(List.class);
        verify(client).meter(any(), eq("LIST"), nullable(String.class), isNull(), ids.capture(), isNull());
        // 团队与公海两个结果集都计量，ID 去重后按出现顺序
        assertEquals(List.of("1001", "1002", "2002"), ids.getValue());
    }

    /**
     * 合并检索结果：团队与公海两个结果集（GGXM-7458 RQ-09）。
     */
    public static class SplitSearchData {

        private final List<Map<String, Object>> team;

        private final List<Map<String, Object>> pool;

        SplitSearchData(List<Map<String, Object>> team, List<Map<String, Object>> pool) {
            this.team = team;
            this.pool = pool;
        }

        public List<Map<String, Object>> getTeam() {
            return team;
        }

        public List<Map<String, Object>> getPool() {
            return pool;
        }

        public int getPageNum() {
            return 1;
        }

        public int getPageSize() {
            return 20;
        }

        public int getTotal() {
            return team.size() + pool.size();
        }
    }

    @Test
    void listParamInvalidFailsClosed() throws Throwable {
        AgentRiskMeter meter = annotation("listEndpoint");
        AgentRiskMeterClient client = mock(AgentRiskMeterClient.class);
        ProceedingJoinPoint pjp = joinPoint(meter, new Object[]{Map.of("pageNum", 1)});
        BaseResult<Object> page = BaseResult.ofSuccess(List.of(Map.of("id", 101)));
        when(pjp.proceed()).thenReturn(page);
        when(client.meter(any(), eq("LIST"), nullable(String.class), isNull(), any(), isNull()))
                .thenReturn(decision(false, "PARAM_INVALID", "archiveIds 非法"));

        BaseResult<?> result = (BaseResult<?>) aspect(client, true, completeUser()).meter(pjp, meter);
        assertEquals(AgentErrorCode.RISK_UNAVAILABLE.getCode(), result.getCode());
    }

    @Test
    void identityMissingFailsClosed() throws Throwable {
        AgentRiskMeter meter = annotation("detailEndpoint");
        AgentRiskMeterClient client = mock(AgentRiskMeterClient.class);
        ProceedingJoinPoint pjp = joinPoint(meter, new Object[]{Map.of("id", 101)});

        BaseResult<?> result = (BaseResult<?>) aspect(client, true, new SimpleUserInfo()).meter(pjp, meter);
        assertEquals(AgentErrorCode.RISK_UNAVAILABLE.getCode(), result.getCode());
        verify(pjp, never()).proceed();
    }

    /**
     * 构造注入了固定身份的切面（避免依赖请求上下文）。
     */
    private static AgentRiskMeterAspect aspect(AgentRiskMeterClient client, boolean failClosed, SimpleUserInfo user) {
        return new AgentRiskMeterAspect(client, failClosed) {
            @Override
            protected SimpleUserInfo currentUser() {
                return user;
            }
        };
    }

    private static SimpleUserInfo completeUser() {
        SimpleUserInfo user = new SimpleUserInfo();
        user.setUserId(9001L);
        user.setTenantId(1L);
        user.setOrgId(2L);
        return user;
    }

    private static AgentRiskMeterClient.Decision decision(boolean allowed, String reason, String message) {
        JSONObject json = new JSONObject();
        json.put("allowed", allowed);
        json.put("reason", reason);
        if (message != null) {
            json.put("message", message);
        }
        return AgentRiskMeterClient.Decision.from(json);
    }

    private static AgentRiskMeter annotation(String methodName) {
        try {
            Method method = AgentRiskMeterAspectTest.class.getDeclaredMethod(methodName);
            return method.getAnnotation(AgentRiskMeter.class);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    private static ProceedingJoinPoint joinPoint(AgentRiskMeter meter, Object[] args) {
        ProceedingJoinPoint pjp = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        Method method = annotationMethod(meter);
        when(pjp.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(method);
        when(pjp.getArgs()).thenReturn(args);
        return pjp;
    }

    private static Method annotationMethod(AgentRiskMeter meter) {
        try {
            return AgentRiskMeterAspectTest.class.getDeclaredMethod(
                    meter.value() == AgentRiskMeter.Metric.DETAIL ? "detailEndpoint" : "listEndpoint");
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }
}
