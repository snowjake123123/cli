package com.huake.erp.flashnote.service.jhai;

import com.huake.erp.flashnote.service.asr.AsrSegment;
import com.huake.erp.common.ai.JhAiClient;
import com.huake.erp.common.ai.JhAiProperties;
import com.huake.erp.common.tools.util.SecurityUtil;
import com.huake.erp.flashnote.entity.FlashNote;
import com.huake.erp.flashnote.service.FlashNoteStorage;
import com.huake.erp.flashnote.service.summary.SummaryTypes;
import com.huake.erp.security.model.SecurityUserInfo;
import com.huake.erp.security.model.SimpleUserInfo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.cloud.client.loadbalancer.LoadBalancerRequest;
import org.springframework.cloud.client.loadbalancer.Request;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.adapter.JdkFlowAdapter;

import java.lang.reflect.Field;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * AI 云记经 jh-ai：纪要 JSON / Markdown 两种输出；智能顾问只传本条 AI 云记和历史经验；整段转写任务的提交、状态与分句映射成「发言人N」
 *
 * @author ai
 * @since 2026-11-15
 */
class JhAiFlashNoteEngineTest {

    private final AtomicReference<String> reply = new AtomicReference<>();
    private final AtomicReference<String> lastBody = new AtomicReference<>();
    private final AtomicReference<String> lastRequestId = new AtomicReference<>();
    private final AtomicReference<Integer> status = new AtomicReference<>(200);
    private final List<String> calls = new java.util.concurrent.CopyOnWriteArrayList<>();

    @BeforeEach
    void start() throws Exception {
        SecurityUtil.setUser(SecurityUserInfo.build(10086L, 2001L, 30002L));

    }

    @AfterEach
    void stop() {
        SecurityUtil.clearUser();
    }

    private JhAiFlashNoteEngine engine() throws Exception {
        JhAiFlashNoteEngine engine = new JhAiFlashNoteEngine();
        Field f = JhAiFlashNoteEngine.class.getDeclaredField("jhAiClient");
        f.setAccessible(true);
        f.set(engine, client());
        Field storage = JhAiFlashNoteEngine.class.getDeclaredField("storage");
        storage.setAccessible(true);
        storage.set(engine, stubStorage());
        return engine;
    }

    private JhAiClient client() throws Exception {
        JhAiProperties p = new JhAiProperties();
        p.getKeys().put("flashnote-asr-file", "sk-jh-file");
        p.getKeys().put("flashnote-summary", "sk-jh-sum");
        p.getKeys().put("flashnote-advisor", "sk-jh-adv");
        p.getKeys().put("flashnote-asr-segment", "sk-jh-seg");

        JhAiClient client = new JhAiClient(p, new LoadBalancerClient() {
            @Override
            public ServiceInstance choose(String s) {
                return new DefaultServiceInstance("1", s, "jh-ai.test", 80, false);
            }

            @Override
            public <T> ServiceInstance choose(String s, Request<T> r) {
                return choose(s);
            }

            @Override
            public <T> T execute(String s, LoadBalancerRequest<T> r) {
                throw new UnsupportedOperationException();
            }

            @Override
            public <T> T execute(String s, ServiceInstance i, LoadBalancerRequest<T> r) {
                throw new UnsupportedOperationException();
            }

            @Override
            @SuppressWarnings("PMD.LowerCamelCaseVariableNamingRule")
            public URI reconstructURI(ServiceInstance i, URI o) {
                return o;
            }
        });
        ReflectionTestUtils.setField(client, "httpClient", transport());
        return client;
    }

    private HttpClient transport() throws Exception {
        // 使用真实的请求构造、序列化和响应解析，只在 JDK HTTP 传输边界截获请求。
        HttpClient transport = mock(HttpClient.class);
        when(transport.send(any(), any())).thenAnswer(call -> {
            HttpRequest request = call.getArgument(0);
            assertTrue(request.uri().getPath().startsWith("/v1/"));
            lastRequestId.set(request.headers().firstValue("X-JH-Request-Id").orElse(null));
            calls.add(request.uri().getPath() + " session=" + request.headers().firstValue("X-JH-Session-Id").orElse("")
                    + " request=" + lastRequestId.get());
            lastBody.set("");
            if (request.bodyPublisher().isPresent()) {
                var subscriber = HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8);
                JdkFlowAdapter.publisherToFlowPublisher(JdkFlowAdapter.flowPublisherToFlux(request.bodyPublisher().get())
                        .map(List::of)).subscribe(subscriber);
                lastBody.set(subscriber.getBody().toCompletableFuture().join());
            }
            HttpResponse<String> response = mock(HttpResponse.class);
            when(response.statusCode()).thenReturn(status.get());
            when(response.body()).thenReturn(reply.get());
            return response;
        });
        return transport;
    }

    private static FlashNoteStorage stubStorage() {
        return new FlashNoteStorage() {
            @Override
            public String fetchUrl(String key) {
                return "https://oss.test/" + key + "?signed";
            }

            @Override
            public String newTempKey(String ext) {
                return "chunk." + ext;
            }

            @Override
            public void upload(java.io.InputStream input, String key) {
            }

            @Override
            public Audio audio(FlashNote note) {
                return note.getAudioFileId() == null ? null : new Audio("1/2/FLASH_NOTE/a.mp3", "mp3", 1024L);
            }

            @Override
            public void delete(String key) {
            }
        };
    }

    private static FlashNote note() {
        FlashNote note = new FlashNote();
        note.setNoteId(11L);
        note.setTenantId(10086L);
        note.setOrgId(2001L);
        note.setCreateBy(30001L);
        note.setCreateName("张三");
        note.setTitle("周会");
        note.setDurationSec(120);
        return note;
    }

    private static String completion(String content) {
        return "{\"object\":\"chat.completion\",\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"" + content + "\"}}]}";
    }

    /** 边录边转每段挂在同一个录音会话上（先确保会话已开），录完关会话合并结算；没开过会话时关会话不报错。 */
    @Test
    void liveChunksShareOneSessionAndCloseSettlesIt() throws Exception {
        JhAiFlashNoteEngine engine = engine();
        reply.set("{\"object\":\"chat.completion\",\"choices\":[],\"jh\":{\"transcript\":{\"sentences\":"
                + "[{\"beginMs\":0,\"endMs\":900,\"text\":\"你好\"}]}}}");
        List<AsrSegment> segments = engine.transcribeLiveChunk(new byte[]{1}, "wav", 15, "fn-rec-abc", 2, 37);
        assertEquals("你好", segments.get(0).getContent());
        assertTrue(lastBody.get().contains("\"reservePoints\":37"), lastBody.get());
        assertEquals(List.of("/v1/sessions session=fn-rec-abc request=fn-rec-abc-open",
                "/v1/chat/completions session=fn-rec-abc request=fn-rec-abc-2"), calls);
        calls.clear();
        reply.set("{\"sessionId\":\"fn-rec-abc\",\"status\":\"CLOSED\"}");
        engine.closeLiveSession("fn-rec-abc");
        assertEquals(List.of("/v1/sessions/fn-rec-abc/close session=fn-rec-abc request=fn-rec-abc-close"), calls);
        status.set(403);
        reply.set("{\"error\":{\"code\":\"AI_SESSION_INVALID\",\"message\":\"录音会话无效\"}}");
        engine.closeLiveSession("fn-rec-none");
    }

    @Test
    void userRedoGetsNewTaskWhileAutoRetryKeepsTheSameOne() {
        FlashNote note = note();
        // 后台自动重试：同一次处理用同一个幂等键，jh-ai 返回同一个任务、不重复扣积分
        assertEquals(JhAiFlashNoteEngine.requestId(note, "file"), JhAiFlashNoteEngine.requestId(note, "file"));
        String first = JhAiFlashNoteEngine.requestId(note, "file");
        // 用户点重试（redo_seq 加一）：换新任务，旧的失败任务不会被拿回来
        note.setRedoSeq(1);
        assertFalse(first.equals(JhAiFlashNoteEngine.requestId(note, "file")));
        assertEquals("fn-11-sum-1", JhAiFlashNoteEngine.requestId(note, "sum"));
    }

    /** 纪要提交异步任务（幂等键带纪要序号），任务完成后的输出解析成纪要草稿 */
    @Test
    void summaryTaskSubmitThenDraft() throws Exception {
        JhAiFlashNoteEngine engine = engine();
        reply.set("{\"id\":\"7\",\"status\":\"PENDING\"}");
        assertEquals("7", engine.submitSummary(note(), "发言人1：下周三前寄样品\n发言人2：好的", "张三、李四", "fn-11-sum-0"));
        assertEquals(List.of("/v1/tasks session= request=fn-11-sum-0"), calls);
        assertTrue(lastBody.get().contains("发言人1：下周三前寄样品"));
        assertTrue(lastBody.get().contains("\"model\":\"flashnote.summary\""));
        assertTrue(lastBody.get().contains("张三、李四"));

        reply.set("{\"id\":\"7\",\"status\":\"RUNNING\"}");
        assertFalse(engine.fetchSummaryTask(note(), "7").finished());
        reply.set("{\"id\":\"7\",\"status\":\"SUCCEEDED\",\"result\":" + completion("```json\\n{\\\"topic\\\":\\\"样品安排\\\","
                + "\\\"summary\\\":\\\"约定寄样\\\",\\\"keyPoints\\\":[\\\"寄样品\\\"],\\\"todos\\\":[{\\\"content\\\":\\\"寄样品\\\","
                + "\\\"owner\\\":\\\"发言人1\\\",\\\"deadline\\\":\\\"下周三\\\"}]}\\n```") + "}");
        JhAiFlashNoteEngine.ChatTask task = engine.fetchSummaryTask(note(), "7");
        assertTrue(task.succeeded());
        SummaryTypes.Draft d = JhAiFlashNoteEngine.summaryDraft(task.content());
        assertEquals("样品安排", d.getTopic());
        assertEquals("下周三", d.getTodos().get(0).getDeadline());
        assertEquals("jh-ai", d.getEngine());
    }

    @Test
    void summaryMarkdownBecomesSummaryText() {
        SummaryTypes.Draft d = JhAiFlashNoteEngine.summaryDraft("## 会议主题\n周会");
        assertEquals("## 会议主题\n周会", d.getSummary());
        assertTrue(d.getTodos().isEmpty());
    }

    @Test
    void fileTaskSubmitAndSentencesMapToSpeakers() throws Exception {
        JhAiFlashNoteEngine engine = engine();
        FlashNote n = note();
        n.setAudioFileId(9L);
        n.setAsrTaskId("9");
        reply.set("{\"id\":\"9\",\"status\":\"PENDING\"}");
        assertEquals("9", engine.submitFileTask(n));
        assertEquals("fn-11-file-0", lastRequestId.get());
        // SUBMITTING 网络超时重试（retryCount 递增但 redoSeq 未变）保持原幂等键，避免重复扣积分
        n.setRetryCount(2);
        assertEquals("9", engine.submitFileTask(n));
        assertEquals("fn-11-file-0", lastRequestId.get());
        // 明确转写失败 resubmit / 手动重来（redoSeq 递增）换新幂等键
        n.setRedoSeq(1);
        assertEquals("9", engine.submitFileTask(n));
        assertEquals("fn-11-file-1", lastRequestId.get());
        assertTrue(lastBody.get().contains("\"type\":\"input_audio\""));
        // 交给 AI 的是限时签名地址，不是公开地址
        assertTrue(lastBody.get().contains("https://oss.test/1/2/FLASH_NOTE/a.mp3?signed"));
        // 不限定识别语言，交给 jh-ai 场景参数
        assertFalse(lastBody.get().contains("\"language\""));

        reply.set("{\"id\":\"9\",\"status\":\"RUNNING\"}");
        assertFalse(engine.fetchFileTask(n).finished());

        reply.set("{\"id\":\"9\",\"status\":\"SUCCEEDED\",\"result\":{\"choices\":[],\"jh\":{\"transcript\":{\"sentences\":["
                + "{\"beginMs\":0,\"endMs\":1000,\"text\":\"你好\",\"speaker\":\"0\"},"
                + "{\"beginMs\":1000,\"endMs\":2000,\"text\":\"再见\",\"speaker\":\"1\"},"
                + "{\"beginMs\":2000,\"endMs\":2100,\"text\":\"\",\"speaker\":\"1\"}]}}}}");
        JhAiFlashNoteEngine.FileTask done = engine.fetchFileTask(n);
        assertTrue(done.finished());
        assertEquals(2, done.segments().size());
        assertEquals("发言人1", done.segments().get(0).getSpeakerKey());
        assertEquals("发言人2", done.segments().get(1).getSpeakerKey());

        reply.set("{\"id\":\"9\",\"status\":\"FAILED\",\"error\":{\"code\":\"AI_POINTS_NOT_ENOUGH\",\"message\":\"企业 AI 积分不足，请联系管理员\"}}");
        JhAiFlashNoteEngine.FileTask failed = engine.fetchFileTask(n);
        assertTrue(failed.finished());
        assertTrue(failed.segments().isEmpty());
        assertEquals("企业 AI 积分不足，请联系管理员", failed.errorMsg());
    }

    /** 智能顾问提交异步任务、只传变量（提示词在 AI 平台）；每次点击一个新幂等键；失败带回 jh-ai 的错误码和原因 */
    @Test
    void advisorSubmitsTaskWithVariablesOnly() throws Exception {
        JhAiFlashNoteEngine engine = engine();
        reply.set("{\"id\":\"8\",\"status\":\"PENDING\"}");
        SimpleUserInfo user = new SimpleUserInfo();
        user.setTenantId(10086L);
        user.setOrgId(2001L);
        user.setUserId(30002L);
        user.setRealName("李四");
        assertEquals("8", engine.submitAdvice(note(), user, "标题：周会", "暂无历史 AI 云记经验"));
        assertTrue(calls.get(0).startsWith("/v1/tasks session= request=fn-11-adv-"), calls.get(0));
        assertTrue(lastBody.get().contains("\"model\":\"flashnote.advisor\""));
        assertTrue(lastBody.get().contains("标题：周会"));
        assertFalse(lastBody.get().contains("资深业务顾问"));

        reply.set("{\"id\":\"8\",\"status\":\"SUCCEEDED\",\"result\":" + completion("{\\\"nextSteps\\\":[]}") + "}");
        assertEquals("{\"nextSteps\":[]}", engine.fetchAdviceTask(note(), "8").content());
        reply.set("{\"id\":\"8\",\"status\":\"FAILED\",\"error\":{\"code\":\"AI_POINTS_NOT_ENOUGH\",\"message\":\"企业 AI 积分不足\"}}");
        JhAiFlashNoteEngine.ChatTask failed = engine.fetchAdviceTask(note(), "8");
        assertFalse(failed.transientFailure());
        assertEquals("AI_POINTS_NOT_ENOUGH", failed.failure("x").getCode());
        assertEquals("企业 AI 积分不足", failed.failure("x").getMessage());
    }
}
